package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.data.room.GeneratedMiniLessonEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

private const val GEMINI_REPO_TAG = "GeminiRepository"
private const val GEMINI_REST_BASE =
    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"
private const val TIMEOUT_MS = 60_000L
private const val PLACEHOLDER_KEY = "your_api_key_here"

class MissingGeminiApiKeyException :
    IllegalStateException("يرجى إضافة مفتاح Gemini API أولاً لتشغيل الميزة مباشرة.")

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

/**
 * Direct REST Gemini 2.5 Flash client via [HttpURLConnection].
 * Completely decoupled from FirebaseApp / FirebaseVertexAI so Guest Mode and
 * Smart Studio run independently using either a user-saved DataStore API key or
 * [BuildConfig.GEMINI_API_KEY].
 */
class GeminiRepository(
    private val userApiKeyProvider: suspend () -> String = { "" }
) {

    suspend fun resolveEffectiveApiKey(overrideKey: String = ""): String {
        val candidates = listOf(
            overrideKey.trim(),
            runCatching { userApiKeyProvider().trim() }.getOrDefault(""),
            runCatching { BuildConfig.GEMINI_API_KEY.trim() }.getOrDefault("")
        )
        return candidates.firstOrNull { key ->
            key.isNotBlank() && !key.equals(PLACEHOLDER_KEY, ignoreCase = true)
        }.orEmpty()
    }

    private suspend fun callGeminiRest(
        prompt: String,
        expectJson: Boolean,
        timeoutMs: Long = TIMEOUT_MS,
        apiKeyOverride: String = ""
    ): String {
        val apiKey = resolveEffectiveApiKey(apiKeyOverride)
        if (apiKey.isBlank()) {
            throw MissingGeminiApiKeyException()
        }

        return withTimeout(timeoutMs) {
            withContext(Dispatchers.IO) {
                val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
                val endpoint = "$GEMINI_REST_BASE?key=$encodedKey"
                var conn: HttpURLConnection? = null
                try {
                    conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 15_000
                        readTimeout = timeoutMs.toInt().coerceAtLeast(15_000)
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    }

                    val generationConfig = JSONObject().apply {
                        put("temperature", if (expectJson) 0.2 else 0.4)
                        if (expectJson) {
                            put("responseMimeType", "application/json")
                        }
                    }

                    val body = JSONObject().apply {
                        put(
                            "contents",
                            JSONArray().put(
                                JSONObject().apply {
                                    put("role", "user")
                                    put(
                                        "parts",
                                        JSONArray().put(JSONObject().put("text", prompt))
                                    )
                                }
                            )
                        )
                        put("generationConfig", generationConfig)
                    }.toString()

                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                        writer.write(body)
                    }

                    val code = conn.responseCode
                    if (code !in 200..299) {
                        val errText = runCatching {
                            conn.errorStream?.bufferedReader()?.use { it.readText() }
                        }.getOrNull().orEmpty()
                        val apiMessage = runCatching {
                            JSONObject(errText).optJSONObject("error")?.optString("message")
                        }.getOrNull().orEmpty()
                        val readable = apiMessage.ifBlank { "HTTP $code" }
                        throw IllegalStateException("خطأ من Gemini API: $readable")
                    }

                    val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                    extractCandidateText(responseText)
                } finally {
                    conn?.disconnect()
                }
            }
        }
    }

    private fun extractCandidateText(rawResponseJson: String): String {
        val root = JSONObject(rawResponseJson)
        val candidates = root.optJSONArray("candidates")
            ?: throw IllegalStateException("Empty candidates from Gemini API")
        if (candidates.length() == 0) {
            throw IllegalStateException("No candidate response returned by Gemini API")
        }
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts")
            ?: throw IllegalStateException("Missing response parts from Gemini API")

        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
            if (partText.isNotEmpty()) sb.append(partText)
        }
        return sb.toString().trim()
    }

    private fun cleanJsonFence(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        return trimmed
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }

    suspend fun generateRawJsonPrompt(prompt: String, timeoutMs: Long = 28_000L): String? {
        return try {
            cleanJsonFence(callGeminiRest(prompt = prompt, expectJson = true, timeoutMs = timeoutMs))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(GEMINI_REPO_TAG, "generateRawJsonPrompt fallback: ${e.message}")
            null
        }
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
            val text = callGeminiRest(prompt = prompt, expectJson = false, timeoutMs = 25_000L)
            Result.success(text.ifBlank { cleaned })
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
            val text = callGeminiRest(prompt = prompt, expectJson = false, timeoutMs = 40_000L)
            Result.success(text.ifBlank { "تعذر تلخيص الفصل حالياً." })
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
                Return ONLY valid JSON:
                {"questions":[{"question":"...","options":["A","B","C","D"],"answerIndex":0,"explanationArabic":"..."}]}
                Title: $chapterTitle
                Text:
                ${chapterBody.take(5000)}
            """.trimIndent()
            val raw = callGeminiRest(prompt = prompt, expectJson = true)
            val json = JSONObject(cleanJsonFence(raw))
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
            val text = callGeminiRest(prompt = prompt, expectJson = false, timeoutMs = 25_000L)
            Result.success(
                text.ifBlank { "ركّز على إطالة حروف المد ونطق مخارج الحروف الساكنة في نهاية الكلمات بوضوح." }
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
                appendLine("Return ONLY valid JSON matching:")
                appendLine("""{"titleEn":"...","titleAr":"...","storyEn":"2-paragraph story","storyAr":"Arabic translation","questions":[{"question":"...","options":["...","...","...","..."],"answerIndex":0,"explanationArabic":"..."}]}""")
                appendLine("Include exactly 5 MCQ exercises.")
            }
            val raw = callGeminiRest(prompt = prompt, expectJson = true)
            val json = JSONObject(cleanJsonFence(raw))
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
     * In-App AI Smart Studio & Action Engine (Direct Gemini 2.5 Flash REST API).
     * Runs independently of Firebase using user DataStore API key or BuildConfig.GEMINI_API_KEY.
     */
    suspend fun executeSmartRequest(
        requestText: String,
        currentLevel: CefrLevel,
        apiKeyOverride: String = ""
    ): Result<SmartAiResult> {
        val cleaned = requestText.trim()
        if (cleaned.isBlank()) return Result.failure(IllegalArgumentException("Empty request"))

        return try {
            val contentPrompt = """
                You are FluentPath's Interactive Smart Studio & App Action Engine for Arabic learners.
                Learner CEFR Level: ${currentLevel.code}.
                Analyze the user's request below and return ONLY valid JSON selecting ONE `actionType`:

                1) If the user asks to change an app setting (dark mode, light mode, font size, speech speed, silent mode, or shape theme):
                   `actionType`: "APP_ACTION"
                   `actionKey`: one of ["set_dark_mode", "set_light_mode", "set_font_size", "set_speech_speed", "toggle_silent_mode", "set_shape_theme"]
                   `actionValue`: e.g. "true", "false", "20", "0.75", "1.0", "1.25", "stone", "river", "crystal", "nature", "obsidian_gold", "classic"
                   `summaryAr`: clear Arabic confirmation of what setting was changed.

                2) Otherwise pick the best learning module:
                   - "CUSTOM_FLASHCARDS": populate `flashcards` (6-10 items with `word`, `phonetic`, `arabic`, `exampleEn`)
                   - "INTERACTIVE_QUIZ": populate `questions` (5 items with `question`, `options` [4 items], `answerIndex` [0..3], `explanationArabic`)
                   - "AUDIO_STORY": populate `level`, `storyEn` (2-4 rich English paragraphs), `storyAr` (Arabic translation)
                   - "STUDY_PLAN": populate `planSteps` (5-7 items with `dayLabel`, `taskEn`, `taskAr`)
                   - "ROLEPLAY_SCENARIO": populate `roleplayCategory`, `level`, `starterPrompt`

                Always include `actionType`, `titleEn`, and `titleAr`.
                User request: "$cleaned"
            """.trimIndent()

            val rawResponse = callGeminiRest(
                prompt = contentPrompt,
                expectJson = true,
                timeoutMs = TIMEOUT_MS,
                apiKeyOverride = apiKeyOverride
            )
            val raw = cleanJsonFence(rawResponse)
            if (raw.isBlank()) {
                return Result.failure(IllegalStateException("Empty Smart Studio response"))
            }

            val json = JSONObject(raw)
            val actionType = json.optString("actionType", "CUSTOM_FLASHCARDS").uppercase()
            val titleEn = json.optString("titleEn", "Custom AI Module").ifBlank { "Custom AI Module" }
            val titleAr = json.optString("titleAr", "محتوى ذكي مخصص").ifBlank { "محتوى ذكي مخصص" }

            val parsed: SmartAiResult = when (actionType) {
                "APP_ACTION" -> SmartAiResult.AppAction(
                    titleEn = titleEn.ifBlank { "App Control Executed" },
                    titleAr = titleAr.ifBlank { "تم تنفيذ أمر التطبيق" },
                    actionKey = json.optString("actionKey", ""),
                    actionValue = json.optString("actionValue", ""),
                    summaryAr = json.optString("summaryAr", "تم تعديل الإعداد المطلوب بنجاح.")
                )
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
                    starterPrompt = json.optString(
                        "starterPrompt",
                        "Hello! Let's practice together. How would you like to begin?"
                    ),
                    rawJson = raw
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
