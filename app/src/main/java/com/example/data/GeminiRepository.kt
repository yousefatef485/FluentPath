package com.example.data

class GeminiRepository(private val apiKey: String = "") {
    suspend fun generateContent(prompt: String): Result<String> =
        Result.failure(Exception("Offline Mode: AI features are disabled."))
    suspend fun generateJson(prompt: String): Result<String> =
        Result.failure(Exception("Offline Mode: AI features are disabled."))
}
