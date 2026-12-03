package com.example.ai

import com.example.BuildConfig
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.util.concurrent.TimeUnit

class GeminiStreamingClient(
    private val apiKey: String = BuildConfig.GEMINI_API_KEY,
    private val model: String = "gemini-2.5-flash"
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun stream(
        systemPrompt: String,
        history: List<AiMessage>,
        newUserMessage: String
    ): Flow<AiStreamEvent> = callbackFlow {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model" +
            ":streamGenerateContent?alt=sse&key=$apiKey"

        val contents = buildJsonArray {
            history.forEach { message ->
                add(buildJsonObject {
                    put("role", if (message.role == AiMessage.Role.USER) "user" else "model")
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", message.text) })
                    })
                })
            }
            add(buildJsonObject {
                put("role", "user")
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", newUserMessage) })
                })
            })
        }

        val bodyJson = buildJsonObject {
            put("contents", contents)
            put("systemInstruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", systemPrompt) })
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", 0.7)
                put("topP", 0.95)
                put("maxOutputTokens", 2048)
            })
        }

        val request = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        trySend(AiStreamEvent.Started)

        val listener = object : EventSourceListener() {
            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String
            ) {
                if (data.isBlank() || data == "[DONE]") return
                runCatching {
                    val root = json.parseToJsonElement(data).jsonObject
                    val candidates = root["candidates"]?.jsonArray ?: return@runCatching
                    if (candidates.isEmpty()) return@runCatching
                    val parts = candidates[0].jsonObject["content"]?.jsonObject
                        ?.get("parts")?.jsonArray ?: return@runCatching
                    parts.forEach { part ->
                        val text = part.jsonObject["text"]?.jsonPrimitive?.content
                        if (!text.isNullOrEmpty()) trySend(AiStreamEvent.Chunk(text))
                    }
                }
            }

            override fun onFailure(
                eventSource: EventSource,
                t: Throwable?,
                response: Response?
            ) {
                val message = t?.message
                    ?: "فشل الاتصال بالذكاء الاصطناعي (${response?.code})"
                trySend(AiStreamEvent.Error(message))
                close()
            }

            override fun onClosed(eventSource: EventSource) {
                trySend(AiStreamEvent.Completed)
                close()
            }
        }

        val source = EventSources.createFactory(client).newEventSource(request, listener)
        awaitClose { source.cancel() }
    }
}
