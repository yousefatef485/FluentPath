package com.example.data.local

import android.content.Context
import com.example.data.AppSettingsStore
import com.example.data.UserProgressRepository
import com.example.data.room.FluentPathDatabase
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Clean Repository layer abstracting local Room curriculum storage, SM-2 scheduling,
 * bundled delta seeding, and Firestore `curriculum_updates` synchronization.
 */
class CurriculumLocalRepository(
    private val context: Context,
    private val db: FluentPathDatabase = FluentPathDatabase.getInstance(context),
    private val settingsStore: AppSettingsStore = AppSettingsStore(context)
) {
    private val dao: CurriculumLocalDao = db.localCurriculumDao()

    private val firestore: FirebaseFirestore by lazy {
        UserProgressRepository.createConfiguredFirestore(context)
    }

    fun observeVocabulary(domain: String? = null, cefrLevel: String? = null): Flow<List<VocabularyEntity>> =
        dao.observeVocabulary(domain = domain, cefrLevel = cefrLevel)

    fun observeDueVocabulary(limit: Int = 30): Flow<List<VocabularyEntity>> =
        dao.observeDueVocabulary(nowMs = System.currentTimeMillis(), limit = limit)

    fun observeBookmarkedVocabulary(): Flow<List<VocabularyEntity>> =
        dao.observeBookmarkedVocabulary()

    fun observeGrammarLessons(cefrLevel: String? = null): Flow<List<GrammarLessonEntity>> =
        dao.observeGrammarLessons(cefrLevel)

    fun observeRoleplayScenarios(domain: String? = null, cefrLevel: String? = null): Flow<List<RoleplayScenarioEntity>> =
        dao.observeRoleplayScenarios(domain = domain, cefrLevel = cefrLevel)

    fun observeIdioms(cefrLevel: String? = null): Flow<List<IdiomEntity>> =
        dao.observeIdioms(cefrLevel)

    suspend fun ensureBundledSeeded(): DeltaSeedReport =
        CurriculumDatabaseSeeder.seedIfNeeded(context, db, settingsStore)

    suspend fun syncDeltaFromFirestore(): Result<DeltaSeedReport> =
        CurriculumDatabaseSeeder.syncCurriculumUpdatesFromFirestore(firestore, db, settingsStore)

    suspend fun recordSm2Review(vocabId: String, quality: Int): VocabularyEntity? = withContext(Dispatchers.IO) {
        val current = dao.getVocabularyById(vocabId) ?: return@withContext null
        val updated = VocabularySm2Scheduler.scheduleNext(current, quality)
        dao.updateVocabularySm2(
            id = updated.id,
            easeFactor = updated.easeFactor,
            intervalDays = updated.intervalDays,
            repetitions = updated.repetitions,
            nextReviewDate = updated.nextReviewDate
        )
        updated
    }

    suspend fun toggleBookmark(vocabId: String, bookmarked: Boolean) = withContext(Dispatchers.IO) {
        dao.setVocabularyBookmarked(vocabId, bookmarked)
    }

    suspend fun setLessonCompleted(lessonId: String, completed: Boolean = true) = withContext(Dispatchers.IO) {
        dao.setGrammarLessonCompleted(lessonId, completed)
    }
}
