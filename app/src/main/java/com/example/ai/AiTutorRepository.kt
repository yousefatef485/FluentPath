package com.example.ai

import kotlinx.coroutines.flow.Flow

class AiTutorRepository(
    private val client: GeminiStreamingClient = GeminiStreamingClient()
) {
    private val defaultSystemPrompt = """
        أنت "FluentPath Tutor" — مدرس إنجليزي محترف للناطقين بالعربية.
        1) اشرح بالعربية وأعط أمثلة بالإنجليزية.
        2) صحّح أخطاء المتعلم بلطف.
        3) للجيولوجيا استخدم مصطلحات دقيقة (عربي + إنجليزي).
        4) اقترح تمارين قصيرة بعد كل شرح.
        5) التزم بمستوى CEFR المطلوب (A1–C2).
        6) لا تخترع معلومات.
    """.trimIndent()

    fun chat(
        history: List<AiMessage>,
        userMessage: String,
        systemPromptOverride: String? = null
    ): Flow<AiStreamEvent> =
        client.stream(systemPromptOverride ?: defaultSystemPrompt, history, userMessage)

    fun explainWord(word: String, level: String): Flow<AiStreamEvent> =
        client.stream(
            systemPrompt = "أنت معجم إنجليزي-عربي. أجب بصيغة JSON فيها: arabic, phonetic, definition, example, synonyms, level.",
            history = emptyList(),
            newUserMessage = "اشرح كلمة \"$word\" لمستوى $level."
        )

    fun geologyTerm(term: String): Flow<AiStreamEvent> =
        client.stream(
            systemPrompt = "أنت جيولوجي خبير. أجب بالعربية مع المصطلح الإنجليزي بين قوسين.",
            history = emptyList(),
            newUserMessage = "اشرح المصطلح الجيولوجي: $term مع أمثلة واستخدامه."
        )
}
