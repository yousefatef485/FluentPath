package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.audio.SoundHapticsManager
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.DictionaryEntry
import com.example.data.GeminiRepository
import com.example.data.ImmersionMood
import com.example.data.ImmersionSessionGenerator
import com.example.data.MicroChatMessage
import com.example.data.UserProgress
import com.example.ui.screens.DailyImmersionScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.theme.FluentPathTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class DailyImmersionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `offline immersion generator builds all moods and weaves invisible context words`() {
        ImmersionMood.entries.forEach { mood ->
            val session = ImmersionSessionGenerator.buildOfflineSession(
                mood = mood,
                level = CefrLevel.B1,
                reviewTerms = listOf("resilient", "outcrop"),
                sessionSeed = 0
            )
            assertTrue(session.sentences.size >= 4)
            assertTrue(session.dialogueChallenge.options.contains(session.dialogueChallenge.missingPhrase))
            assertTrue(session.targetWords.any { it.equals("resilient", ignoreCase = true) })
        }
    }

    @Test
    fun `offline micro chat handles 3-turn progression smoothly`() = runBlocking {
        val session = ImmersionSessionGenerator.buildOfflineSession(
            mood = ImmersionMood.DAILY_DIALOGUE,
            level = CefrLevel.B1,
            reviewTerms = emptyList(),
            sessionSeed = 0
        )
        val repo = GeminiRepository { "" }
        val r1 = ImmersionSessionGenerator.generateMicroChatReply(session, emptyList(), "I enjoy morning coffee.", 1, repo)
        val r2 = ImmersionSessionGenerator.generateMicroChatReply(session, listOf(MicroChatMessage(true, "I confirm my order.")), "Let me confirm my schedule.", 2, repo)
        val r3 = ImmersionSessionGenerator.generateMicroChatReply(session, emptyList(), "Polite phrasing helps every day.", 3, repo)
        assertTrue(r1.textEn.isNotBlank())
        assertTrue(r2.textEn.isNotBlank())
        assertTrue(r3.textEn.contains("conversation", ignoreCase = true))
    }

    @Test
    fun `daily immersion screen progresses through all 3 stages without flip cards`() {
        val session = ImmersionSessionGenerator.buildOfflineSession(
            mood = ImmersionMood.STORIES_ARTICLES,
            level = CefrLevel.B1,
            reviewTerms = emptyList(),
            sessionSeed = 0
        )
        val repo = GeminiRepository { "" }
        var trackedWord: String? = null
        var completedMood: ImmersionMood? = null

        composeTestRule.setContent {
            FluentPathTheme(settings = AppSettings()) {
                DailyImmersionScreen(
                    initialMood = ImmersionMood.STORIES_ARTICLES,
                    settings = AppSettings(silentMode = true, autoPlayAudio = false),
                    onLoadSession = { _, _ -> session },
                    onSendChatTurn = { s, h, input, turn ->
                        ImmersionSessionGenerator.generateMicroChatReply(s, h, input, turn, repo)
                    },
                    onLookupWordOffline = { w ->
                        DictionaryEntry(
                            word = w,
                            phonetic = "/ˈlærntən/",
                            arabicMeaning = "مصباح",
                            example = "A warm lantern.",
                            category = "Stories"
                        )
                    },
                    onRecordContextWordSilently = { w, _ -> trackedWord = w },
                    onSpeak = { _, _, _ -> },
                    onStopSpeech = {},
                    onCompleteSession = { mood, _, _ -> completedMood = mood },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Stage 1: tap word inside sentence -> floating bubble + silent tracking
        composeTestRule.onNodeWithText("lantern").performClick()
        composeTestRule.waitForIdle()
        assertEquals("lantern", trackedWord)
        composeTestRule.onNodeWithTag("immersion_word_bubble").assertIsDisplayed()

        composeTestRule.onNodeWithTag("immersion_to_stage2_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Stage 2: complete dialogue by picking option
        composeTestRule.onNodeWithTag("dialogue_option_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("immersion_to_stage3_btn").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        // Stage 3: 3-turn micro chat
        repeat(3) { turnIdx ->
            composeTestRule.onNodeWithTag("immersion_chat_input").performTextInput("Turn ${turnIdx + 1} response in context")
            composeTestRule.onNodeWithTag("immersion_chat_send_btn").performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("immersion_finish_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ImmersionMood.STORIES_ARTICLES, completedMood)
    }

    @Test
    fun `home learn screen and practice screen contain no flashcards or sm2 grading`() {
        var launchedMood: ImmersionMood? = null

        composeTestRule.setContent {
            FluentPathTheme(settings = AppSettings(completedDialoguesCount = 3)) {
                LearnScreen(
                    progress = UserProgress(currentLevel = "B1", xp = 120, streakDays = 4),
                    settings = AppSettings(completedDialoguesCount = 3),
                    pinnedFeatures = emptyList(),
                    todayListeningMinutes = 8,
                    soundHaptics = SoundHapticsManager(),
                    onSelectLevel = {},
                    onToggleAccent = {},
                    onToggleLanguage = {},
                    onOpenSettings = {},
                    onStartDailyImmersion = { launchedMood = it },
                    onOpenAudioLibrary = {},
                    onOpenTranslator = {},
                    onOpenGeoPath = {},
                    onOpenFeatureStudio = {},
                    onRunFeature = {},
                    onSpeak = {},
                    onCompleteLesson = { _, _ -> },
                    onAwardDailyChallengeXp = {},
                    onLogMistake = {},
                    onSaveStudyNote = { _, _ -> },
                    onOpenFahhemni = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_daily_immersion_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_daily_progress_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_quick_audio_library_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_quick_translator_btn").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("SM-2", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("استوديو الأشكال", substring = true).fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("mood_chip_geology_exploration").performClick()
        composeTestRule.onNodeWithTag("start_daily_immersion_btn").performClick()
        assertEquals(ImmersionMood.GEOLOGY_EXPLORATION, launchedMood)
    }

    @Test
    fun `practice screen replaces swipe flashcards with context immersion`() {
        composeTestRule.setContent {
            FluentPathTheme(settings = AppSettings()) {
                PracticeScreen(
                    progress = UserProgress(currentLevel = "B1"),
                    settings = AppSettings(),
                    bookmarks = emptyList(),
                    onSpeak = {},
                    onCompleteReading = {},
                    onCompleteSpeaking = {},
                    onToggleBookmark = {},
                    onLookupWordOffline = { null },
                    onSelectVoicePersona = {},
                    onOpenFahhemni = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("practice_tab_immersion").assertIsDisplayed()
        composeTestRule.onNodeWithTag("practice_start_immersion_btn").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Easy / Master", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("Again", substring = false).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("أعدها", substring = true).fetchSemanticsNodes().isEmpty())
    }
}
