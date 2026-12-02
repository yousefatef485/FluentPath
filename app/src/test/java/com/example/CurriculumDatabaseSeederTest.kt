package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppSettingsStore
import com.example.data.local.CurriculumDatabaseSeeder
import com.example.data.local.VocabularySm2Scheduler
import com.example.data.room.FluentPathDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CurriculumDatabaseSeederTest {

    private lateinit var context: Context
    private lateinit var db: FluentPathDatabase
    private lateinit var settingsStore: AppSettingsStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, FluentPathDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsStore = AppSettingsStore(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `seedIfNeeded imports bundled packs and preserves SM-2 user progress on re-seed`() = runBlocking {
        settingsStore.setLocalCurriculumVersion(0)

        val initialReport = CurriculumDatabaseSeeder.seedIfNeeded(context, db, settingsStore)
        assertTrue("Expected bundled vocab to be seeded", initialReport.insertedVocabulary >= 40)
        assertTrue("Expected bundled lessons to be seeded", initialReport.insertedLessons >= 10)
        assertTrue("Expected bundled roleplays to be seeded", initialReport.insertedRoleplays >= 6)
        assertTrue("Expected bundled idioms to be seeded", initialReport.insertedIdioms >= 10)
        assertEquals(
            CurriculumDatabaseSeeder.CURRENT_LOCAL_CURRICULUM_VERSION,
            settingsStore.getLocalCurriculumVersion()
        )

        val dao = db.localCurriculumDao()
        val geoWord = dao.getVocabularyById("geo_001")!!
        assertEquals("Seismic Reflection", geoWord.word)
        assertEquals("Geophysics", geoWord.domain)

        // Simulate learner reviewing & bookmarking geo_001 with SM-2
        val updatedSm2 = VocabularySm2Scheduler.scheduleNext(geoWord, quality = 5)
        dao.updateVocabularySm2(
            id = updatedSm2.id,
            easeFactor = updatedSm2.easeFactor,
            intervalDays = updatedSm2.intervalDays,
            repetitions = updatedSm2.repetitions,
            nextReviewDate = updatedSm2.nextReviewDate
        )
        dao.setVocabularyBookmarked("geo_001", true)
        dao.setGrammarLessonCompleted("gr_geo_b2_01", true)

        // Simulate app upgrade bumping LOCAL_CURRICULUM_VERSION back down so delta seeder runs again
        settingsStore.setLocalCurriculumVersion(0)
        val deltaReport = CurriculumDatabaseSeeder.seedIfNeeded(context, db, settingsStore)
        assertEquals(0, deltaReport.insertedVocabulary)

        // Verify user SM-2 schedule, bookmark, and lesson completion are untouched
        val afterWord = dao.getVocabularyById("geo_001")!!
        assertTrue(afterWord.isBookmarked)
        assertEquals(1, afterWord.repetitions)
        assertEquals(updatedSm2.nextReviewDate, afterWord.nextReviewDate)

        val lessons = dao.observeGrammarLessons().first()
        assertTrue(lessons.first { it.id == "gr_geo_b2_01" }.isCompleted)
    }
}
