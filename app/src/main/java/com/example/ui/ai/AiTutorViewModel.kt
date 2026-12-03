package com.example.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiMessage
import com.example.ai.AiStreamEvent
import com.example.ai.AiTutorRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiTutorUiState(
    val messages: List<AiMessage> = emptyList(),
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val error: String? = null,
    val showTypingIndicator: Boolean = false
)

class AiTutorViewModel(
    private val repo: AiTutorRepository = AiTutorRepository()
) : ViewModel() {

    private val _state = MutableStateFlow(AiTutorUiState())
    val state: StateFlow<AiTutorUiState> = _state.asStateFlow()

    private var job: Job? = null

    fun send(userText: String) {
        if (userText.isBlank() || _state.value.isStreaming) return
        val history = _state.value.messages
        _state.update {
            it.copy(
                messages = it.messages + AiMessage(AiMessage.Role.USER, userText),
                isStreaming = true,
                streamingText = "",
                showTypingIndicator = true,
                error = null
            )
        }
        job = viewModelScope.launch {
            val buffer = StringBuilder()
            repo.chat(history, userText).collect { event ->
                when (event) {
                    AiStreamEvent.Started ->
                        _state.update { it.copy(showTypingIndicator = true) }

                    is AiStreamEvent.Chunk -> {
                        buffer.append(event.text)
                        _state.update {
                            it.copy(
                                streamingText = buffer.toString(),
                                showTypingIndicator = false
                            )
                        }
                    }

                    is AiStreamEvent.Error ->
                        _state.update {
                            it.copy(
                                error = event.message,
                                isStreaming = false,
                                showTypingIndicator = false
                            )
                        }

                    AiStreamEvent.Completed -> {
                        val finalText = buffer.toString().trim()
                        _state.update {
                            it.copy(
                                messages = if (finalText.isNotEmpty()) {
                                    it.messages + AiMessage(AiMessage.Role.MODEL, finalText)
                                } else {
                                    it.messages
                                },
                                isStreaming = false,
                                streamingText = "",
                                showTypingIndicator = false
                            )
                        }
                    }
                }
            }
        }
    }

    fun stop() {
        job?.cancel()
        _state.update { it.copy(isStreaming = false, showTypingIndicator = false) }
    }

    fun clearError() = _state.update { it.copy(error = null) }
}
