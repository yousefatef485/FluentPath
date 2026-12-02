package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.AppSettingsStore
import com.example.data.room.CurriculumLessonEntity
import com.example.data.room.CurriculumVocabEntity
import com.example.data.room.FluentPathDatabase
import com.example.data.room.IdiomPhrasalEntity
import com.example.data.room.SpacedRepetitionEntity
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val SEEDER_TAG = "CurriculumSeeder"

data class DeltaSeedReport(
    val insertedVocabulary: Int = 0,
    val insertedLessons: Int = 0,
    val insertedRoleplays: Int = 0,
    val insertedIdioms: Int = 0,
    val appliedVersion: Int = 0
) {
    val totalInserted: Int
        get() = insertedVocabulary + insertedLessons + insertedRoleplays + insertedIdioms
}

/**
 * Non-destructive curriculum database seeder (Room + Bundled JSON + Firestore Delta Sync).
 *
 * Uses DataStore key `LOCAL_CURRICULUM_VERSION` to track installed bundled packs and
 * `@Insert(onConflict = OnConflictStrategy.IGNORE)` to append new vocabulary, lessons, idioms,
 * and roleplay scenarios without ever overwriting existing SM-2 schedules, bookmarks, or
 * lesson completion progress.
 */
object CurriculumDatabaseSeeder {

    const val CURRENT_LOCAL_CURRICULUM_VERSION = 1

    private val BUNDLED_PACK_ASSETS = listOf(
        "curriculum/general_cefr_pack.json",
        "curriculum/geophysics_exploration_pack.json",
        "curriculum/business_academic_pack.json"
    )

    suspend fun seedIfNeeded(
        context: Context,
        db: FluentPathDatabase,
        settingsStore: AppSettingsStore = AppSettingsStore(context)
    ): DeltaSeedReport = withContext(Dispatchers.IO) {
        try {
            val localDao = db.localCurriculumDao()
            val savedVersion = settingsStore.getLocalCurriculumVersion()
            val vocabCount = localDao.countVocabulary()

            if (savedVersion >= CURRENT_LOCAL_CURRICULUM_VERSION && vocabCount > 0) {
                return@withContext DeltaSeedReport(appliedVersion = savedVersion)
            }

            var totalVocab = 0
            var totalLessons = 0
            var totalRoleplays = 0
            var totalIdioms = 0

            BUNDLED_PACK_ASSETS.forEach { assetPath ->
                val raw = runCatching {
                    context.assets.open(assetPath).bufferedReader().use { it.readText() }
                }.getOrNull() ?: return@forEach

                val report = applyPackJsonDelta(
                    packJson = JSONObject(raw),
                    db = db
                )
                totalVocab += report.insertedVocabulary
                totalLessons += report.insertedLessons
                totalRoleplays += report.insertedRoleplays
                totalIdioms += report.insertedIdioms
            }

            settingsStore.setLocalCurriculumVersion(CURRENT_LOCAL_CURRICULUM_VERSION)

            DeltaSeedReport(
                insertedVocabulary = totalVocab,
                insertedLessons = totalLessons,
                insertedRoleplays = totalRoleplays,
                insertedIdioms = totalIdioms,
                appliedVersion = CURRENT_LOCAL_CURRICULUM_VERSION
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(SEEDER_TAG, "Failed non-destructive bundled seeding: ${e.message}", e)
            DeltaSeedReport()
        }
    }

    /**
     * Fetches packs or individual items from Firestore `curriculum_updates` and inserts only
     * newly added items using `OnConflictStrategy.IGNORE`.
     */
    suspend fun syncCurriculumUpdatesFromFirestore(
        firestore: FirebaseFirestore,
        db: FluentPathDatabase,
        settingsStore: AppSettingsStore
    ): Result<DeltaSeedReport> = withContext(Dispatchers.IO) {
        try {
            val snapshot = firestore.collection("curriculum_updates").get().await()
            if (snapshot.isEmpty) {
                return@withContext Result.success(
                    DeltaSeedReport(appliedVersion = settingsStore.getLocalCurriculumVersion())
                )
            }

            var totalVocab = 0
            var totalLessons = 0
            var totalRoleplays = 0
            var totalIdioms = 0
            var maxVersion = settingsStore.getLocalCurriculumVersion()

            val singleVocabs = mutableListOf<VocabularyEntity>()
            val singleLessons = mutableListOf<GrammarLessonEntity>()
            val singleRoleplays = mutableListOf<RoleplayScenarioEntity>()
            val singleIdioms = mutableListOf<IdiomEntity>()

            snapshot.documents.forEach { doc ->
                val docVersion = (doc.getLong("version") ?: 0L).toInt()
                if (docVersion > maxVersion) maxVersion = docVersion

                // Support full pack documents (containing vocabulary/grammar_lessons/roleplay_scenarios/idioms arrays)
                val hasPackArrays = doc.get("vocabulary") is List<*> ||
                    doc.get("grammar_lessons") is List<*> ||
                    doc.get("roleplay_scenarios") is List<*> ||
                    doc.get("idioms") is List<*>

                if (hasPackArrays) {
                    val packReport = applyPackMapDelta(doc.data.orEmpty(), doc.id, db)
                    totalVocab += packReport.insertedVocabulary
                    totalLessons += packReport.insertedLessons
                    totalRoleplays += packReport.insertedRoleplays
                    totalIdioms += packReport.insertedIdioms
                } else {
                    parseSingleFirestoreDoc(doc, singleVocabs, singleLessons, singleRoleplays, singleIdioms)
                }
            }

            val singleReport = insertIgnoreAll(
                db = db,
                vocabs = singleVocabs,
                lessons = singleLessons,
                roleplays = singleRoleplays,
                idioms = singleIdioms
            )
            totalVocab += singleReport.insertedVocabulary
            totalLessons += singleReport.insertedLessons
            totalRoleplays += singleReport.insertedRoleplays
            totalIdioms += singleReport.insertedIdioms

            if (maxVersion > settingsStore.getLocalCurriculumVersion()) {
                settingsStore.setLocalCurriculumVersion(maxVersion)
            }

            Result.success(
                DeltaSeedReport(
                    insertedVocabulary = totalVocab,
                    insertedLessons = totalLessons,
                    insertedRoleplays = totalRoleplays,
                    insertedIdioms = totalIdioms,
                    appliedVersion = maxVersion
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(SEEDER_TAG, "Firestore delta sync failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun applyPackJsonDelta(packJson: JSONObject, db: FluentPathDatabase): DeltaSeedReport {
        val packId = packJson.optString("pack_id", "general_cefr_v1")
        val defaultDomain = packJson.optString("domain", "General")

        val vocabs = buildList {
            val arr = packJson.optJSONArray("vocabulary") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                val word = o.optString("word").ifBlank { continue }
                add(
                    VocabularyEntity(
                        id = id,
                        word = word,
                        phonetic = o.optString("phonetic"),
                        arabicMeaning = o.optString("arabicMeaning"),
                        englishDefinition = o.optString("englishDefinition"),
                        exampleSentence = o.optString("exampleSentence"),
                        exampleTranslation = o.optString("exampleTranslation"),
                        cefrLevel = o.optString("cefrLevel", "B1"),
                        domain = o.optString("domain", defaultDomain),
                        register = o.optString("register", "Formal"),
                        packId = packId
                    )
                )
            }
        }

        val lessons = buildList {
            val arr = packJson.optJSONArray("grammar_lessons") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                add(
                    GrammarLessonEntity(
                        id = id,
                        titleAr = o.optString("titleAr"),
                        titleEn = o.optString("titleEn"),
                        cefrLevel = o.optString("cefrLevel", "B1"),
                        explanationAr = o.optString("explanationAr"),
                        formula = o.optString("formula"),
                        examplesJson = o.optJSONArray("examples")?.toString()
                            ?: o.optString("examplesJson", "[]"),
                        quizQuestionsJson = o.optJSONArray("quiz_questions")?.toString()
                            ?: o.optString("quizQuestionsJson", "[]")
                    )
                )
            }
        }

        val roleplays = buildList {
            val arr = packJson.optJSONArray("roleplay_scenarios") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                add(
                    RoleplayScenarioEntity(
                        id = id,
                        titleAr = o.optString("titleAr"),
                        titleEn = o.optString("titleEn"),
                        domain = o.optString("domain", defaultDomain),
                        cefrLevel = o.optString("cefrLevel", "B1"),
                        aiSystemPrompt = o.optString("aiSystemPrompt"),
                        openingLine = o.optString("openingLine"),
                        suggestedRepliesJson = o.optJSONArray("suggested_replies")?.toString()
                            ?: o.optString("suggestedRepliesJson", "[]")
                    )
                )
            }
        }

        val idioms = buildList {
            val arr = packJson.optJSONArray("idioms") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { continue }
                add(
                    IdiomEntity(
                        id = id,
                        phrase = o.optString("phrase"),
                        meaningAr = o.optString("meaningAr"),
                        literalTranslationAr = o.optString("literalTranslationAr"),
                        exampleSentence = o.optString("exampleSentence"),
                        exampleTranslation = o.optString("exampleTranslation"),
                        cefrLevel = o.optString("cefrLevel", "B1")
                    )
                )
            }
        }

        return insertIgnoreAll(db, vocabs, lessons, roleplays, idioms)
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun applyPackMapDelta(
        data: Map<String, Any>,
        fallbackPackId: String,
        db: FluentPathDatabase
    ): DeltaSeedReport {
        val packId = data["pack_id"]?.toString() ?: fallbackPackId
        val defaultDomain = data["domain"]?.toString() ?: "General"

        val vocabs = (data["vocabulary"] as? List<Map<String, Any?>>).orEmpty().mapNotNull { row ->
            val word = row["word"]?.toString().orEmpty()
            val ar = row["arabicMeaning"]?.toString().orEmpty()
            if (word.isBlank() || ar.isBlank()) return@mapNotNull null
            val id = row["id"]?.toString()?.takeIf { it.isNotBlank() } ?: "cloud_${word.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
            VocabularyEntity(
                id = id,
                word = word,
                phonetic = row["phonetic"]?.toString().orEmpty(),
                arabicMeaning = ar,
                englishDefinition = row["englishDefinition"]?.toString().orEmpty(),
                exampleSentence = row["exampleSentence"]?.toString().orEmpty(),
                exampleTranslation = row["exampleTranslation"]?.toString().orEmpty(),
                cefrLevel = row["cefrLevel"]?.toString() ?: "B1",
                domain = row["domain"]?.toString() ?: defaultDomain,
                register = row["register"]?.toString() ?: "Formal",
                packId = packId
            )
        }

        val lessons = (data["grammar_lessons"] as? List<Map<String, Any?>>).orEmpty().mapNotNull { row ->
            val titleEn = row["titleEn"]?.toString().orEmpty()
            if (titleEn.isBlank()) return@mapNotNull null
            val id = row["id"]?.toString()?.takeIf { it.isNotBlank() } ?: "cloud_gr_${titleEn.hashCode()}"
            GrammarLessonEntity(
                id = id,
                titleAr = row["titleAr"]?.toString().orEmpty(),
                titleEn = titleEn,
                cefrLevel = row["cefrLevel"]?.toString() ?: "B1",
                explanationAr = row["explanationAr"]?.toString().orEmpty(),
                formula = row["formula"]?.toString().orEmpty(),
                examplesJson = toJsonArrayString(row["examples"] ?: row["examplesJson"]),
                quizQuestionsJson = toJsonArrayString(row["quiz_questions"] ?: row["quizQuestionsJson"])
            )
        }

        val roleplays = (data["roleplay_scenarios"] as? List<Map<String, Any?>>).orEmpty().mapNotNull { row ->
            val titleEn = row["titleEn"]?.toString().orEmpty()
            if (titleEn.isBlank()) return@mapNotNull null
            val id = row["id"]?.toString()?.takeIf { it.isNotBlank() } ?: "cloud_rp_${titleEn.hashCode()}"
            RoleplayScenarioEntity(
                id = id,
                titleAr = row["titleAr"]?.toString().orEmpty(),
                titleEn = titleEn,
                domain = row["domain"]?.toString() ?: defaultDomain,
                cefrLevel = row["cefrLevel"]?.toString() ?: "B1",
                aiSystemPrompt = row["aiSystemPrompt"]?.toString().orEmpty(),
                openingLine = row["openingLine"]?.toString().orEmpty(),
                suggestedRepliesJson = toJsonArrayString(row["suggested_replies"] ?: row["suggestedRepliesJson"])
            )
        }

        val idioms = (data["idioms"] as? List<Map<String, Any?>>).orEmpty().mapNotNull { row ->
            val phrase = row["phrase"]?.toString().orEmpty()
            if (phrase.isBlank()) return@mapNotNull null
            val id = row["id"]?.toString()?.takeIf { it.isNotBlank() } ?: "cloud_idm_${phrase.hashCode()}"
            IdiomEntity(
                id = id,
                phrase = phrase,
                meaningAr = row["meaningAr"]?.toString().orEmpty(),
                literalTranslationAr = row["literalTranslationAr"]?.toString().orEmpty(),
                exampleSentence = row["exampleSentence"]?.toString().orEmpty(),
                exampleTranslation = row["exampleTranslation"]?.toString().orEmpty(),
                cefrLevel = row["cefrLevel"]?.toString() ?: "B1"
            )
        }

        return insertIgnoreAll(db, vocabs, lessons, roleplays, idioms)
    }

    private fun parseSingleFirestoreDoc(
        doc: DocumentSnapshot,
        vocabs: MutableList<VocabularyEntity>,
        lessons: MutableList<GrammarLessonEntity>,
        roleplays: MutableList<RoleplayScenarioEntity>,
        idioms: MutableList<IdiomEntity>
    ) {
        when (doc.getString("kind").orEmpty().lowercase()) {
            "lesson" -> {
                val titleEn = doc.getString("titleEn").orEmpty()
                if (titleEn.isNotBlank()) {
                    lessons.add(
                        GrammarLessonEntity(
                            id = "cloud_${doc.id}",
                            titleAr = doc.getString("titleAr").orEmpty(),
                            titleEn = titleEn,
                            cefrLevel = doc.getString("cefrLevel") ?: doc.getString("level") ?: "B1",
                            explanationAr = doc.getString("explanationAr").orEmpty(),
                            formula = doc.getString("formula").orEmpty(),
                            examplesJson = doc.getString("examplesJson") ?: "[]",
                            quizQuestionsJson = doc.getString("quizQuestionsJson") ?: "[]"
                        )
                    )
                }
            }
            "roleplay" -> {
                val titleEn = doc.getString("titleEn").orEmpty()
                if (titleEn.isNotBlank()) {
                    roleplays.add(
                        RoleplayScenarioEntity(
                            id = "cloud_${doc.id}",
                            titleAr = doc.getString("titleAr").orEmpty(),
                            titleEn = titleEn,
                            domain = doc.getString("domain") ?: "General",
                            cefrLevel = doc.getString("cefrLevel") ?: doc.getString("level") ?: "B1",
                            aiSystemPrompt = doc.getString("aiSystemPrompt").orEmpty(),
                            openingLine = doc.getString("openingLine").orEmpty(),
                            suggestedRepliesJson = doc.getString("suggestedRepliesJson") ?: "[]"
                        )
                    )
                }
            }
            "idiom" -> {
                val phrase = doc.getString("phrase").orEmpty()
                if (phrase.isNotBlank()) {
                    idioms.add(
                        IdiomEntity(
                            id = "cloud_${doc.id}",
                            phrase = phrase,
                            meaningAr = doc.getString("meaningAr").orEmpty(),
                            literalTranslationAr = doc.getString("literalTranslationAr").orEmpty(),
                            exampleSentence = doc.getString("exampleSentence").orEmpty(),
                            exampleTranslation = doc.getString("exampleTranslation").orEmpty(),
                            cefrLevel = doc.getString("cefrLevel") ?: "B1"
                        )
                    )
                }
            }
            else -> {
                val word = doc.getString("word").orEmpty()
                val arabic = doc.getString("arabicMeaning") ?: doc.getString("arabic").orEmpty()
                if (word.isNotBlank() && arabic.isNotBlank()) {
                    vocabs.add(
                        VocabularyEntity(
                            id = "cloud_${doc.id}",
                            word = word,
                            phonetic = doc.getString("phonetic").orEmpty(),
                            arabicMeaning = arabic,
                            englishDefinition = doc.getString("englishDefinition")
                                ?: doc.getString("definitionEn").orEmpty(),
                            exampleSentence = doc.getString("exampleSentence")
                                ?: doc.getString("exampleEn").orEmpty(),
                            exampleTranslation = doc.getString("exampleTranslation")
                                ?: doc.getString("exampleAr").orEmpty(),
                            cefrLevel = doc.getString("cefrLevel") ?: doc.getString("level") ?: "B1",
                            domain = doc.getString("domain") ?: "General",
                            register = doc.getString("register") ?: "Formal",
                            packId = "cloud_updates"
                        )
                    )
                }
            }
        }
    }

    private suspend fun insertIgnoreAll(
        db: FluentPathDatabase,
        vocabs: List<VocabularyEntity>,
        lessons: List<GrammarLessonEntity>,
        roleplays: List<RoleplayScenarioEntity>,
        idioms: List<IdiomEntity>
    ): DeltaSeedReport {
        val localDao = db.localCurriculumDao()
        val insertedVocab = if (vocabs.isNotEmpty()) {
            val rows = localDao.insertVocabularyIgnore(vocabs)
            // Keep legacy curriculum_vocab & SRS queue synced non-destructively too
            db.curriculumDao().insertVocabIgnore(
                vocabs.map { v ->
                    CurriculumVocabEntity(
                        id = v.id,
                        word = v.word,
                        phonetic = v.phonetic,
                        pos = v.register.lowercase(),
                        level = v.cefrLevel,
                        domain = v.domain,
                        arabic = v.arabicMeaning,
                        definitionEn = v.englishDefinition,
                        exampleEn = v.exampleSentence,
                        exampleAr = v.exampleTranslation,
                        source = v.packId
                    )
                }
            )
            db.srsDao().insertIfMissing(
                vocabs.take(15).map { v ->
                    SpacedRepetitionEntity(
                        wordId = v.id,
                        word = v.word,
                        phonetic = v.phonetic,
                        arabicMeaning = v.arabicMeaning,
                        exampleEn = v.exampleSentence,
                        level = v.cefrLevel,
                        domain = v.domain
                    )
                }
            )
            rows.count { it != -1L }
        } else 0

        val insertedLessons = if (lessons.isNotEmpty()) {
            val rows = localDao.insertGrammarLessonsIgnore(lessons)
            db.curriculumDao().insertLessonsIgnore(
                lessons.map { l ->
                    CurriculumLessonEntity(
                        id = l.id,
                        level = l.cefrLevel,
                        titleEn = l.titleEn,
                        titleAr = l.titleAr,
                        explanationAr = l.explanationAr,
                        examplesJson = l.examplesJson,
                        quizQuestion = l.formula,
                        quizOptionsJson = l.quizQuestionsJson,
                        quizAnswerIndex = 0
                    )
                }
            )
            rows.count { it != -1L }
        } else 0

        val insertedRoleplays = if (roleplays.isNotEmpty()) {
            val rows = localDao.insertRoleplayScenariosIgnore(roleplays)
            db.curriculumDao().insertRoleplayScenariosIgnore(
                roleplays.map { r ->
                    com.example.data.room.RoleplayScenarioEntity(
                        id = r.id,
                        category = r.domain,
                        level = r.cefrLevel,
                        titleEn = r.titleEn,
                        titleAr = r.titleAr,
                        starterPrompt = r.openingLine
                    )
                }
            )
            rows.count { it != -1L }
        } else 0

        val insertedIdioms = if (idioms.isNotEmpty()) {
            val rows = localDao.insertIdiomsIgnore(idioms)
            db.curriculumDao().insertIdiomsIgnore(
                idioms.map { idm ->
                    IdiomPhrasalEntity(
                        id = idm.id,
                        type = "idiom",
                        phrase = idm.phrase,
                        meaningEn = idm.exampleSentence,
                        meaningAr = idm.meaningAr,
                        example = idm.exampleSentence
                    )
                }
            )
            rows.count { it != -1L }
        } else 0

        return DeltaSeedReport(
            insertedVocabulary = insertedVocab,
            insertedLessons = insertedLessons,
            insertedRoleplays = insertedRoleplays,
            insertedIdioms = insertedIdioms
        )
    }

    private fun toJsonArrayString(value: Any?): String {
        return when (value) {
            is String -> value.ifBlank { "[]" }
            is List<*> -> JSONArray(value).toString()
            else -> "[]"
        }
    }
}
