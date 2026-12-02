package com.example.data

import android.content.Context
import android.util.Log
import com.example.data.room.BookChapterEntity
import com.example.data.room.BookEntity
import com.example.data.room.CurriculumLessonEntity
import com.example.data.room.CurriculumVocabEntity
import com.example.data.room.FluentPathDatabase
import com.example.data.room.SpacedRepetitionEntity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val SYNC_TAG = "CurriculumSyncManager"

data class CloudSyncSummary(
    val syncedVocabCount: Int,
    val syncedLessonCount: Int,
    val syncedBookCount: Int
)

/**
 * Syncs dynamic `curriculum_updates` and `cloud_books` collections from Firestore into Room
 * so all new content remains available 100% offline.
 */
class CurriculumSyncManager(
    private val context: Context,
    private val roomDb: FluentPathDatabase
) {
    private val firestore: FirebaseFirestore by lazy {
        UserProgressRepository.createConfiguredFirestore(context)
    }

    suspend fun syncFromCloud(): Result<CloudSyncSummary> = withContext(Dispatchers.IO) {
        try {
            var vocabCount = 0
            var lessonCount = 0
            var bookCount = 0

            // 1. Fetch curriculum_updates non-destructively via CurriculumDatabaseSeeder (IGNORE conflicts)
            val deltaReport = com.example.data.local.CurriculumDatabaseSeeder
                .syncCurriculumUpdatesFromFirestore(
                    firestore = firestore,
                    db = roomDb,
                    settingsStore = AppSettingsStore(context)
                ).getOrNull()
            if (deltaReport != null) {
                vocabCount = deltaReport.insertedVocabulary
                lessonCount = deltaReport.insertedLessons
            }

            // 2. Fetch cloud_books
            val booksSnap = runCatching {
                firestore.collection("cloud_books").get().await()
            }.getOrNull()

            if (booksSnap != null && !booksSnap.isEmpty) {
                booksSnap.documents.forEach { doc ->
                    val title = doc.getString("title").orEmpty()
                    val body = doc.getString("contentEn").orEmpty()
                    if (title.isNotBlank() && body.isNotBlank()) {
                        val bookId = "cloud_book_${doc.id}"
                        val chunks = BookRepository.chunkText(body, 2800)
                        val arChunks = doc.getString("contentAr").orEmpty()
                        roomDb.booksDao().insertBook(
                            BookEntity(
                                id = bookId,
                                title = title,
                                arabicTitle = doc.getString("arabicTitle").orEmpty().ifBlank { title },
                                description = doc.getString("description").orEmpty(),
                                source = "cloud",
                                totalChapters = chunks.size.coerceAtLeast(1),
                                isBuiltIn = false
                            )
                        )
                        roomDb.booksDao().insertChapters(
                            chunks.mapIndexed { idx, chunk ->
                                BookChapterEntity(
                                    id = "${bookId}_ch_$idx",
                                    bookId = bookId,
                                    chapterIndex = idx,
                                    level = doc.getString("level") ?: "B1",
                                    title = "Chapter ${idx + 1}",
                                    arabicTitle = "الفصل ${idx + 1}",
                                    contentEn = chunk,
                                    contentAr = if (idx == 0) arChunks else ""
                                )
                            }
                        )
                        bookCount++
                    }
                }
            }

            Result.success(CloudSyncSummary(vocabCount, lessonCount, bookCount))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(SYNC_TAG, "Cloud curriculum sync error: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Two-way SM-2 spaced repetition sync under `users/{uid}/srs_cards`.
     * Preserves whichever revision has a newer `lastReviewedEpochMs` across devices.
     */
    suspend fun syncSrsCardsWithCloud(userId: String): Result<Int> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext Result.failure(IllegalArgumentException("No userId"))
        try {
            val col = firestore.collection("users").document(userId).collection("srs_cards")
            val localList = roomDb.srsDao().getAllReviewsOnce()
            val localById = localList.associateBy { it.wordId }

            val cloudSnap = runCatching { col.get().await() }.getOrNull()
            val merged = mutableListOf<SpacedRepetitionEntity>()
            val seenCloud = mutableSetOf<String>()

            cloudSnap?.documents?.forEach { doc ->
                val wordId = doc.getString("wordId") ?: doc.id
                seenCloud.add(wordId)
                val cloudLast = doc.getLong("lastReviewedEpochMs") ?: 0L
                val cloudItem = SpacedRepetitionEntity(
                    wordId = wordId,
                    word = doc.getString("word").orEmpty(),
                    phonetic = doc.getString("phonetic").orEmpty(),
                    arabicMeaning = doc.getString("arabicMeaning").orEmpty(),
                    exampleEn = doc.getString("exampleEn").orEmpty(),
                    level = doc.getString("level") ?: "B1",
                    domain = doc.getString("domain") ?: "General",
                    repetitions = (doc.getLong("repetitions") ?: 0L).toInt(),
                    intervalDays = (doc.getLong("intervalDays") ?: 1L).toInt(),
                    easeFactor = (doc.getDouble("easeFactor") ?: 2.5).toFloat(),
                    nextReviewEpochMs = doc.getLong("nextReviewEpochMs") ?: System.currentTimeMillis(),
                    lastReviewedEpochMs = cloudLast,
                    lapseCount = (doc.getLong("lapseCount") ?: 0L).toInt()
                )
                val local = localById[wordId]
                if (local == null || cloudLast > local.lastReviewedEpochMs) {
                    if (cloudItem.word.isNotBlank()) merged.add(cloudItem)
                }
            }

            if (merged.isNotEmpty()) {
                roomDb.srsDao().upsertAll(merged)
            }

            // Upload local reviews that have been practiced or are missing in cloud
            val toUpload = localList.filter { item ->
                item.lastReviewedEpochMs > 0L || item.wordId !in seenCloud
            }.take(250)

            toUpload.forEach { item ->
                val payload = mapOf(
                    "wordId" to item.wordId,
                    "word" to item.word,
                    "phonetic" to item.phonetic,
                    "arabicMeaning" to item.arabicMeaning,
                    "exampleEn" to item.exampleEn,
                    "level" to item.level,
                    "domain" to item.domain,
                    "repetitions" to item.repetitions,
                    "intervalDays" to item.intervalDays,
                    "easeFactor" to item.easeFactor.toDouble(),
                    "nextReviewEpochMs" to item.nextReviewEpochMs,
                    "lastReviewedEpochMs" to item.lastReviewedEpochMs,
                    "lapseCount" to item.lapseCount
                )
                runCatching { col.document(item.wordId.take(100)).set(payload).await() }
            }

            Result.success(merged.size + toUpload.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(SYNC_TAG, "SRS cloud sync failed: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Syncs user-imported books under `users/{uid}/books` across devices.
     */
    suspend fun syncBooksWithCloud(userId: String): Result<Int> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext Result.failure(IllegalArgumentException("No userId"))
        try {
            val col = firestore.collection("users").document(userId).collection("books")
            val cloudSnap = runCatching { col.get().await() }.getOrNull()
            var restored = 0

            cloudSnap?.documents?.forEach { doc ->
                val bookId = doc.getString("id") ?: doc.id
                if (roomDb.booksDao().getBook(bookId) == null) {
                    val title = doc.getString("title").orEmpty()
                    val body = doc.getString("fullTextEn").orEmpty()
                    if (title.isNotBlank() && body.isNotBlank()) {
                        val chunks = BookRepository.chunkText(body, 2800)
                        roomDb.booksDao().insertBook(
                            BookEntity(
                                id = bookId,
                                title = title,
                                arabicTitle = doc.getString("arabicTitle").orEmpty().ifBlank { title },
                                description = doc.getString("description").orEmpty(),
                                source = "imported",
                                totalChapters = chunks.size.coerceAtLeast(1),
                                isBuiltIn = false
                            )
                        )
                        roomDb.booksDao().insertChapters(
                            chunks.mapIndexed { idx, chunk ->
                                BookChapterEntity(
                                    id = "${bookId}_ch_$idx",
                                    bookId = bookId,
                                    chapterIndex = idx,
                                    level = "B1",
                                    title = "Chapter ${idx + 1}",
                                    arabicTitle = "الفصل ${idx + 1}",
                                    contentEn = chunk
                                )
                            }
                        )
                        restored++
                    }
                }
            }
            Result.success(restored)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadImportedBookToCloud(
        userId: String,
        book: BookEntity,
        chapters: List<BookChapterEntity>
    ) = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext
        val fullBody = chapters.joinToString("\n\n") { it.contentEn }.take(90_000)
        val payload = mapOf(
            "id" to book.id,
            "title" to book.title,
            "arabicTitle" to book.arabicTitle,
            "description" to book.description,
            "fullTextEn" to fullBody,
            "updatedAtMs" to System.currentTimeMillis()
        )
        runCatching {
            firestore.collection("users").document(userId)
                .collection("books").document(book.id.take(100))
                .set(payload).await()
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // On-Demand Specialty Packs (Medical, Engineering, Business, IELTS)
    // ─────────────────────────────────────────────────────────────────────────────

    suspend fun fetchSpecialtyPackCatalog(): List<SpecialtyPackDescriptor> = withContext(Dispatchers.IO) {
        val defaults = defaultSpecialtyCatalog()
        val cloudSnap = runCatching { firestore.collection("specialty_packs").get().await() }.getOrNull()
        if (cloudSnap == null || cloudSnap.isEmpty) return@withContext defaults

        val byId = defaults.associateBy { it.id }.toMutableMap()
        cloudSnap.documents.forEach { doc ->
            val id = doc.id
            val titleEn = doc.getString("titleEn").orEmpty()
            val titleAr = doc.getString("titleAr").orEmpty()
            if (titleEn.isNotBlank()) {
                val base = byId[id]
                byId[id] = SpecialtyPackDescriptor(
                    id = id,
                    titleEn = titleEn,
                    titleAr = titleAr.ifBlank { titleEn },
                    domainLabel = doc.getString("domainLabel") ?: base?.domainLabel ?: titleEn,
                    levelRange = doc.getString("levelRange") ?: base?.levelRange ?: "B1–C1",
                    descriptionAr = doc.getString("descriptionAr") ?: base?.descriptionAr.orEmpty(),
                    estimatedSizeKb = (doc.getLong("estimatedSizeKb") ?: base?.estimatedSizeKb?.toLong() ?: 24L).toInt(),
                    wordCount = (doc.getLong("wordCount") ?: base?.wordCount?.toLong() ?: 10L).toInt()
                )
            }
        }
        byId.values.toList()
    }

    suspend fun downloadSpecialtyPack(packId: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val sourceTag = "pack_$packId"
            val domainLabel = defaultSpecialtyCatalog().firstOrNull { it.id == packId }?.domainLabel ?: packId
            val items = mutableListOf<CurriculumVocabEntity>()

            val cloudDoc = runCatching {
                firestore.collection("specialty_packs").document(packId).get().await()
            }.getOrNull()

            @Suppress("UNCHECKED_CAST")
            val rawWords = cloudDoc?.get("words") as? List<Map<String, Any?>>
            if (!rawWords.isNullOrEmpty()) {
                rawWords.forEachIndexed { idx, row ->
                    val word = row["word"]?.toString().orEmpty()
                    val arabic = row["arabic"]?.toString().orEmpty()
                    if (word.isNotBlank() && arabic.isNotBlank()) {
                        items.add(
                            CurriculumVocabEntity(
                                id = "pack_${packId}_$idx",
                                word = word,
                                phonetic = row["phonetic"]?.toString().orEmpty(),
                                pos = row["pos"]?.toString() ?: "term",
                                level = row["level"]?.toString() ?: "B2",
                                domain = domainLabel,
                                arabic = arabic,
                                definitionEn = row["definitionEn"]?.toString().orEmpty(),
                                exampleEn = row["exampleEn"]?.toString().orEmpty(),
                                exampleAr = row["exampleAr"]?.toString().orEmpty(),
                                source = sourceTag
                            )
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                items.addAll(builtInPackTerms(packId, domainLabel, sourceTag))
            }

            roomDb.curriculumDao().insertVocab(items)
            roomDb.srsDao().insertIfMissing(
                items.map { v ->
                    SpacedRepetitionEntity(
                        wordId = v.id,
                        word = v.word,
                        phonetic = v.phonetic,
                        arabicMeaning = v.arabic,
                        exampleEn = v.exampleEn,
                        level = v.level,
                        domain = v.domain
                    )
                }
            )
            Result.success(items.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSpecialtyPack(packId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val sourceTag = "pack_$packId"
            val domainLabel = defaultSpecialtyCatalog().firstOrNull { it.id == packId }?.domainLabel ?: packId
            roomDb.curriculumDao().deleteVocabBySource(sourceTag)
            roomDb.srsDao().deleteByDomain(domainLabel)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun defaultSpecialtyCatalog(): List<SpecialtyPackDescriptor> = listOf(
        SpecialtyPackDescriptor(
            id = "medical",
            titleEn = "Medical & Clinical Terminology",
            titleAr = "الحزمة الطبية والسريرية",
            domainLabel = "Medical Pack",
            levelRange = "B2–C1",
            descriptionAr = "مصطلحات التشخيص، العيادات، الصيدلة والتقارير الطبية مع أمثلة سريرية.",
            estimatedSizeKb = 18,
            wordCount = 10
        ),
        SpecialtyPackDescriptor(
            id = "engineering",
            titleEn = "Engineering & Geoscience Core",
            titleAr = "حزمة الهندسة والعلوم التطبيقية",
            domainLabel = "Engineering Pack",
            levelRange = "B2–C1",
            descriptionAr = "مفردات الهندسة المدنية، الميكانيكية، البرمجيات والمواصفات الفنية.",
            estimatedSizeKb = 18,
            wordCount = 10
        ),
        SpecialtyPackDescriptor(
            id = "business",
            titleEn = "Executive Business & Finance",
            titleAr = "حزمة الأعمال والإدارة والمالية",
            domainLabel = "Business Pack",
            levelRange = "B1–C1",
            descriptionAr = "مفردات الاجتماعات، التفاوض، التمويل، العقود وريادة الأعمال.",
            estimatedSizeKb = 17,
            wordCount = 10
        ),
        SpecialtyPackDescriptor(
            id = "ielts",
            titleEn = "IELTS Academic High-Band 7.5+",
            titleAr = "حزمة IELTS الأكاديمية المتقدمة",
            domainLabel = "IELTS Pack",
            levelRange = "B2–C2",
            descriptionAr = "مفردات الربط الأكاديمي، المقالات البحثية والوصف البياني لاجتياز الآيلتس.",
            estimatedSizeKb = 19,
            wordCount = 10
        )
    )

    private fun builtInPackTerms(
        packId: String,
        domainLabel: String,
        sourceTag: String
    ): List<CurriculumVocabEntity> {
        val raw = when (packId) {
            "medical" -> listOf(
                listOf("diagnosis", "/ˌdaɪ.əɡˈnoʊ.sɪs/", "noun", "B2", "تشخيص طبي", "The doctor confirmed an early diagnosis.", "أكد الطبيب تشخيصاً مبكراً."),
                listOf("prognosis", "/prɑːɡˈnoʊ.sɪs/", "noun", "C1", "مآل / توقع سير المرض", "With early therapy, the prognosis is favorable.", "مع العلاج المبكر يكون تطور الحالة مبشراً."),
                listOf("symptom", "/ˈsɪmp.təm/", "noun", "B1", "عَرَض مرضي", "Fever is a common symptom of infection.", "الحمى عرض شائع للعدوى."),
                listOf("prescription", "/prɪˈskrɪp.ʃən/", "noun", "B1", "وصفة طبية", "Take this prescription to the pharmacy.", "خذ هذه الوصفة إلى الصيدلية."),
                listOf("inflammation", "/ˌɪn.fləˈmeɪ.ʃən/", "noun", "B2", "التهاب", "The medication reduces joint inflammation.", "يقلل الدواء من التهاب المفاصل."),
                listOf("hypertension", "/ˌhaɪ.pərˈten.ʃən/", "noun", "C1", "ارتفاع ضغط الدم", "Regular exercise helps control hypertension.", "تساعد الرياضة المنتظمة في ضبط ضغط الدم."),
                listOf("dosage", "/ˈdoʊ.sɪdʒ/", "noun", "B2", "الجرعة الدوائية", "Never exceed the recommended dosage.", "لا تتجاوز الجرعة الموصى بها أبداً."),
                listOf("triage", "/ˈtriː.ɑːʒ/", "noun", "C1", "فرز الحالات الطارئة", "The emergency room uses rapid triage.", "يستخدم قسم الطوارئ الفرز السريع للحالات."),
                listOf("biopsy", "/ˈbaɪ.ɑːp.si/", "noun", "C1", "خزعة طبية", "The specialist ordered a tissue biopsy.", "طلب المختص أخذ خزعة نسيجية."),
                listOf("immunity", "/ɪˈmjuː.nə.ti/", "noun", "B2", "مناعة", "Vaccines strengthen long-term immunity.", "تقوي اللقاحات المناعة طويلة الأمد.")
            )
            "engineering" -> listOf(
                listOf("tolerance", "/ˈtɑːl.ər.əns/", "noun", "C1", "التفاوت المسموح هندسياً", "Aerospace parts require tight dimensional tolerance.", "تتطلب قطع الطيران تفاوتاً قياسياً دقيقاً."),
                listOf("calibration", "/ˌkæl.əˈbreɪ.ʃən/", "noun", "B2", "معايرة الأجهزة", "Sensor calibration ensures accurate readings.", "تضمن معايرة المستشعرات قراءات دقيقة."),
                listOf("torque", "/tɔːrk/", "noun", "B2", "عزم الدوران", "Electric motors deliver instant torque.", "توفر المحركات الكهربائية عزم دوران فوري."),
                listOf("tensile", "/ˈten.səl/", "adj", "C1", "مقاوم للشد", "Steel cables have high tensile strength.", "تتمتع الكابلات الفولاذية بقوة شد عالية."),
                listOf("blueprint", "/ˈbluː.prɪnt/", "noun", "B2", "مخطط هندسي", "The structural engineer reviewed every blueprint.", "راجع المهندس الإنشائي كل مخطط هندسي."),
                listOf("fatigue", "/fəˈtiːɡ/", "noun", "C1", "إجهاد المعدن", "Repeated stress can cause metal fatigue.", "قد يسبب الإجهاد المتكرر تعباً معدنياً."),
                listOf("throughput", "/ˈθruː.pʊt/", "noun", "C1", "معدل الإنتاجية / النقل", "Caching doubled the server throughput.", "ضاعف التخزين المؤقت معدل معالجة الخادم."),
                listOf("redundancy", "/rɪˈdʌn.dən.si/", "noun", "C1", "نظام احتياطي للأمان", "Critical servers rely on power redundancy.", "تعتمد الخوادم الحرجة على مصادر طاقة احتياطية."),
                listOf("schematic", "/skɪˈmæt.ɪk/", "noun", "C1", "رسم تخطيطي للدوائر", "Check the circuit schematic before soldering.", "تحقق من مخطط الدائرة قبل اللحام."),
                listOf("prototype", "/ˈproʊ.tə.taɪp/", "noun", "B2", "نموذج أولي", "We tested a working hardware prototype.", "اختبرنا نموذجاً أولياً عملياً للعتاد.")
            )
            "business" -> listOf(
                listOf("stakeholder", "/ˈsteɪkˌhoʊl.dər/", "noun", "B2", "صاحب مصلحة / شريك", "All key stakeholders approved the roadmap.", "وافق جميع أصحاب المصلحة على خارطة الطريق."),
                listOf("leverage", "/ˈlev.ər.ɪdʒ/", "verb", "B2", "يستثمر / يوظف بذكاء", "We can leverage local partnerships to grow.", "يمكننا توظيف الشراكات المحلية للنمو."),
                listOf("milestone", "/ˈmaɪl.stoʊn/", "noun", "B2", "مرحلة إنجاز رئيسية", "Launching the app was our Q2 milestone.", "كان إطلاق التطبيق إنجازنا الرئيسي في الربع الثاني."),
                listOf("benchmark", "/ˈbentʃ.mɑːrk/", "noun", "C1", "معيار قياس الأداء", "Speed became the new industry benchmark.", "أصبحت السرعة المعيار الجديد في القطاع."),
                listOf("acquisition", "/ˌæk.wɪˈzɪʃ.ən/", "noun", "C1", "استحواذ تجاري", "The acquisition expanded our regional reach.", "وسّع الاستحواذ نطاق حضورنا الإقليمي."),
                listOf("liquidity", "/lɪˈkwɪd.ə.ti/", "noun", "C1", "السيولة المالية", "High liquidity protects startups during downturns.", "تحمي السيولة العالية الشركات الناشئة وقت الأزمات."),
                listOf("deliverable", "/dɪˈlɪv.ər.ə.bəl/", "noun", "B2", "مُخرج قابل للتسليم", "Each sprint ends with a concrete deliverable.", "ينتهي كل سباق عمل بمخرج ملموس."),
                listOf("feasibility", "/ˌfiː.zəˈbɪl.ə.ti/", "noun", "C1", "جدوى اقتصادية / تقنية", "The team completed a market feasibility study.", "أنجز الفريق دراسة جدوى للسوق."),
                listOf("scalability", "/ˌskeɪ.ləˈbɪl.ə.ti/", "noun", "C1", "قابلية التوسع", "Cloud architecture guarantees scalability.", "تضمن البنية السحابية قابلية التوسع."),
                listOf("consensus", "/kənˈsen.səs/", "noun", "C1", "إجماع / توافق", "The board reached a unanimous consensus.", "توصل المجلس إلى توافق جماعي.")
            )
            else -> listOf(
                listOf("ubiquitous", "/juːˈbɪk.wɪ.təs/", "adj", "C2", "منتشر في كل مكان", "Smartphones have become ubiquitous in classrooms.", "أصبحت الهواتف الذكية منتشرة في كل الفصول الدراسية."),
                listOf("mitigate", "/ˈmɪt.ɪ.ɡeɪt/", "verb", "C1", "يخفف من حدة", "Green spaces help mitigate urban heat.", "تساعد المساحات الخضراء في تخفيف حرارة المدن."),
                listOf("exacerbate", "/ɪɡˈzæs.ər.beɪt/", "verb", "C2", "يفاقم / يزيد سوءاً", "Delayed action may exacerbate the shortage.", "قد يفاقم التأخر من أزمة النقص."),
                listOf("empirical", "/ɪmˈpɪr.ɪ.kəl/", "adj", "C1", "تجريبي / قائم على الدليل", "The essay cites strong empirical evidence.", "يستشهد المقال بأدلة تجريبية قوية."),
                listOf("consequently", "/ˈkɑːn.sə.kwent.li/", "adv", "B2", "وبناءً على ذلك", "Demand rose sharply; consequently, prices climbed.", "ارتفع الطلب بحدة؛ وبناءً على ذلك صعدت الأسعار."),
                listOf("nevertheless", "/ˌnev.ər.ðəˈles/", "adv", "B2", "ومع ذلك", "The task was tough; nevertheless, we succeeded.", "كانت المهمة صعبة؛ ومع ذلك نجحنا."),
                listOf("paradigm", "/ˈpær.ə.daɪm/", "noun", "C1", "نموذج فكري / منهج", "Remote work created a new career paradigm.", "أوجد العمل عن بُعد نموذجاً مهنياً جديداً."),
                listOf("corroborate", "/kəˈrɑː.bə.reɪt/", "verb", "C2", "يدعم / يؤكد بالبرهان", "Two recent studies corroborate this finding.", "تؤكد دراستان حديثتان هذه النتيجة."),
                listOf("disparity", "/dɪˈspær.ə.ti/", "noun", "C1", "تفاوت / فجوة", "Policies aim to narrow regional disparity.", "تهدف السياسات إلى تقليص الفجوة الإقليمية."),
                listOf("fluctuate", "/ˈflʌk.tʃu.eɪt/", "verb", "B2", "يتذبذب / يتقلب", "Energy prices fluctuate across seasons.", "تتذبذب أسعار الطاقة عبر الفصول.")
            )
        }
        return raw.mapIndexed { idx, row ->
            CurriculumVocabEntity(
                id = "pack_${packId}_$idx",
                word = row[0],
                phonetic = row[1],
                pos = row[2],
                level = row[3],
                domain = domainLabel,
                arabic = row[4],
                definitionEn = row[5],
                exampleEn = row[5],
                exampleAr = row[6],
                source = sourceTag
            )
        }
    }
}

data class SpecialtyPackDescriptor(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val domainLabel: String,
    val levelRange: String,
    val descriptionAr: String,
    val estimatedSizeKb: Int,
    val wordCount: Int
)

