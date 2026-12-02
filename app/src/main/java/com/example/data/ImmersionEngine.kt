package com.example.data

import com.example.data.room.SpacedRepetitionEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class ImmersionMood(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val subtitleAr: String,
    val emoji: String
) {
    DAILY_DIALOGUE(
        id = "daily_dialogue",
        labelAr = "محادثة يومية",
        labelEn = "Daily Conversation",
        subtitleAr = "حوارات واقعية في المقهى، العمل، والسفر",
        emoji = "💬"
    ),
    STORIES_ARTICLES(
        id = "stories_articles",
        labelAr = "قصص ومقالات",
        labelEn = "Stories & Articles",
        subtitleAr = "قصص قصيرة هادئة وفقرات قراءة مسموعة",
        emoji = "📖"
    ),
    GEOLOGY_EXPLORATION(
        id = "geology_exploration",
        labelAr = "الجيولوجيا والاستكشاف",
        labelEn = "Geology & Exploration",
        subtitleAr = "مصطلحات الحقل، الصخور، والبعثات العلمية",
        emoji = "🪨"
    );

    companion object {
        fun fromId(raw: String?): ImmersionMood =
            entries.firstOrNull { it.id == raw || it.name.equals(raw, ignoreCase = true) } ?: DAILY_DIALOGUE
    }
}

data class ImmersionDialogueChallenge(
    val line1Speaker: String,
    val line1En: String,
    val line2Speaker: String,
    val line2WithBlankEn: String,
    val line2CompleteEn: String,
    val line2CompleteAr: String,
    val missingPhrase: String,
    val options: List<String>
)

data class ImmersionSessionContent(
    val mood: ImmersionMood,
    val titleEn: String,
    val titleAr: String,
    val sentences: List<String>,
    val sentenceTranslationsAr: List<String> = emptyList(),
    val arabicSummary: String,
    val targetWords: List<String>,
    val dialogueChallenge: ImmersionDialogueChallenge,
    val chatOpeningEn: String,
    val chatOpeningAr: String,
    val chatPersonaTitle: String,
    val generatedByAi: Boolean = false
)

data class MicroChatMessage(
    val isUser: Boolean,
    val textEn: String,
    val hintAr: String = ""
)

/**
 * Builds 3-stage Context & Dialogue Immersion sessions (Stage 1 Context Listen+Read,
 * Stage 2 Interactive Dialogue Completion, Stage 3 3-Turn Micro-Chat) and silently weaves
 * words looked up previously in Room (Invisible Context Review) without any flip cards.
 */
object ImmersionSessionGenerator {

    suspend fun generateSession(
        mood: ImmersionMood,
        level: CefrLevel,
        invisibleReviewWords: List<SpacedRepetitionEntity>,
        geminiRepository: GeminiRepository,
        sessionSeed: Int = 0
    ): ImmersionSessionContent {
        val reviewTerms = invisibleReviewWords
            .asSequence()
            .map { it.word.trim() }
            .filter { it.length in 3..26 && it.none { ch -> ch == '\n' } }
            .distinctBy { it.lowercase(Locale.US) }
            .take(4)
            .toList()

        if (geminiRepository.resolveEffectiveApiKey().isNotBlank()) {
            val aiSession = runCatching {
                generateViaGemini(mood, level, reviewTerms, geminiRepository)
            }.getOrNull()
            if (aiSession != null) return aiSession
        }

        return buildOfflineSession(mood, level, reviewTerms, sessionSeed)
    }

    private suspend fun generateViaGemini(
        mood: ImmersionMood,
        level: CefrLevel,
        reviewTerms: List<String>,
        geminiRepository: GeminiRepository
    ): ImmersionSessionContent? {
        val weaveNote = if (reviewTerms.isNotEmpty()) {
            "Naturally weave these previously encountered user words into the reading passage or dialogue: ${reviewTerms.joinToString(", ")}."
        } else {
            "Choose 3 practical high-frequency expressions suitable for ${level.code} level."
        }

        val prompt = """
            You are FluentPath's calm English immersion designer.
            Create a 4-minute contextual English immersion session with NO flashcards.
            Mood/Topic: ${mood.labelEn} (${mood.subtitleAr})
            CEFR Level: ${level.code} (${level.label})
            $weaveNote

            Respond strictly with a single valid JSON object matching this schema:
            {
              "titleEn": "Short clear English title",
              "titleAr": "عنوان عربي موجز ومشجع",
              "sentences": [
                "Sentence 1 (10-18 words).",
                "Sentence 2.",
                "Sentence 3.",
                "Sentence 4."
              ],
              "sentenceTranslationsAr": [
                "الترجمة العربية الدقيقة للجملة 1",
                "الترجمة العربية الدقيقة للجملة 2",
                "الترجمة العربية الدقيقة للجملة 3",
                "الترجمة العربية الدقيقة للجملة 4"
              ],
              "arabicSummary": "ملخص عربي واضح ومريح للفقرة في جملتين.",
              "targetWords": ["word1", "word2", "word3"],
              "dialogue": {
                "line1Speaker": "Maya",
                "line1En": "Realistic first line of dialogue.",
                "line2Speaker": "You",
                "line2WithBlankEn": "Realistic reply with _____ in place of missingPhrase.",
                "line2CompleteEn": "Exact same reply with missingPhrase filled in.",
                "line2CompleteAr": "ترجمة الرد الكامل بالعربية.",
                "missingPhrase": "key phrase",
                "options": ["key phrase", "wrong option 1", "wrong option 2"]
              },
              "chatOpeningEn": "Friendly 1-sentence opening question from an AI conversation partner using the topic.",
              "chatOpeningAr": "تلميح عربي مشجع للمستخدم للرد.",
              "chatPersonaTitle": "AI Partner role name in Arabic"
            }
        """.trimIndent()

        val raw = geminiRepository.generateRawJsonPrompt(prompt) ?: return null
        val obj = JSONObject(raw)
        val sentencesArr = obj.optJSONArray("sentences") ?: return null
        val sentences = (0 until sentencesArr.length())
            .mapNotNull { sentencesArr.optString(it).trim().takeIf { s -> s.isNotBlank() } }
        if (sentences.size < 2) return null

        val transArr = obj.optJSONArray("sentenceTranslationsAr")
        val sentenceTranslationsAr = if (transArr != null) {
            (0 until transArr.length()).map { transArr.optString(it, "").trim() }
        } else emptyList()

        val targetsArr = obj.optJSONArray("targetWords") ?: JSONArray()
        val parsedTargets = (0 until targetsArr.length())
            .mapNotNull { targetsArr.optString(it).trim().takeIf { w -> w.isNotBlank() } }
            .ifEmpty { reviewTerms }

        val dlg = obj.optJSONObject("dialogue") ?: return null
        val optsArr = dlg.optJSONArray("options") ?: return null
        val opts = (0 until optsArr.length())
            .mapNotNull { optsArr.optString(it).trim().takeIf { s -> s.isNotBlank() } }
            .distinct()
        val missing = dlg.optString("missingPhrase").trim()
        if (missing.isBlank() || opts.size < 2) return null
        val normalizedOpts = if (opts.any { it.equals(missing, ignoreCase = true) }) opts else listOf(missing) + opts

        return ImmersionSessionContent(
            mood = mood,
            titleEn = obj.optString("titleEn", mood.labelEn),
            titleAr = obj.optString("titleAr", mood.labelAr),
            sentences = sentences,
            sentenceTranslationsAr = sentenceTranslationsAr,
            arabicSummary = obj.optString("arabicSummary", mood.subtitleAr),
            targetWords = (parsedTargets + reviewTerms).distinctBy { it.lowercase(Locale.US) }.take(5),
            dialogueChallenge = ImmersionDialogueChallenge(
                line1Speaker = dlg.optString("line1Speaker", "Alex"),
                line1En = dlg.optString("line1En"),
                line2Speaker = dlg.optString("line2Speaker", "You"),
                line2WithBlankEn = dlg.optString("line2WithBlankEn"),
                line2CompleteEn = dlg.optString("line2CompleteEn"),
                line2CompleteAr = dlg.optString("line2CompleteAr"),
                missingPhrase = missing,
                options = normalizedOpts.shuffled()
            ),
            chatOpeningEn = obj.optString("chatOpeningEn", "What do you think about this topic?"),
            chatOpeningAr = obj.optString("chatOpeningAr", "أجب بجملة قصيرة أو استخدم الكلمات الجديدة أعلاه."),
            chatPersonaTitle = obj.optString("chatPersonaTitle", "شريك المحادثة الذكي"),
            generatedByAi = true
        )
    }

    fun buildOfflineSession(
        mood: ImmersionMood,
        level: CefrLevel,
        reviewTerms: List<String>,
        sessionSeed: Int = 0
    ): ImmersionSessionContent {
        val base = when (mood) {
            ImmersionMood.DAILY_DIALOGUE -> {
                val templates = listOf(
                    ImmersionSessionContent(
                        mood = mood,
                        titleEn = "Morning Order & Quick Catch-up",
                        titleAr = "حديث الصباح وطلب القهوة بلباقة",
                        sentences = listOf(
                            "When Liam walks into the neighborhood cafe, the barista greets him warmly.",
                            "Instead of rushing, he takes a moment to ask for a fresh pour-over coffee.",
                            "Clear, polite phrasing helps turn a brief daily errand into a comfortable conversation.",
                            "Before leaving, he confirms the schedule for his afternoon team call."
                        ),
                        sentenceTranslationsAr = listOf(
                            "عندما يدخل ليام إلى مقهى الحي، يرحّب به صانع القهوة بحرارة.",
                            "بدلاً من الاستعجال، يأخذ لحظة لطلب قهوة طازجة مُحضّرة بالتقطير.",
                            "تساعد الصياغة الواضحة والمهذّبة على تحويل أي مهمة يومية سريعة إلى حديث مريح.",
                            "وقبل المغادرة، يتأكّد من جدول مكالمة فريقه في فترة الظهيرة."
                        ),
                        arabicSummary = "مشهد صباحي هادئ يوضح كيف تجعل التعبيرات المهذبة والبسيطة أي حديث يومي أكثر سلاسة وطبيعية.",
                        targetWords = listOf("neighborhood", "polite", "confirm", "schedule"),
                        dialogueChallenge = ImmersionDialogueChallenge(
                            line1Speaker = "Barista",
                            line1En = "Good morning! Would you like your usual medium roast today?",
                            line2Speaker = "You",
                            line2WithBlankEn = "Yes please, and could you _____ if the Wi-Fi password changed?",
                            line2CompleteEn = "Yes please, and could you confirm if the Wi-Fi password changed?",
                            line2CompleteAr = "نعم من فضلك، وهل يمكنك تأكيد ما إذا تغيّرت كلمة مرور الواي فاي؟",
                            missingPhrase = "confirm",
                            options = listOf("confirm", "borrow", "cancel")
                        ),
                        chatOpeningEn = "Hi! I'm your barista this morning. How is your day starting so far?",
                        chatOpeningAr = "أخبره كيف يبدأ يومك أو اطلب مشروبك المفضل بجملة قصيرة.",
                        chatPersonaTitle = "صديق المقهى"
                    ),
                    ImmersionSessionContent(
                        mood = mood,
                        titleEn = "Coordinating Plans with a Colleague",
                        titleAr = "تنسيق المواعيد والخطط في العمل",
                        sentences = listOf(
                            "During a busy Tuesday morning, Sara checks in with her teammate before the client meeting.",
                            "They compare notes briefly so nobody misses an important update or deadline.",
                            "Using calm expressions like 'let's double-check' keeps teamwork smooth and respectful.",
                            "After agreeing on the next steps, they share a quick summary by message."
                        ),
                        sentenceTranslationsAr = listOf(
                            "خلال صباح يوم ثلاثاء حافل، تتواصل سارة مع زميلها في الفريق قبل اجتماع العميل.",
                            "يقارنان الملاحظات باختصار حتى لا يفوت أحد أي تحديث مهم أو موعد نهائي.",
                            "يساعد استخدام تعبيرات هادئة مثل «دعنا نراجع مرة أخرى» على بقاء العمل الجماعي سلساً ومحترماً.",
                            "بعد الاتفاق على الخطوات التالية، يتشاركان ملخصاً سريعاً عبر رسالة."
                        ),
                        arabicSummary = "حوار عملي واقعي يركّز على التنسيق الهادئ وتبادل الملاحظات بوضوح قبل الاجتماعات.",
                        targetWords = listOf("coordinate", "deadline", "update", "summary"),
                        dialogueChallenge = ImmersionDialogueChallenge(
                            line1Speaker = "Sara",
                            line1En = "Do we have everything ready before the client joins at ten?",
                            line2Speaker = "You",
                            line2WithBlankEn = "Almost! Let's _____ the final slides together in two minutes.",
                            line2CompleteEn = "Almost! Let's double-check the final slides together in two minutes.",
                            line2CompleteAr = "تقريباً! دعنا نراجع الشرائح النهائية معاً خلال دقيقتين.",
                            missingPhrase = "double-check",
                            options = listOf("double-check", "postpone", "ignore")
                        ),
                        chatOpeningEn = "Hey! Are we still on track for our afternoon review, or should we adjust the time?",
                        chatOpeningAr = "ردّ عليه لتأكيد الموعد أو اقتراح وقت بديل بعبارة طبيعية.",
                        chatPersonaTitle = "زميل العمل"
                    )
                )
                templates[sessionSeed.mod(templates.size)]
            }

            ImmersionMood.STORIES_ARTICLES -> {
                val templates = listOf(
                    ImmersionSessionContent(
                        mood = mood,
                        titleEn = "The Quiet Library by the Harbor",
                        titleAr = "المكتبة الهادئة بجوار الميناء",
                        sentences = listOf(
                            "Every evening after sunset, a warm amber lantern lights the wooden steps of the harbor library.",
                            "Travelers and local students gather inside to read journals, sketch maps, and exchange quiet stories.",
                            "One rainy Friday, a marine historian discovered an old logbook tucked behind the travel shelves.",
                            "Its handwritten margins revealed how coastal communities shared weather warnings across generations."
                        ),
                        sentenceTranslationsAr = listOf(
                            "كل مساء بعد غروب الشمس، يضيء فانوس عنبري دافئ الدرجات الخشبية لمكتبة الميناء.",
                            "يجتمع المسافرون والطلاب المحليون في الداخل لقراءة الدوريات ورسم الخرائط وتبادل القصص الهادئة.",
                            "في أحد أيام الجمعة الممطرة، اكتشف مؤرخ بحري سجلّ رحلات قديماً مخبأً خلف أرفف السفر.",
                            "وكشفت هوامشه المكتوبة بخط اليد كيف كانت المجتمعات الساحلية تتبادل تحذيرات الطقس عبر الأجيال."
                        ),
                        arabicSummary = "قصة قصيرة هادئة عن مكتبة ساحلية قديمة تضم سجلات تاريخية وتجمع المسافرين لتبادل الحكايات.",
                        targetWords = listOf("lantern", "gather", "discover", "generations"),
                        dialogueChallenge = ImmersionDialogueChallenge(
                            line1Speaker = "Librarian",
                            line1En = "Have you seen the old maritime logbook we placed in the reading corner?",
                            line2Speaker = "You",
                            line2WithBlankEn = "Yes, it is fascinating how those sailors _____ weather notes for years.",
                            line2CompleteEn = "Yes, it is fascinating how those sailors preserved weather notes for years.",
                            line2CompleteAr = "نعم، من المدهش كيف حافظ أولئك البحارة على ملاحظات الطقس لسنوات.",
                            missingPhrase = "preserved",
                            options = listOf("preserved", "hesitated", "misplaced")
                        ),
                        chatOpeningEn = "Welcome to the harbor library. What kind of story or article do you enjoy reading most?",
                        chatOpeningAr = "شاركه نوع القصص أو الكتب التي تحب قراءتها بجملة بسيطة.",
                        chatPersonaTitle = "راوي القصص"
                    ),
                    ImmersionSessionContent(
                        mood = mood,
                        titleEn = "Why Slow Reading Builds Deep Fluency",
                        titleAr = "لماذا تصنع القراءة المتأنية طلاقة أعمق",
                        sentences = listOf(
                            "Language grows naturally when we hear words inside real stories instead of isolated lists.",
                            "As your ear follows the rhythm of a paragraph, grammar patterns become intuitive and effortless.",
                            "Pausing briefly to notice a useful phrase helps anchor both its tone and context.",
                            "Just four calm minutes a day can steadily transform how confidently you express ideas."
                        ),
                        sentenceTranslationsAr = listOf(
                            "تنمو اللغة بشكل طبيعي عندما نسمع الكلمات داخل قصص حقيقية بدلاً من القوائم المعزولة.",
                            "وبينما تتابع أذنك إيقاع الفقرة، تصبح الأنماط النحوية بديهية وسلسة دون جهد.",
                            "يساعد التوقف للحظة لملاحظة عبارة مفيدة على ترسيخ نبرتها وسياقها معاً.",
                            "أربع دقائق هادئة فقط يومياً كفيلة بتحويل ثقتك في التعبير عن أفكارك باطّراد."
                        ),
                        arabicSummary = "مقال قصير يشرح سر اكتساب الطلاقة عبر الاستماع المتأني والقراءة داخل السياق اليومي.",
                        targetWords = listOf("context", "rhythm", "intuitive", "steadily"),
                        dialogueChallenge = ImmersionDialogueChallenge(
                            line1Speaker = "Mentor",
                            line1En = "Do you feel memorizing isolated lists helps you speak faster?",
                            line2Speaker = "You",
                            line2WithBlankEn = "Not really—hearing phrases in _____ helps me remember them naturally.",
                            line2CompleteEn = "Not really—hearing phrases in context helps me remember them naturally.",
                            line2CompleteAr = "ليس حقاً؛ سماع العبارات داخل سياقها يساعدني على تذكّرها بشكل طبيعي.",
                            missingPhrase = "context",
                            options = listOf("context", "isolation", "volume")
                        ),
                        chatOpeningEn = "Which new word or phrase from today's short article caught your attention most?",
                        chatOpeningAr = "اذكر كلمة أو فكرة لفتت انتباهك في المقال القصير.",
                        chatPersonaTitle = "محرر المقالات"
                    )
                )
                templates[sessionSeed.mod(templates.size)]
            }

            ImmersionMood.GEOLOGY_EXPLORATION -> {
                val templates = listOf(
                    ImmersionSessionContent(
                        mood = mood,
                        titleEn = "Reading Rock Strata in the Canyon",
                        titleAr = "قراءة الطبقات الصخرية في الوادي",
                        sentences = listOf(
                            "At dawn, the field geologist examines exposed sandstone strata along the eastern canyon wall.",
                            "Each distinct mineral band records an ancient shift in water flow, sediment, and climate.",
                            "Using a hand lens, she inspects fine quartz grains embedded beside subtle copper staining.",
                            "Documenting the outcrop accurately helps the team map how the basin evolved over millennia."
                        ),
                        sentenceTranslationsAr = listOf(
                            "عند الفجر، تفحص عالمة الجيولوجيا الميدانية طبقات الحجر الرملي المكشوفة على طول الجدار الشرقي للوادي.",
                            "يسجّل كل نطاق معدني مميز تحوّلاً قديماً في تدفق المياه والرواسب والمناخ.",
                            "وباستخدام عدسة يدوية، تدقّق في حبيبات الكوارتز الدقيقة المطمورة بجانب تصبغات النحاس الخفيفة.",
                            "يساعد توثيق المكشف الصخري بدقة الفريق على رسم خريطة تطور الحوض عبر آلاف السنين."
                        ),
                        arabicSummary = "فقرة استكشافية حقلية تشرح كيف يقرأ الجيولوجي طبقات الحجر الرملي ومعادن الكوارتز لتوثيق تاريخ الحوض الصخري.",
                        targetWords = listOf("strata", "sediment", "quartz", "outcrop"),
                        dialogueChallenge = ImmersionDialogueChallenge(
                            line1Speaker = "Lead Geologist",
                            line1En = "What stands out to you along the lower sandstone wall?",
                            line2Speaker = "You",
                            line2WithBlankEn = "Look at that sharp _____ line—it clearly separates two ancient sediment layers.",
                            line2CompleteEn = "Look at that sharp outcrop line—it clearly separates two ancient sediment layers.",
                            line2CompleteAr = "انظر إلى خط المكشف الصخري الواضح هذا؛ إنه يفصل بين طبقتين رسوبيتين قديمتين.",
                            missingPhrase = "outcrop",
                            options = listOf("outcrop", "forecast", "glossary")
                        ),
                        chatOpeningEn = "We just reached the canyon outcrop! Which rock layer or mineral detail should we log first?",
                        chatOpeningAr = "تخيّل أنك في جولة استكشافية وأجب عن الملاحظة الميدانية الأولى.",
                        chatPersonaTitle = "قائد البعثة الجيولوجية"
                    ),
                    ImmersionSessionContent(
                        mood = mood,
                        titleEn = "Basalt Formations & Mineral Veins",
                        titleAr = "تكوينات البازلت والعروق المعدنية",
                        sentences = listOf(
                            "High on the volcanic plateau, dark basalt columns cool into crisp geometric fractures.",
                            "Deep beneath the surface, hydrothermal fluids once carried dissolved minerals through narrow fissures.",
                            "Today, careful sampling reveals thin crystalline veins glistening inside the dense igneous rock.",
                            "Every collected specimen adds a vital clue about pressure and heat below the crust."
                        ),
                        sentenceTranslationsAr = listOf(
                            "عالياً فوق الهضبة البركانية، تبرد أعمدة البازلت الداكنة لتُشكّل شقوقاً هندسية واضحة.",
                            "في أعماق السطح، حملت السوائل الحرارية المائية يوماً ما معادن مذابة عبر شقوق ضيقة.",
                            "اليوم، تكشف العينات الدقيقة عن عروق بلورية رفيعة تلمع داخل الصخر الناري الكثيف.",
                            "تُضيف كل عيّنة يتم جمعها دليلاً حيوياً حول الضغط والحرارة أسفل القشرة الأرضية."
                        ),
                        arabicSummary = "جولة علمية فوق الهضبة البركانية تستعرض أعمدة البازلت والعروق البلورية التي تشكلت بفعل السوائل الحرارية.",
                        targetWords = listOf("basalt", "igneous", "specimen", "fractures"),
                        dialogueChallenge = ImmersionDialogueChallenge(
                            line1Speaker = "Field Partner",
                            line1En = "Should we carry this heavy rock sample back to the base camp?",
                            line2Speaker = "You",
                            line2WithBlankEn = "Yes, this _____ shows clear crystalline veins worth analyzing in the lab.",
                            line2CompleteEn = "Yes, this specimen shows clear crystalline veins worth analyzing in the lab.",
                            line2CompleteAr = "نعم، هذه العيّنة تُظهر عروقاً بلورية واضحة تستحق التحليل في المختبر.",
                            missingPhrase = "specimen",
                            options = listOf("specimen", "compass", "horizon")
                        ),
                        chatOpeningEn = "Great find on the plateau! How would you describe this mineral specimen in your field notes?",
                        chatOpeningAr = "صف العينة الصخرية بجملة قصيرة باستخدام المفردات الميدانية.",
                        chatPersonaTitle = "مستكشف المعادن"
                    )
                )
                templates[sessionSeed.mod(templates.size)]
            }
        }

        // Invisible Context Review: silently weave saved Room words into a realistic closing sentence
        val unseenInBase = reviewTerms.filter { term ->
            base.sentences.none { s -> s.contains(term, ignoreCase = true) }
        }
        val (finalSentences, finalTranslations) = if (unseenInBase.isNotEmpty()) {
            val (wovenSentence, wovenAr) = when (unseenInBase.size) {
                1 -> "Notice how naturally '${unseenInBase[0]}' fits right into today's ${level.code} context." to
                    "لاحظ كيف ينسجم مصطلح «${unseenInBase[0]}» بشكل طبيعي في سياق اليوم لمستوى ${level.code}."
                2 -> "As you listen again, pay gentle attention to '${unseenInBase[0]}' and '${unseenInBase[1]}' in this setting." to
                    "أثناء الاستماع مرة أخرى، انتبه بهدوء إلى «${unseenInBase[0]}» و«${unseenInBase[1]}» في هذا المشهد."
                else -> "Today's context also reinforces familiar terms like ${unseenInBase.take(3).joinToString(", ") { "'$it'" }} effortlessly." to
                    "يعزّز سياق اليوم أيضاً مصطلحات مألوفة مثل ${unseenInBase.take(3).joinToString("، ")} بكل سلاسة."
            }
            (base.sentences + wovenSentence) to (base.sentenceTranslationsAr + wovenAr)
        } else {
            base.sentences to base.sentenceTranslationsAr
        }

        val combinedTargets = (reviewTerms + base.targetWords)
            .distinctBy { it.lowercase(Locale.US) }
            .take(5)

        return base.copy(
            sentences = finalSentences,
            sentenceTranslationsAr = finalTranslations,
            targetWords = combinedTargets,
            generatedByAi = false
        )
    }

    suspend fun generateMicroChatReply(
        session: ImmersionSessionContent,
        history: List<MicroChatMessage>,
        userInput: String,
        turnNumber: Int,
        geminiRepository: GeminiRepository
    ): MicroChatMessage {
        val cleanInput = userInput.trim()
        if (geminiRepository.resolveEffectiveApiKey().isNotBlank()) {
            val historyBlock = history.joinToString("\n") {
                "${if (it.isUser) "Learner" else "Partner"}: ${it.textEn}"
            }
            val prompt = """
                You are ${session.chatPersonaTitle}, a warm, encouraging English conversation partner.
                Topic: ${session.titleEn} (${session.mood.labelEn})
                Target words to encourage gently: ${session.targetWords.joinToString(", ")}
                Current turn: $turnNumber of 3.
                Conversation so far:
                $historyBlock
                Learner just said: "$cleanInput"

                Respond in JSON ONLY:
                {
                  "replyEn": "Natural, warm 1-2 sentence reply in English. If turn < 3, end with a short inviting follow-up question. If turn == 3, warmly praise their progress and wrap up.",
                  "hintAr": "نصيحة عربية لطيفة ومشجعة في سطر واحد."
                }
            """.trimIndent()

            val aiJson = runCatching { geminiRepository.generateRawJsonPrompt(prompt) }.getOrNull()
            if (!aiJson.isNullOrBlank()) {
                val parsed = runCatching {
                    val obj = JSONObject(aiJson)
                    MicroChatMessage(
                        isUser = false,
                        textEn = obj.optString("replyEn").takeIf { it.isNotBlank() } ?: "",
                        hintAr = obj.optString("hintAr").ifBlank { "أحسنت! استمر بثقة." }
                    )
                }.getOrNull()
                if (parsed != null && parsed.textEn.isNotBlank()) return parsed
            }
        }

        // Offline contextual fallback (100% functional without internet)
        val usedTarget = session.targetWords.firstOrNull { cleanInput.contains(it, ignoreCase = true) }
        val nextSuggestion = session.targetWords.firstOrNull { !cleanInput.contains(it, ignoreCase = true) }
            ?: session.dialogueChallenge.missingPhrase

        return when (turnNumber) {
            1 -> MicroChatMessage(
                isUser = false,
                textEn = if (usedTarget != null) {
                    "Nice phrasing using '$usedTarget'! How would you explain what happens next in your own words?"
                } else {
                    "That sounds very natural! Could you add one detail using '$nextSuggestion'?"
                },
                hintAr = "تلميح: جرّب إدخال كلمة «$nextSuggestion» في ردك التالي."
            )
            2 -> MicroChatMessage(
                isUser = false,
                textEn = "I really like how clear your point is. For our final step, give one quick takeaway from '${session.titleEn}'.",
                hintAr = "تبقّى رد أخير واحد لإكمال المحادثة التطبيقية!"
            )
            else -> MicroChatMessage(
                isUser = false,
                textEn = "Wonderful conversation! You practiced real context smoothly today—keep up that calm rhythm.",
                hintAr = "ممتاز! أتممت التبادلات الثلاثة بنجاح."
            )
        }
    }
}
