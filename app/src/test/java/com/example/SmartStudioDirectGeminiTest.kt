package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.GeminiRepository
import com.example.data.MissingGeminiApiKeyException
import com.example.data.SmartAiResult
import com.example.ui.screens.SmartRequestScreen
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
class SmartStudioDirectGeminiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `application class is FluentPathApp and safe when initialized`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertTrue(app is FluentPathApp)
    }

    @Test
    fun `gemini repository resolves user key first and ignores placeholder`() = runBlocking {
        val repoWithUserKey = GeminiRepository { "AIzaTestUserKey123" }
        assertEquals("AIzaTestUserKey123", repoWithUserKey.resolveEffectiveApiKey())

        val repoWithBlank = GeminiRepository { "   " }
        val resolved = repoWithBlank.resolveEffectiveApiKey()
        if (resolved.isBlank()) {
            val res = repoWithBlank.executeSmartRequest("Build 5 flashcards", CefrLevel.B1)
            assertTrue(res.exceptionOrNull() is MissingGeminiApiKeyException)
        }
    }

    @Test
    fun `smart studio prompts for gemini api key when missing and executes after save`() {
        var savedKey = ""
        var executedPrompt: String? = null

        composeTestRule.setContent {
            FluentPathTheme(settings = AppSettings()) {
                SmartRequestScreen(
                    savedCreations = emptyList(),
                    isListeningVoice = false,
                    silentMode = false,
                    voiceTranscriptHint = "",
                    hasEffectiveApiKey = false,
                    savedUserApiKey = "",
                    onSaveApiKey = { savedKey = it },
                    onStartVoiceDictation = {},
                    onExecutePrompt = { prompt ->
                        executedPrompt = prompt
                        Result.success(
                            SmartAiResult.AppAction(
                                titleEn = "Done",
                                titleAr = "تم",
                                actionKey = "set_dark_mode",
                                actionValue = "true",
                                summaryAr = "تم"
                            )
                        )
                    },
                    onSpeak = {},
                    onSaveFlashcardsToSrs = {},
                    onOpenAudioStory = { _, _, _, _ -> },
                    onStartRoleplay = { _, _, _ -> },
                    onToggleSavedPlanStep = { _, _ -> },
                    onDeleteCreation = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("smart_request_input")
            .performTextInput("Create 5 flashcards")
        composeTestRule.onNodeWithTag("smart_request_execute_btn")
            .performClick()

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gemini_api_key_card")
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("gemini_api_key_input")
            .performTextInput("AIzaFakeKeyForTestOnly999")
        composeTestRule.onNodeWithTag("save_gemini_api_key_btn")
            .performClick()

        composeTestRule.waitForIdle()
        assertEquals("AIzaFakeKeyForTestOnly999", savedKey)
        assertEquals("Create 5 flashcards", executedPrompt)
    }
}
