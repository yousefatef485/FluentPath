package com.example.data

import android.util.Log
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TRANS_TAG = "TranslationEngine"

/**
 * Dual-engine translator combining fast on-device Google ML Kit (EN <-> AR)
 * with contextual Gemini AI translation + offline SQLite dictionary lookup.
 */
class TranslationEngineManager(
    private val geminiRepo: GeminiRepository,
    private val offlineDb: OfflineDictionaryHelper
) {

    private val enToArTranslator: Translator by lazy {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.ARABIC)
            .build()
        Translation.getClient(options)
    }

    private val arToEnTranslator: Translator by lazy {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ARABIC)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
        Translation.getClient(options)
    }

    suspend fun ensureOfflineModelsReady(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val modelManager = RemoteModelManager.getInstance()
            val arModel = TranslateRemoteModel.Builder(TranslateLanguage.ARABIC).build()
            val isDownloaded = modelManager.isModelDownloaded(arModel).await()
            if (!isDownloaded) {
                val conditions = DownloadConditions.Builder().build()
                enToArTranslator.downloadModelIfNeeded(conditions).await()
            }
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TRANS_TAG, "ML Kit model download skipped/failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun translateEnToAr(
        text: String,
        preferContextualAi: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val cleaned = text.trim()
        if (cleaned.isBlank()) return@withContext ""

        // 1. Instant exact offline dictionary hit for single word
        if (!cleaned.contains(' ')) {
            val hit = offlineDb.lookupWord(cleaned)
            if (hit != null && hit.arabicMeaning.isNotBlank()) {
                return@withContext hit.arabicMeaning
            }
        }

        // 2. Gemini contextual translation if requested and available
        if (preferContextualAi) {
            val aiRes = geminiRepo.translateContextual(cleaned).getOrNull()
            if (!aiRes.isNullOrBlank()) return@withContext aiRes
        }

        // 3. On-device ML Kit instant offline translation
        val mlKitOut = runCatching {
            enToArTranslator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            enToArTranslator.translate(cleaned).await()
        }.getOrNull()
        if (!mlKitOut.isNullOrBlank()) return@withContext mlKitOut

        // 4. Gemini fallback if ML Kit offline model isn't downloaded yet
        geminiRepo.translateContextual(cleaned).getOrNull()
            ?: offlineDb.lookupWord(cleaned)?.arabicMeaning
            ?: cleaned
    }

    suspend fun translateBatchEnToAr(
        lines: List<String>,
        preferAi: Boolean = false
    ): List<String> = withContext(Dispatchers.IO) {
        lines.map { line -> translateEnToAr(line, preferAi) }
    }

    suspend fun translateArToEn(text: String): String = withContext(Dispatchers.IO) {
        val cleaned = text.trim()
        if (cleaned.isBlank()) return@withContext ""
        runCatching {
            arToEnTranslator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            arToEnTranslator.translate(cleaned).await()
        }.getOrElse { cleaned }
    }

    fun close() {
        runCatching { enToArTranslator.close() }
        runCatching { arToEnTranslator.close() }
    }
}
