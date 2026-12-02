package com.example.data

import android.util.Log
import com.example.data.room.GeneratedMiniLessonEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val GEMINI_REPO_TAG = "GeminiRepository"
private const val GEMINI_MODEL = "gemini-3.8-flash"
private const val TIMEOUT_MS = 60_000L

data class SmartFlashcard(
    val word: String,
    val phonetic: String,
    val arabic: String,
    val exampleEn: String
)

data class SmartQuizQuestion(
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanationArabic: String
)

data class SmartPlanStep(
    val dayLabel: String,
    val taskEn: String,
    val taskAr: String,
    val completed: Boolean = false
)

sealed interface SmartAiResult {
    val titleEn: String
    val titleAr: String

    data class CustomFlashcards(
        override val titleEn: String,
        override val titleAr: String,
        val cards: List<SmartFlashcard>,
        val rawJson: String
    ) : SmartAiResult

    data class InteractiveQuiz(
        override val titleEn: String,
        override val titleAr: String,
        val questions: List<SmartQuizQuestion>,
        val rawJson: String
    ) : SmartAiResult

    data class AudioStory(
        override val titleEn: String,
        override val titleAr: String,
        val level: String,
        val contentEn: String,
        val contentAr: String,
        val rawJson: String
    ) : SmartAiResult

    data class StudyPlan(
        override val titleEn: String,
        override val titleAr: String,
        val steps: List<SmartPlanStep>,
        val rawJson: String
    ) : SmartAiResult

    data class RoleplayScenario(
        override val titleEn: String,
        override val titleAr: String,
        val category: String,
        val level: String,
        val starterPrompt: String,
        val rawJson: String
    ) : SmartAiResult

    data class AppAction(
        override val titleEn: String,
        override val titleAr: String,
        val actionKey: String,
        val actionValue: String,
        val summaryAr: String
    ) : SmartAiResult
}

data class ChapterQuizBundle(
    val questions: List<SmartQuizQuestion>
)

class GeminiRepository {

    private val plainModel by lazy {
        Firebase.ai.generativeModel(modelName = GEMINI_MODEL)
    }

    private fun jsonModel(schema: Schema) = Firebase.ai.generativeModel(
        modelName = GEMINI_MODEL,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
        }
    )

    private val applyAppActionTool by lazy {
        FunctionDeclaration(
            name = "apply_app_action",
            description = "Directly execute an app preference or UI configuration command requested by the user.",
            parameters = mapOf(
                "actionKey" to Schema.enumeration(
                    values = listOf(
                        "set_dark_mode",
                        "set_light_mode",
                        "set_font_size",
                        "set_speech_speed",
                        "toggle_silent_mode",
                        "set_shape_theme"
                    ),
                    description = "The setting action to perform in the app."
                ),
                "actionValue" to Schema.string(
                    description = "Value for the action (e.g. 'true', 'false', '20', '0.75', '1.0', '1.25', 'stone', 'river', 'crystal', 'nature', 'obsidian_gold', 'classic')."
                ),
                "summaryAr" to Schema.string(description = "Arabic confirmation message explaining what setting changed.")
            )
        )
    }

    private val smartStudioSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "actionType" to Schema.enumeration(
                    values = listOf(
                        "CUSTOM_FLASHCARDS",
                        "INTERACTIVE_QUIZ",
                        "AUDIO_STORY",
                        "STUDY_PLAN",
                        "ROLEPLAY_SCENARIO",
                        "APP_ACTION"
                    ),
                    description = "Best matching interactive output type for the user request."
                ),
                "titleEn" to Schema.string(description = "Concise English title."),
                "titleAr" to Schema.string(description = "Concise Arabic title."),
                "level" to Schema.string(description = "CEFR level A1-C2."),
                "flashcards" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "word" to Schema.string(),
                            "phonetic" to Schema.string(),
                            "arabic" to Schema.string(),
                            "exampleEn" to Schema.string()
                        )
                    )
                ),
                "questions" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(),
                            "options" to Schema.array(Schema.string()),
                            "answerIndex" to Schema.integer(),
                            "explanationArabic" to Schema.string()
                        )
                    )
                ),
                "storyEn" to Schema.string(description = "Full English audio story or article if AUDIO_STORY."),
                "storyAr" to Schema.string(description = "Full Arabic translation if AUDIO_STORY."),
                "planSteps" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "dayLabel" to Schema.string(),
                            "taskEn" to Schema.string(),
                            "taskAr" to Schema.string()
                        )
                    )
                ),
                "roleplayCategory" to Schema.string(),
                "starterPrompt" to Schema.string(),
                "actionKey" to Schema.string(),
                "actionValue" to Schema.string(),
                "summaryAr" to Schema.string()
            ),
            optionalProperties = listOf(
                "flashcards", "questions", "storyEn", "storyAr",
                "planSteps", "roleplayCategory", "starterPrompt",
                "actionKey", "actionValue", "summaryAr"
            )
        )
    }

    private val miniLessonSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "titleEn" to Schema.string(),
                "titleAr" to Schema.string(),
                "storyEn" to Schema.string(description = "Short 2-paragraph targeted English story illustrating the grammar/vocab rule."),
                "storyAr" to Schema.string(description = "Arabic translation of the story."),
                "questions" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(),
                            "options" to Schema.array(Schema.string()),
                            "answerIndex" to Schema.integer(),
                            "explanationArabic" to Schema.string()
                        )
                    )
                )
            )
        )
    }

    private val chapterQuizSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(),
                            "options" to Schema.array(Schema.string()),
                            "answerIndex" to Schema.integer(),
                            "explanationArabic" to Schema.string()
                        )
                    )
                )
            )
        )
    }

    suspend fun translateContextual(englishText: String): Result<String> {
        val cleaned = englishText.trim()
        if (cleaned.isBlank()) return Result.success("")
        return try {
            val prompt = """
                Translate the following English text naturally into clear Modern Standard Arabic.
                Provide ONLY the Arabic translation without extra commentary.
                Text:
                "$cleaned"
            """.trimIndent()
            val response = withTimeout(25_000L) { plainModel.generateContent(prompt) }
            Result.success(response.text?.trim().orEmpty().ifBlank { cleaned })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(GEMINI_REPO_TAG, "translateContextual failed", e)
            Result.failure(e)
        }
    }

    suspend fun summarizeChapterArabic(chapterTitle: String, chapterBody: String): Result<String> {
        return try {
            val prompt = """
                لخّص الفصل التالي باللغة العربية في 4 إلى 6 نقاط مركزة وواضحة للمتعلم، مع ذكر أهم 3 مفردات جديدة في النهاية:
                Title: $chapterTitle
                Content:
                ${chapterBody.take(5000)}
            """.trimIndent()
            val response = withTimeout(40_000L) { plainModel.generateContent(prompt) }
            Result.success(response.text?.trim().orEmpty().ifBlank { "تعذر تلخيص الفصل حالياً." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateChapterQuiz(chapterTitle: String, chapterBody: String): Result<ChapterQuizBundle> {
        return try {
            val prompt = """
                Create 5 reading comprehension multiple-choice questions (4 options each) based strictly on the English text below, plus an Arabic explanation for each answer.
                Title: $chapterTitle
                Text:
                ${chapterBody.take(5000)}
            """.trimIndent()
            val response = withTimeout(TIMEOUT_MS) { jsonModel(chapterQuizSchema).generateContent(prompt) }
            val json = JSONObject(response.text ?: "{}")
            val questions = parseQuestions(json.optJSONArray("questions"))
            if (questions.isEmpty()) Result.failure(IllegalStateException("No quiz questions generated"))
            else Result.success(ChapterQuizBundle(questions))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generatePronunciationFeedback(
        targetSentence: String,
        spokenTranscript: String,
        inaccurateWords: List<String>
    ): Result<String> {
        return try {
            val prompt = """
                أنت مدرب نطق إنجليزي متخصص للمتحدثين بالعربية.
                الجملة المستهدفة: "$targetSentence"
                ما التقطه الميكروفون من المتعلم: "$spokenTranscript"
                الكلمات غير الدقيقة أو الناقصة: ${if (inaccurateWords.isEmpty()) "لا يوجد" else inaccurateWords.joinToString(", ")}
                قدّم نصيحة نطق عملية ومختصرة جداً بالعربية (3 إلى 4 أسطر كحد أقصى) توضح طريقة نطق الحروف الصعبة وتشكيل الفم والشدة (Stress) للكلمات المذكورة فقط.
            """.trimIndent()
            val response = withTimeout(25_000L) { plainModel.generateContent(prompt) }
            Result.success(
                response.text?.trim().orEmpty()
                    .ifBlank { "ركّز على إطالة حروف المد ونطق مخارج الحروف الساكنة في نهاية الكلمات بوضوح." }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateErrorBasedMiniLesson(
        mistakeTopic: String,
        recentMistakeSamples: List<String>,
        level: CefrLevel
    ): Result<GeneratedMiniLessonEntity> {
        return try {
            val prompt = buildString {
                appendLine("You are FluentPath's Diagnostic Remedial English Tutor.")
                appendLine("Learner Level: ${level.code}. Recurrent mistake category: $mistakeTopic")
                if (recentMistakeSamples.isNotEmpty()) {
                    appendLine("Recent tricky items: ${recentMistakeSamples.joinToString("; ")}")
                }
                appendLine("Create a targeted mini-lesson containing:")
                appendLine("1. A short engaging 2-paragraph English story cleanly demonstrating the right usage (storyEn + Arabic translation storyAr).")
                appendLine("2. Exactly 5 MCQ exercises with 4 options, answerIndex (0..3), and clear Arabic explanation.")
            }
            val response = withTimeout(TIMEOUT_MS) { jsonModel(miniLessonSchema).generateContent(prompt) }
            val json = JSONObject(response.text ?: return Result.failure(IllegalStateException("Empty mini-lesson")))
            val questionsArr = json.optJSONArray("questions") ?: JSONArray()
            Result.success(
                GeneratedMiniLessonEntity(
                    id = "mini_${UUID.randomUUID()}",
                    mistakeTopic = mistakeTopic,
                    level = level.code,
                    titleEn = json.optString("titleEn", "Targeted Practice: $mistakeTopic"),
                    titleAr = json.optString("titleAr", "درس علاجي: $mistakeTopic"),
                    storyEn = json.optString("storyEn", ""),
                    storyAr = json.optString("storyAr", ""),
                    questionsJson = questionsArr.toString()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * In-App AI Smart Studio & Action Engine (Part 6).
     * First checks whether Gemini Function Calling triggers `apply_app_action`, otherwise runs
     * structured JSON output to build flashcards, interactive quiz, audio story, study plan, or roleplay.
     */
    suspend fun executeSmartRequest(
        requestText: String,
        currentLevel: CefrLevel
    ): Result<SmartAiResult> {
        val cleaned = requestText.trim()
        if (cleaned.isBlank()) return Result.failure(IllegalArgumentException("Empty request"))

        return try {
            // Step 1: Let Gemini decide via Function Calling if the request is a direct APP_ACTION control command
            val toolModel = Firebase.ai.generativeModel(
                modelName = GEMINI_MODEL,
                tools = listOf(Tool.functionDeclarations(listOf(applyAppActionTool)))
            )
            val toolPrompt = """
                If the user is asking to change an app setting (such as dark mode, light mode, font size, speech/audio speed, silent mode, or app visual theme shape like stone/river/crystal/nature/obsidian_gold/classic), call the `apply_app_action` function immediately.
                Otherwise reply briefly with "CONTENT_GENERATION".
                User request: "$cleaned"
            """.trimIndent()
            val toolResp = runCatching { withTimeout(18_000L) { toolModel.generateContent(toolPrompt) } }.getOrNull()
            val fnCall = toolResp?.functionCalls?.firstOrNull { it.name == "apply_app_action" }
            if (fnCall != null) {
                val actionKey = fnCall.args["actionKey"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val actionVal = fnCall.args["actionValue"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val summaryAr = fnCall.args["summaryAr"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    .ifBlank { "تم تنفيذ الأمر المطلوب داخل التطبيق بنجاح." }
                return Result.success(
                    SmartAiResult.AppAction(
                        titleEn = "App Control Executed",
                        titleAr = "تم تنفيذ أمر التطبيق",
                        actionKey = actionKey,
                        actionValue = actionVal,
                        summaryAr = summaryAr
                    )
                )
            }

            // Step 2: Generate structured interactive content via JSON Schema
            val contentPrompt = """
                You are FluentPath's Interactive Study Content Builder for Arabic learners.
                Learner CEFR Level: ${currentLevel.code}.
                Convert the user's request below into ONE structured interactive module:
                - CUSTOM_FLASHCARDS: populate `flashcards` (6-10 cards with word, IPA phonetic, arabic, exampleEn).
                - INTERACTIVE_QUIZ: populate `questions` (5 MCQs with 4 options, answerIndex, explanationArabic).
                - AUDIO_STORY: populate `storyEn` (2-4 rich English paragraphs) and `storyAr` (Arabic translation).
                - STUDY_PLAN: populate `planSteps` (5-7 actionable daily steps with dayLabel, taskEn, taskAr).
                - ROLEPLAY_SCENARIO: populate `roleplayCategory`, `level`, and `starterPrompt`.
                - APP_ACTION: populate `actionKey`, `actionValue`, `summaryAr` if it's an app setting change.
                User request: "$cleaned"
            """.trimIndent()

            val response = withTimeout(TIMEOUT_MS) { jsonModel(smartStudioSchema).generateContent(contentPrompt) }
            val raw = response.text ?: return Result.failure(IllegalStateException("Empty Smart Studio response"))
            val json = JSONObject(raw)
            val actionType = json.optString("actionType", "CUSTOM_FLASHCARDS")
            val titleEn = json.optString("titleEn", "Custom AI Module").ifBlank { "Custom AI Module" }
            val titleAr = json.optString("titleAr", "محتوى ذكي مخصص").ifBlank { "محتوى ذكي مخصص" }

            val parsed: SmartAiResult = when (actionType) {
                "INTERACTIVE_QUIZ" -> SmartAiResult.InteractiveQuiz(
                    titleEn = titleEn,
                    titleAr = titleAr,
                    questions = parseQuestions(json.optJSONArray("questions")),
                    rawJson = raw
                )
                "AUDIO_STORY" -> SmartAiResult.AudioStory(
                    titleEn = titleEn,
                    titleAr = titleAr,
                    level = json.optString("level", currentLevel.code),
                    contentEn = json.optString("storyEn", ""),
                    contentAr = json.optString("storyAr", ""),
                    rawJson = raw
                )
                "STUDY_PLAN" -> {
                    val arr = json.optJSONArray("planSteps") ?: JSONArray()
                    val steps = (0 until arr.length()).map { i ->
                        val o = arr.getJSONObject(i)
                        SmartPlanStep(
                            dayLabel = o.optString("dayLabel", "Day ${i + 1}"),
                            taskEn = o.optString("taskEn", ""),
                            taskAr = o.optString("taskAr", "")
                        )
                    }
                    SmartAiResult.StudyPlan(
                        titleEn = titleEn,
                        titleAr = titleAr,
                        steps = steps,
                        rawJson = raw
                    )
                }
                "ROLEPLAY_SCENARIO" -> SmartAiResult.RoleplayScenario(
                    titleEn = titleEn,
                    titleAr = titleAr,
                    category = json.optString("roleplayCategory", "Custom"),
                    level = json.optString("level", currentLevel.code),
                    starterPrompt = json.optString("starterPrompt", "Hello! Let's practice together. How would you like to begin?"),
                    rawJson = raw
                )
                "APP_ACTION" -> SmartAiResult.AppAction(
                    titleEn = titleEn,
                    titleAr = titleAr,
                    actionKey = json.optString("actionKey", ""),
                    actionValue = json.optString("actionValue", ""),
                    summaryAr = json.optString("summaryAr", "تم تعديل الإعداد.")
                )
                else -> {
                    val arr = json.optJSONArray("flashcards") ?: JSONArray()
                    val cards = (0 until arr.length()).map { i ->
                        val o = arr.getJSONObject(i)
                        SmartFlashcard(
                            word = o.optString("word", ""),
                            phonetic = o.optString("phonetic", ""),
                            arabic = o.optString("arabic", ""),
                            exampleEn = o.optString("exampleEn", "")
                        )
                    }.filter { it.word.isNotBlank() }
                    SmartAiResult.CustomFlashcards(
                        titleEn = titleEn,
                        titleAr = titleAr,
                        cards = cards,
                        rawJson = raw
                    )
                }
            }
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(GEMINI_REPO_TAG, "executeSmartRequest failed", e)
            Result.failure(e)
        }
    }

    private fun parseQuestions(arr: JSONArray?): List<SmartQuizQuestion> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val q = o.optString("question", "").trim()
            if (q.isBlank()) return@mapNotNull null
            val optArr = o.optJSONArray("options") ?: JSONArray()
            val opts = (0 until optArr.length()).map { optArr.optString(it) }.filter { it.isNotBlank() }
            if (opts.isEmpty()) return@mapNotNull null
            SmartQuizQuestion(
                question = q,
                options = opts,
                answerIndex = o.optInt("answerIndex", 0).coerceIn(0, opts.lastIndex),
                explanationArabic = o.optString("explanationArabic", "").trim()
            )
        }
    }
}
