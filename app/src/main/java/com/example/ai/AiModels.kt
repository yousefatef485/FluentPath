package com.example.ai

data class AiMessage(val role: Role, val text: String) {
    enum class Role { USER, MODEL }
}

sealed interface AiStreamEvent {
    data object Started : AiStreamEvent
    data class Chunk(val text: String) : AiStreamEvent
    data class Error(val message: String) : AiStreamEvent
    data object Completed : AiStreamEvent
}
