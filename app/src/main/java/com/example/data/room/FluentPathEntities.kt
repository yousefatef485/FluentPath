package com.example.data.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.math.max
import kotlin.math.roundToLong

@Entity(tableName = "curriculum_vocab")
data class CurriculumVocabEntity(
    @PrimaryKey val id: String,
    val word: String,
    val phonetic: String,
    val pos: String,
    val level: String,
    val domain: String,
    val arabic: String,
    val definitionEn: String,
    val exampleEn: String,
    val exampleAr: String,
    val source: String = "built_in"
)

@Entity(tableName = "curriculum_lessons")
data class CurriculumLessonEntity(
    @PrimaryKey val id: String,
    val level: String,
    val titleEn: String,
    val titleAr: String,
    val explanationAr: String,
    val examplesJson: String,
    val quizQuestion: String,
    val quizOptionsJson: String,
    val quizAnswerIndex: Int,
    val completed: Boolean = false
)

@Entity(tableName = "roleplay_scenarios")
data class RoleplayScenarioEntity(
    @PrimaryKey val id: String,
    val category: String,
    val level: String,
    val titleEn: String,
    val titleAr: String,
    val starterPrompt: String
)

@Entity(tableName = "idioms_phrasal")
data class IdiomPhrasalEntity(
    @PrimaryKey val id: String,
    val type: String,
    val phrase: String,
    val meaningEn: String,
    val meaningAr: String,
    val example: String
)

@Entity(tableName = "srs_reviews")
data class SpacedRepetitionEntity(
    @PrimaryKey val wordId: String,
    val word: String,
    val phonetic: String,
    val arabicMeaning: String,
    val exampleEn: String,
    val level: String = "B1",
    val domain: String = "General",
    val repetitions: Int = 0,
    val intervalDays: Int = 1,
    val easeFactor: Float = 2.5f,
    val nextReviewEpochMs: Long = System.currentTimeMillis(),
    val lastReviewedEpochMs: Long = 0L,
    val lapseCount: Int = 0
)

object Sm2Algorithm {
    private const val DAY_MS = 86_400_000L

    /**
     * SuperMemo SM-2 algorithm.
     * quality: 0-2 = forgotten (reset), 3 = hard, 4 = good, 5 = easy.
     */
    fun scheduleNext(
        item: SpacedRepetitionEntity,
        quality: Int,
        nowMs: Long = System.currentTimeMillis()
    ): SpacedRepetitionEntity {
        val q = quality.coerceIn(0, 5)
        var reps = item.repetitions
        var interval = item.intervalDays
        var lapses = item.lapseCount

        if (q < 3) {
            reps = 0
            interval = 1
            lapses += 1
        } else {
            interval = when (reps) {
                0 -> 1
                1 -> 6
                else -> (interval * item.easeFactor).roundToLong().toInt().coerceAtLeast(1)
            }
            reps += 1
        }

        val efDelta = 0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f)
        val nextEf = max(1.3f, item.easeFactor + efDelta)
        val nextReview = nowMs + interval * DAY_MS

        return item.copy(
            repetitions = reps,
            intervalDays = interval,
            easeFactor = nextEf,
            nextReviewEpochMs = nextReview,
            lastReviewedEpochMs = nowMs,
            lapseCount = lapses
        )
    }
}

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val arabicTitle: String,
    val description: String,
    val source: String = "built_in", // built_in, cloud, imported
    val totalChapters: Int = 1,
    val isBuiltIn: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "book_chapters")
data class BookChapterEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val chapterIndex: Int,
    val level: String = "B1",
    val title: String,
    val arabicTitle: String = "",
    val contentEn: String,
    val contentAr: String = "",
    val keyWordsJson: String = "[]"
)

@Entity(tableName = "book_bookmarks")
data class BookBookmarkEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val chapterIndex: Int,
    val pageIndex: Int,
    val snippet: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "generated_mini_lessons")
data class GeneratedMiniLessonEntity(
    @PrimaryKey val id: String,
    val mistakeTopic: String,
    val level: String,
    val titleEn: String,
    val titleAr: String,
    val storyEn: String,
    val storyAr: String,
    val questionsJson: String,
    val completedScore: Int = -1,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_ai_creations")
data class SavedAiCreationEntity(
    @PrimaryKey val id: String,
    val actionType: String, // CUSTOM_FLASHCARDS, INTERACTIVE_QUIZ, AUDIO_STORY, STUDY_PLAN, ROLEPLAY_SCENARIO
    val prompt: String,
    val titleAr: String,
    val titleEn: String,
    val payloadJson: String,
    val checklistProgressJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_stats")
data class StudyStatsEntity(
    @PrimaryKey val dateKey: String,
    val wordsMastered: Int = 0,
    val pagesRead: Int = 0,
    val listeningMinutes: Int = 0,
    val xpEarned: Int = 0
)
