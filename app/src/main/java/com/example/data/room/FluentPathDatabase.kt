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
import com.example.data.local.dao.MineralDao
import com.example.data.local.dao.RockDao
import com.example.data.local.dao.SentenceDao
import com.example.data.local.dao.WordDao
import com.example.data.local.entity.CurriculumEntity
import com.example.data.local.entity.MineralEntity
import com.example.data.local.entity.RockEntity
import com.example.data.local.entity.SentenceEntity
import com.example.data.local.entity.WordEntity
import com.example.data.local.entity.WordFtsEntity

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
        CachedGlobalBookEntity::class,
        WordEntity::class,
        SentenceEntity::class,
        RockEntity::class,
        MineralEntity::class,
        CurriculumEntity::class,
        WordFtsEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class FluentPathDatabase : RoomDatabase() {
    abstract fun curriculumDao(): CurriculumDao
    abstract fun localCurriculumDao(): CurriculumLocalDao
    abstract fun srsDao(): SrsDao
    abstract fun booksDao(): BooksDao
    abstract fun aiCreationsDao(): AiCreationsDao
    abstract fun globalCacheDao(): GlobalCacheDao
    abstract fun wordDao(): WordDao
    abstract fun sentenceDao(): SentenceDao
    abstract fun rockDao(): RockDao
    abstract fun mineralDao(): MineralDao
    abstract fun seedCurriculumDao(): com.example.data.local.dao.CurriculumDao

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

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `words` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `english` TEXT NOT NULL,
                        `arabic` TEXT NOT NULL,
                        `phonetic` TEXT,
                        `partOfSpeech` TEXT,
                        `cefrLevel` TEXT NOT NULL,
                        `definitionEn` TEXT,
                        `definitionAr` TEXT,
                        `exampleEn` TEXT,
                        `exampleAr` TEXT,
                        `audioUrl` TEXT,
                        `category` TEXT,
                        `tags` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_words_english` ON `words` (`english`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_words_cefrLevel` ON `words` (`cefrLevel`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_words_category` ON `words` (`category`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sentences` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `english` TEXT NOT NULL,
                        `arabic` TEXT NOT NULL,
                        `cefrLevel` TEXT NOT NULL,
                        `category` TEXT,
                        `audioUrl` TEXT,
                        `notesAr` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sentences_cefrLevel` ON `sentences` (`cefrLevel`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sentences_category` ON `sentences` (`category`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `rocks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `descriptionEn` TEXT,
                        `descriptionAr` TEXT,
                        `formationProcess` TEXT,
                        `mineralComposition` TEXT,
                        `commonUses` TEXT,
                        `hardness` TEXT,
                        `imageUrl` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_rocks_type` ON `rocks` (`type`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_rocks_nameEn` ON `rocks` (`nameEn`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `minerals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `chemicalFormula` TEXT,
                        `hardnessMohs` REAL,
                        `color` TEXT,
                        `luster` TEXT,
                        `cleavage` TEXT,
                        `descriptionEn` TEXT,
                        `descriptionAr` TEXT,
                        `commonUses` TEXT,
                        `imageUrl` TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_minerals_nameEn` ON `minerals` (`nameEn`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_minerals_hardnessMohs` ON `minerals` (`hardnessMohs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `curriculum` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `level` TEXT NOT NULL,
                        `topic` TEXT NOT NULL,
                        `titleEn` TEXT NOT NULL,
                        `titleAr` TEXT NOT NULL,
                        `contentEn` TEXT,
                        `contentAr` TEXT,
                        `orderIndex` INTEGER NOT NULL,
                        `isGeoscience` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_curriculum_level` ON `curriculum` (`level`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_curriculum_topic` ON `curriculum` (`topic`)")

                db.execSQL(
                    """
                    CREATE VIRTUAL TABLE IF NOT EXISTS `words_fts` USING FTS4(
                        `english` TEXT NOT NULL,
                        `arabic` TEXT NOT NULL,
                        `definitionEn` TEXT,
                        `definitionAr` TEXT,
                        content=`words`
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `words_fts_ai` AFTER INSERT ON `words` BEGIN
                        INSERT INTO `words_fts`(`rowid`, `english`, `arabic`, `definitionEn`, `definitionAr`)
                        VALUES (new.`id`, new.`english`, new.`arabic`, new.`definitionEn`, new.`definitionAr`);
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `words_fts_ad` AFTER DELETE ON `words` BEGIN
                        INSERT INTO `words_fts`(`words_fts`, `rowid`, `english`, `arabic`, `definitionEn`, `definitionAr`)
                        VALUES ('delete', old.`id`, old.`english`, old.`arabic`, old.`definitionEn`, old.`definitionAr`);
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `words_fts_au` AFTER UPDATE ON `words` BEGIN
                        INSERT INTO `words_fts`(`words_fts`, `rowid`, `english`, `arabic`, `definitionEn`, `definitionAr`)
                        VALUES ('delete', old.`id`, old.`english`, old.`arabic`, old.`definitionEn`, old.`definitionAr`);
                        INSERT INTO `words_fts`(`rowid`, `english`, `arabic`, `definitionEn`, `definitionAr`)
                        VALUES (new.`id`, new.`english`, new.`arabic`, new.`definitionEn`, new.`definitionAr`);
                    END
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
