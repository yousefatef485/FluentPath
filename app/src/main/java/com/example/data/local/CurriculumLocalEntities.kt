package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Core local curriculum vocabulary table with embedded SM-2 spaced repetition state.
 * New curriculum updates use OnConflictStrategy.IGNORE so user SM-2 progress and bookmarks
 * are never overwritten.
 */
@Entity(
    tableName = "vocabulary",
    indices = [
        Index(value = ["cefrLevel"]),
        Index(value = ["domain"]),
        Index(value = ["nextReviewDate"])
    ]
)
data class VocabularyEntity(
    @PrimaryKey val id: String,
    val word: String,
    val phonetic: String,
    val arabicMeaning: String,
    val englishDefinition: String,
    val exampleSentence: String,
    val exampleTranslation: String,
    val cefrLevel: String, // A1..C2
    val domain: String,    // General, Business, Academic, Geophysics, Petroleum_Mining, GIS_RemoteSensing, IT, Medical
    val register: String = "Formal", // Formal / Casual
    val packId: String = "general_cefr_v1",
    // SuperMemo SM-2 spaced repetition fields
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 1,
    val repetitions: Int = 0,
    val nextReviewDate: Long = 0L,
    val isBookmarked: Boolean = false
)

@Entity(
    tableName = "grammar_lessons",
    indices = [Index(value = ["cefrLevel"])]
)
data class GrammarLessonEntity(
    @PrimaryKey val id: String,
    val titleAr: String,
    val titleEn: String,
    val cefrLevel: String,
    val explanationAr: String,
    val formula: String,
    val examplesJson: String,
    val quizQuestionsJson: String,
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "curriculum_roleplay_scenarios",
    indices = [Index(value = ["domain"]), Index(value = ["cefrLevel"])]
)
data class RoleplayScenarioEntity(
    @PrimaryKey val id: String,
    val titleAr: String,
    val titleEn: String,
    val domain: String,
    val cefrLevel: String,
    val aiSystemPrompt: String,
    val openingLine: String,
    val suggestedRepliesJson: String = "[]"
)

@Entity(
    tableName = "idioms",
    indices = [Index(value = ["cefrLevel"])]
)
data class IdiomEntity(
    @PrimaryKey val id: String,
    val phrase: String,
    val meaningAr: String,
    val literalTranslationAr: String,
    val exampleSentence: String,
    val exampleTranslation: String,
    val cefrLevel: String
)

object VocabularySm2Scheduler {
    private const val DAY_MS = 86_400_000L

    /**
     * Computes updated SM-2 schedule for a [VocabularyEntity].
     * quality: 0-2 = forgotten (reset repetitions & interval), 3 = hard, 4 = good, 5 = easy.
     */
    fun scheduleNext(
        item: VocabularyEntity,
        quality: Int,
        nowMs: Long = System.currentTimeMillis()
    ): VocabularyEntity {
        val q = quality.coerceIn(0, 5)
        var reps = item.repetitions
        var interval = item.intervalDays

        if (q < 3) {
            reps = 0
            interval = 1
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
            easeFactor = nextEf,
            intervalDays = interval,
            repetitions = reps,
            nextReviewDate = nextReview
        )
    }
}
