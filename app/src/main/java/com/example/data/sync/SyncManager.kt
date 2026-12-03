package com.example.data.sync

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.ai.AiStreamEvent
import com.example.ai.GeminiStreamingClient
import com.example.data.AppSettingsStore
import com.example.data.room.FluentPathDatabase
import com.example.data.room.entity.WordEntity
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.concurrent.TimeUnit

/**
 * Pulls a small batch of new English/Arabic words from Gemini on a connected network
 * and stores them in the local Room word table. Existing words are skipped by name.
 */
class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val savedKey = runCatching {
            AppSettingsStore(applicationContext).settingsFlow.first().geminiApiKey
        }.getOrNull().orEmpty()
        val apiKey = savedKey.ifBlank { BuildConfig.GEMINI_API_KEY }

        if (apiKey.isBlank()) {
            Log.i(TAG, "GEMINI_API_KEY is not configured; skipping word sync.")
            return Result.success()
        }

        val db = FluentPathDatabase.getInstance(applicationContext)
        val client = GeminiStreamingClient(apiKey = apiKey)

        return try {
            val buffer = StringBuilder()
            client.stream(SYSTEM_PROMPT, emptyList(), WORD_PROMPT).collect { event ->
                if (event is AiStreamEvent.Chunk) {
                    buffer.append(event.text)
                }
            }

            val responseText = buffer.toString()
            val start = responseText.indexOf('[')
            val end = responseText.lastIndexOf(']')
            if (start < 0 || end <= start) {
                Log.w(TAG, "Gemini response did not contain a JSON array.")
                return Result.success()
            }

            val jsonText = responseText.substring(start, end + 1)
            val elements = SYNC_JSON.parseToJsonElement(jsonText).jsonArray
            val candidates = elements.mapNotNull { element ->
                val obj = element.jsonObject
                val english = obj.string("english") ?: return@mapNotNull null
                val arabic = obj.string("arabic") ?: return@mapNotNull null
                WordEntity(
                    english = english,
                    arabic = arabic,
                    cefrLevel = obj.string("cefrLevel") ?: "A1"
                )
            }

            val freshWords = candidates.filter {
                db.wordDao().countByEnglish(it.english) == 0
            }
            if (freshWords.isNotEmpty()) {
                db.wordDao().insertAll(freshWords)
                Log.i(TAG, "Added ${freshWords.size} new words from Gemini.")
            }
            Result.success()
        } catch (e: Exception) {
            Log.w(TAG, "Gemini word sync failed: ${e.message}")
            Result.success()
        }
    }

    companion object {
        private const val TAG = "SyncWorker"
        private const val WORK_NAME = "fluentpath_gemini_word_sync"

        private const val SYSTEM_PROMPT =
            "أنت معجم إنجليزي-عربي موثوق. أعد فقط مصفوفة JSON صالحة دون أي شرح إضافي."

        private const val WORD_PROMPT =
            "أعطني 5 كلمات إنجليزية جديدة مع الترجمة العربية ومستوى CEFR بصيغة JSON مصفوفة: " +
                "[{\"english\":\"...\",\"arabic\":\"...\",\"cefrLevel\":\"A1\"}]"

        private val SYNC_JSON = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<SyncWorker>(1, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

private fun JsonObject.string(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
