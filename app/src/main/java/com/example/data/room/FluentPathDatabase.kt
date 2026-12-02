package com.example.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.CurriculumLocalDao
import com.example.data.local.GrammarLessonEntity
import com.example.data.local.IdiomEntity
import com.example.data.local.RoleplayScenarioEntity as LocalRoleplayScenarioEntity
import com.example.data.local.VocabularyEntity

@Database(
    entities = [
        CurriculumVocabEntity::class,
        CurriculumLessonEntity::class,
        RoleplayScenarioEntity::class,
        IdiomPhrasalEntity::class,
        SpacedRepetitionEntity::class,
        BookEntity::class,
        BookChapterEntity::class,
        BookBookmarkEntity::class,
        GeneratedMiniLessonEntity::class,
        SavedAiCreationEntity::class,
        StudyStatsEntity::class,
        VocabularyEntity::class,
        GrammarLessonEntity::class,
        LocalRoleplayScenarioEntity::class,
        IdiomEntity::class,
        CachedWordEntity::class,
        CachedWikiEntity::class,
        CachedGeoRockEntity::class,
        CachedGeoMineralEntity::class,
        CachedGeoImageEntity::class,
        CachedGlobalBookEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class FluentPathDatabase : RoomDatabase() {
    abstract fun curriculumDao(): CurriculumDao
    abstract fun localCurriculumDao(): CurriculumLocalDao
    abstract fun srsDao(): SrsDao
    abstract fun booksDao(): BooksDao
    abstract fun aiCreationsDao(): AiCreationsDao
    abstract fun globalCacheDao(): GlobalCacheDao

    companion object {
        @Volatile
        private var INSTANCE: FluentPathDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vocabulary` (
                        `id` TEXT NOT NULL,
                        `word` TEXT NOT NULL,
                        `phonetic` TEXT NOT NULL,
                        `arabicMeaning` TEXT NOT NULL,
                        `englishDefinition` TEXT NOT NULL,
                        `exampleSentence` TEXT NOT NULL,
                        `exampleTranslation` TEXT NOT NULL,
                        `cefrLevel` TEXT NOT NULL,
                        `domain` TEXT NOT NULL,
                        `register` TEXT NOT NULL,
                        `packId` TEXT NOT NULL,
                        `easeFactor` REAL NOT NULL,
                        `intervalDays` INTEGER NOT NULL,
                        `repetitions` INTEGER NOT NULL,
                        `nextReviewDate` INTEGER NOT NULL,
                        `isBookmarked` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocabulary_cefrLevel` ON `vocabulary` (`cefrLevel`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocabulary_domain` ON `vocabulary` (`domain`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocabulary_nextReviewDate` ON `vocabulary` (`nextReviewDate`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `grammar_lessons` (
                        `id` TEXT NOT NULL,
                        `titleAr` TEXT NOT NULL,
                        `titleEn` TEXT NOT NULL,
                        `cefrLevel` TEXT NOT NULL,
                        `explanationAr` TEXT NOT NULL,
                        `formula` TEXT NOT NULL,
                        `examplesJson` TEXT NOT NULL,
                        `quizQuestionsJson` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_grammar_lessons_cefrLevel` ON `grammar_lessons` (`cefrLevel`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `curriculum_roleplay_scenarios` (
                        `id` TEXT NOT NULL,
                        `titleAr` TEXT NOT NULL,
                        `titleEn` TEXT NOT NULL,
                        `domain` TEXT NOT NULL,
                        `cefrLevel` TEXT NOT NULL,
                        `aiSystemPrompt` TEXT NOT NULL,
                        `openingLine` TEXT NOT NULL,
                        `suggestedRepliesJson` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_curriculum_roleplay_scenarios_domain` ON `curriculum_roleplay_scenarios` (`domain`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_curriculum_roleplay_scenarios_cefrLevel` ON `curriculum_roleplay_scenarios` (`cefrLevel`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `idioms` (
                        `id` TEXT NOT NULL,
                        `phrase` TEXT NOT NULL,
                        `meaningAr` TEXT NOT NULL,
                        `literalTranslationAr` TEXT NOT NULL,
                        `exampleSentence` TEXT NOT NULL,
                        `exampleTranslation` TEXT NOT NULL,
                        `cefrLevel` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_idioms_cefrLevel` ON `idioms` (`cefrLevel`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_words` (
                        `word` TEXT NOT NULL,
                        `phonetic` TEXT NOT NULL,
                        `audioUrl` TEXT NOT NULL,
                        `definitionsJson` TEXT NOT NULL,
                        `synonyms` TEXT NOT NULL,
                        `cachedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`word`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_wiki` (
                        `title` TEXT NOT NULL,
                        `extract` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        `cachedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`title`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_geo_rocks` (
                        `name` TEXT NOT NULL,
                        `lithology` TEXT NOT NULL,
                        `age` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `cachedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`name`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_book_catalog` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `author` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `downloadUrl` TEXT NOT NULL,
                        `subjects` TEXT NOT NULL,
                        `queryTag` TEXT NOT NULL,
                        `isDownloaded` INTEGER NOT NULL,
                        `localBookId` TEXT NOT NULL,
                        `cachedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `cached_geo_rocks` ADD COLUMN `imageUrl` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_geo_minerals` (
                        `nameEn` TEXT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `formula` TEXT NOT NULL,
                        `crystalSystem` TEXT NOT NULL,
                        `mohsHardness` REAL NOT NULL,
                        `luster` TEXT NOT NULL,
                        `streak` TEXT NOT NULL,
                        `cleavage` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `descriptionEn` TEXT NOT NULL,
                        `descriptionAr` TEXT NOT NULL,
                        `imageUrl` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `cachedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`nameEn`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_geo_images` (
                        `title` TEXT NOT NULL,
                        `imageUrl` TEXT NOT NULL,
                        `cachedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`title`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): FluentPathDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FluentPathDatabase::class.java,
                    "fluentpath_room_v1.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
