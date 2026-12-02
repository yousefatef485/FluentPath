package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CurriculumLocalDao {

    // ─── Non-Destructive Delta Inserts (IGNORE existing rows to protect SM-2 & progress) ───

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVocabularyIgnore(items: List<VocabularyEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGrammarLessonsIgnore(items: List<GrammarLessonEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRoleplayScenariosIgnore(items: List<RoleplayScenarioEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIdiomsIgnore(items: List<IdiomEntity>): List<Long>

    // ─── Vocabulary Queries & User Progress Mutations ────────────────────────────────────────

    @Query(
        """
        SELECT * FROM vocabulary
        WHERE (:domain IS NULL OR domain = :domain)
          AND (:cefrLevel IS NULL OR cefrLevel = :cefrLevel)
        ORDER BY cefrLevel, word
        """
    )
    fun observeVocabulary(domain: String? = null, cefrLevel: String? = null): Flow<List<VocabularyEntity>>

    @Query("SELECT * FROM vocabulary WHERE nextReviewDate <= :nowMs ORDER BY nextReviewDate ASC LIMIT :limit")
    fun observeDueVocabulary(nowMs: Long = System.currentTimeMillis(), limit: Int = 30): Flow<List<VocabularyEntity>>

    @Query("SELECT * FROM vocabulary WHERE isBookmarked = 1 ORDER BY word")
    fun observeBookmarkedVocabulary(): Flow<List<VocabularyEntity>>

    @Query("SELECT * FROM vocabulary WHERE id = :id LIMIT 1")
    suspend fun getVocabularyById(id: String): VocabularyEntity?

    @Query("SELECT * FROM vocabulary WHERE word LIKE '%' || :query || '%' OR arabicMeaning LIKE '%' || :query || '%' ORDER BY cefrLevel, word LIMIT :limit")
    suspend fun searchVocabulary(query: String, limit: Int = 50): List<VocabularyEntity>

    @Query(
        """
        UPDATE vocabulary
        SET easeFactor = :easeFactor,
            intervalDays = :intervalDays,
            repetitions = :repetitions,
            nextReviewDate = :nextReviewDate
        WHERE id = :id
        """
    )
    suspend fun updateVocabularySm2(
        id: String,
        easeFactor: Float,
        intervalDays: Int,
        repetitions: Int,
        nextReviewDate: Long
    )

    @Query("UPDATE vocabulary SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setVocabularyBookmarked(id: String, bookmarked: Boolean)

    @Query("SELECT COUNT(*) FROM vocabulary")
    suspend fun countVocabulary(): Int

    // ─── Grammar Lessons Queries & Completion ──────────────────────────────────────────────

    @Query("SELECT * FROM grammar_lessons WHERE (:cefrLevel IS NULL OR cefrLevel = :cefrLevel) ORDER BY cefrLevel, id")
    fun observeGrammarLessons(cefrLevel: String? = null): Flow<List<GrammarLessonEntity>>

    @Query("UPDATE grammar_lessons SET isCompleted = :completed WHERE id = :id")
    suspend fun setGrammarLessonCompleted(id: String, completed: Boolean)

    @Query("SELECT COUNT(*) FROM grammar_lessons")
    suspend fun countGrammarLessons(): Int

    // ─── Roleplay Scenarios & Idioms Queries ─────────────────────────────────────────────────

    @Query(
        """
        SELECT * FROM curriculum_roleplay_scenarios
        WHERE (:domain IS NULL OR domain = :domain)
          AND (:cefrLevel IS NULL OR cefrLevel = :cefrLevel)
        ORDER BY cefrLevel, domain
        """
    )
    fun observeRoleplayScenarios(domain: String? = null, cefrLevel: String? = null): Flow<List<RoleplayScenarioEntity>>

    @Query("SELECT COUNT(*) FROM curriculum_roleplay_scenarios")
    suspend fun countRoleplayScenarios(): Int

    @Query("SELECT * FROM idioms WHERE (:cefrLevel IS NULL OR cefrLevel = :cefrLevel) ORDER BY cefrLevel, phrase")
    fun observeIdioms(cefrLevel: String? = null): Flow<List<IdiomEntity>>

    @Query("SELECT COUNT(*) FROM idioms")
    suspend fun countIdioms(): Int
}
