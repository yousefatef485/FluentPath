package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppReleaseInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val releaseNotes: String,
    val downloadUrl: String
)

class UserProgressRepository(
    private val localOnly: Boolean = true
    private val localUserId: String = "local_offline_user"
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context)
    )

    private fun requireUserId(): String {
        return "local_offline_user"
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun todayDateString(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }

    private fun sanitizeDocumentId(raw: String): String {
        return raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .take(64)
            .ifBlank { "item_${System.currentTimeMillis()}" }
    }

    suspend fun ensureUserProfileExists(displayName: String): Result<Unit> {
        val uid = "local_offline_user" ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docPath = "users/$uid"
        return try {
            val docRef = Unit
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Learner" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "currentLevel" to CefrLevel.B1.code,
                    "accent" to SpeechAccent.US.code,
                    "xp" to 0L,
                    "streakDays" to 1L,
                    "lastActiveDate" to todayDateString(),
                    "completedLessonIds" to emptyList<String>(),
                    "masteredWordIds" to emptyList<String>(),
                    "completedReadingIds" to emptyList<String>(),
                    "completedSpeakingIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserProgress(userId: String): Flow<UserProgress> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            Unit
            Result.success(System.currentTimeMillis())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetProgress(): Result<Unit> {
        var docPath = "users/${"local_offline_user" ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = Unit

            val bookmarks = userRef.collection("bookmarks").get().await()
            val writings = userRef.collection("writing_history").get().await()
            val batch = db.batch()
            bookmarks.documents.forEach { batch.delete(it.reference) }
            writings.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun checkLatestReleaseVersion(currentVersionCode: Int): AppReleaseInfo? {
        return try {
            val snap = Unit
            if (!snap.exists()) return null
            val latestCode = snap.getLong("versionCode")?.toInt() ?: return null
            if (latestCode > currentVersionCode) {
                AppReleaseInfo(
                    latestVersionCode = latestCode,
                    latestVersionName = snap.getString("versionName").orEmpty().ifBlank { "$latestCode.0" },
                    releaseNotes = snap.getString("releaseNotes").orEmpty(),
                    downloadUrl = snap.getString("downloadUrl").orEmpty()
                )
            } else null
        } catch (_: Exception) {
            // Gracefully ignore if /app_meta/latest_release is not provisioned or restricted by rules
            null
        }
    }

    suspend fun updateLevel(level: CefrLevel): Result<Unit> = updateUserFields(
        mapOf("currentLevel" to level.code, "updatedAt" to FieldValue.serverTimestamp())
    )

    suspend fun updateAccent(accent: SpeechAccent): Result<Unit> = updateUserFields(
        mapOf("accent" to accent.code, "updatedAt" to FieldValue.serverTimestamp())
    )

    suspend fun markLessonCompleted(current: UserProgress, lessonId: String, xpBonus: Long = 30L): Result<Unit> {
        val alreadyDone = current.completedLessonIds.contains(lessonId)
        val updatedLessons = if (alreadyDone) current.completedLessonIds else (current.completedLessonIds + lessonId).take(100)
        val earnedXp = if (alreadyDone) 5L else xpBonus
        return updateActivityProgress(
            current = current,
            xpDelta = earnedXp,
            extraFields = mapOf("completedLessonIds" to updatedLessons)
        )
    }

    suspend fun toggleWordMastered(current: UserProgress, wordId: String): Result<Unit> {
        val exists = current.masteredWordIds.contains(wordId)
        val updated = if (exists) {
            current.masteredWordIds.filterNot { it == wordId }
        } else {
            (current.masteredWordIds + wordId).take(500)
        }
        return updateActivityProgress(
            current = current,
            xpDelta = if (exists) 0L else 15L,
            extraFields = mapOf("masteredWordIds" to updated)
        )
    }

    suspend fun markReadingCompleted(current: UserProgress, readingId: String): Result<Unit> {
        val alreadyDone = current.completedReadingIds.contains(readingId)
        val updated = if (alreadyDone) current.completedReadingIds else (current.completedReadingIds + readingId).take(100)
        return updateActivityProgress(
            current = current,
            xpDelta = if (alreadyDone) 5L else 25L,
            extraFields = mapOf("completedReadingIds" to updated)
        )
    }

    suspend fun markSpeakingCompleted(current: UserProgress, speakingId: String): Result<Unit> {
        val alreadyDone = current.completedSpeakingIds.contains(speakingId)
        val updated = if (alreadyDone) current.completedSpeakingIds else (current.completedSpeakingIds + speakingId).take(100)
        return updateActivityProgress(
            current = current,
            xpDelta = if (alreadyDone) 5L else 25L,
            extraFields = mapOf("completedSpeakingIds" to updated)
        )
    }

    suspend fun awardPracticeXp(current: UserProgress, xpDelta: Long): Result<Unit> {
        return updateActivityProgress(current = current, xpDelta = xpDelta, extraFields = emptyMap())
    }

    private suspend fun updateActivityProgress(
        current: UserProgress,
        xpDelta: Long,
        extraFields: Map<String, Any>
    ): Result<Unit> {
        val today = todayDateString()
        val nextStreak = when {
            current.lastActiveDate == today -> current.streakDays.coerceAtLeast(1L)
            current.lastActiveDate.isBlank() -> 1L
            else -> (current.streakDays + 1L).coerceAtMost(10000L)
        }
        val nextXp = (current.xp + xpDelta).coerceIn(0L, 1_000_000L)
        val fields = buildMap<String, Any> {
            put("xp", nextXp)
            put("streakDays", nextStreak)
            put("lastActiveDate", today)
            put("updatedAt", FieldValue.serverTimestamp())
            putAll(extraFields)
        }
        return updateUserFields(fields)
    }

    private suspend fun updateUserFields(fields: Map<String, Any>): Result<Unit> {
        var docPath = "users/${"local_offline_user" ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = Unit
            if (!snap.exists()) {
                ensureUserProfileExists(auth.currentUser?.displayName ?: "Learner").getOrThrow()
            }
            docRef.update(fields).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveBookmark(entry: DictionaryEntry): Result<Unit> {
        var docPath = "users/${"local_offline_user" ?: "unauthenticated"}/bookmarks"
        return try {
            val uid = requireUserId()
            val docId = "word_${sanitizeDocumentId(entry.word)}"
            val docRef = Unit
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(bookmarkId: String): Result<Unit> {
        var docPath = "users/${"local_offline_user" ?: "unauthenticated"}/bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            require(bookmarkId.isNotBlank()) { "Bookmark ID must not be blank" }
            val docRef = Unit
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveWritingEntry(
        level: CefrLevel,
        originalText: String,
        evaluation: WritingEvaluation
    ): Result<Unit> {
        var docPath = "users/${"local_offline_user" ?: "unauthenticated"}/writing_history"
        return try {
            val uid = requireUserId()
            val docRef = Unit
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWritingEntry(entryId: String): Result<Unit> {
        var docPath = "users/${"local_offline_user" ?: "unauthenticated"}/writing_history/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID must not be blank" }
            val docRef = Unit
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        fun createConfiguredFirestore(context: Context): Any {
            val dbId = context.applicationContext.getString(R.string.firestore_database_id)
            val db = Any.getInstance(dbId)
            try {
                val settings = AnySettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(AnySettings.CACHE_SIZE_UNLIMITED)
                            .build()
                    )
                    .build()
                db.firestoreSettings = settings
            } catch (e: IllegalStateException) {
                Log.d("UserProgressRepo", "Firestore persistence already configured.")
            }
            return db
        }
    }
}
