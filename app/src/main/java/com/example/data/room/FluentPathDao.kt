package com.example.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CurriculumDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVocab(items: List<CurriculumVocabEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVocabIgnore(items: List<CurriculumVocabEntity>)

    @Query("SELECT * FROM curriculum_vocab WHERE (:level IS NULL OR level = :level) AND (:domain IS NULL OR domain = :domain) ORDER BY level, word")
    fun observeVocab(level: String? = null, domain: String? = null): Flow<List<CurriculumVocabEntity>>

    @Query("SELECT * FROM curriculum_vocab ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomVocab(limit: Int = 10): List<CurriculumVocabEntity>

    @Query("SELECT COUNT(*) FROM curriculum_vocab")
    suspend fun countVocab(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(items: List<CurriculumLessonEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLessonsIgnore(items: List<CurriculumLessonEntity>)

    @Query("SELECT * FROM curriculum_lessons ORDER BY level, id")
    fun observeLessons(): Flow<List<CurriculumLessonEntity>>

    @Query("UPDATE curriculum_lessons SET completed = 1 WHERE id = :id")
    suspend fun markLessonCompleted(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoleplayScenarios(items: List<RoleplayScenarioEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRoleplayScenariosIgnore(items: List<RoleplayScenarioEntity>)

    @Query("SELECT * FROM roleplay_scenarios ORDER BY level, category")
    fun observeRoleplayScenarios(): Flow<List<RoleplayScenarioEntity>>

    @Query("SELECT * FROM roleplay_scenarios")
    suspend fun getAllRoleplayScenarios(): List<RoleplayScenarioEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIdioms(items: List<IdiomPhrasalEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIdiomsIgnore(items: List<IdiomPhrasalEntity>)

    @Query("SELECT * FROM idioms_phrasal ORDER BY phrase")
    fun observeIdioms(): Flow<List<IdiomPhrasalEntity>>

    @Query("SELECT DISTINCT source FROM curriculum_vocab WHERE source LIKE 'pack_%'")
    fun observeInstalledPackSources(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM curriculum_vocab WHERE source = :source")
    suspend fun countBySource(source: String): Int

    @Query("DELETE FROM curriculum_vocab WHERE source = :source")
    suspend fun deleteVocabBySource(source: String)
}

@Dao
interface SrsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReview(item: SpacedRepetitionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SpacedRepetitionEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(items: List<SpacedRepetitionEntity>)

    @Query("SELECT * FROM srs_reviews WHERE nextReviewEpochMs <= :nowMs ORDER BY nextReviewEpochMs ASC LIMIT :limit")
    suspend fun getDueReviews(nowMs: Long = System.currentTimeMillis(), limit: Int = 25): List<SpacedRepetitionEntity>

    @Query("SELECT COUNT(*) FROM srs_reviews WHERE nextReviewEpochMs <= :nowMs")
    fun observeDueCount(nowMs: Long = System.currentTimeMillis()): Flow<Int>

    @Query("SELECT * FROM srs_reviews ORDER BY lastReviewedEpochMs DESC")
    fun observeAllReviews(): Flow<List<SpacedRepetitionEntity>>

    @Query("SELECT * FROM srs_reviews")
    suspend fun getAllReviewsOnce(): List<SpacedRepetitionEntity>

    @Query("DELETE FROM srs_reviews WHERE domain = :domain")
    suspend fun deleteByDomain(domain: String)

    @Query("SELECT * FROM srs_reviews WHERE wordId = :wordId LIMIT 1")
    suspend fun getByWordId(wordId: String): SpacedRepetitionEntity?
}

@Dao
interface BooksDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<BookChapterEntity>)

    @Query("SELECT * FROM books ORDER BY isBuiltIn DESC, createdAt DESC")
    fun observeBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    suspend fun getBook(bookId: String): BookEntity?

    @Query("SELECT * FROM book_chapters WHERE bookId = :bookId ORDER BY chapterIndex ASC")
    suspend fun getChaptersForBook(bookId: String): List<BookChapterEntity>

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBook(bookId: String)

    @Query("DELETE FROM book_chapters WHERE bookId = :bookId")
    suspend fun deleteChaptersForBook(bookId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookBookmarkEntity)

    @Query("SELECT * FROM book_bookmarks WHERE bookId = :bookId ORDER BY createdAt DESC")
    fun observeBookmarksForBook(bookId: String): Flow<List<BookBookmarkEntity>>

    @Query("DELETE FROM book_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)
}

@Dao
interface AiCreationsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMiniLesson(lesson: GeneratedMiniLessonEntity)

    @Query("SELECT * FROM generated_mini_lessons ORDER BY createdAt DESC")
    fun observeMiniLessons(): Flow<List<GeneratedMiniLessonEntity>>

    @Query("UPDATE generated_mini_lessons SET completedScore = :score WHERE id = :id")
    suspend fun updateMiniLessonScore(id: String, score: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiCreation(item: SavedAiCreationEntity)

    @Query("SELECT * FROM saved_ai_creations ORDER BY createdAt DESC")
    fun observeAiCreations(): Flow<List<SavedAiCreationEntity>>

    @Query("UPDATE saved_ai_creations SET checklistProgressJson = :progressJson WHERE id = :id")
    suspend fun updateChecklistProgress(id: String, progressJson: String)

    @Query("DELETE FROM saved_ai_creations WHERE id = :id")
    suspend fun deleteAiCreation(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyStats(stats: StudyStatsEntity)

    @Query("SELECT * FROM study_stats WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getStatsForDate(dateKey: String): StudyStatsEntity?

    @Query("SELECT * FROM study_stats ORDER BY dateKey DESC LIMIT 30")
    fun observeRecentStats(): Flow<List<StudyStatsEntity>>
}
