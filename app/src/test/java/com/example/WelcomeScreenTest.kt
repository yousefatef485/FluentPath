package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppSettings
import com.example.firebase.resolveDefaultWebClientId
import com.example.firebase.safeFirebaseAuth
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.FluentPathTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class WelcomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `welcome screen renders CTAs and invokes guest continue and google sign-in callbacks`() {
        var guestClicked = false
        var googleClicked = false

        composeTestRule.setContent {
            FluentPathTheme(settings = AppSettings()) {
                WelcomeScreen(
                    onGuestContinue = { guestClicked = true },
                    onGoogleSignInClick = { googleClicked = true }
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("google_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertTrue("Expected Google sign-in callback to be invoked", googleClicked)

        composeTestRule.onNodeWithTag("continue_as_guest_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertTrue("Expected Guest continue callback to be invoked", guestClicked)
    }

    @Test
    fun `welcome screen displays auth error banner when errorMessage is present`() {
        val msg = "تسجيل الدخول عبر Google غير مفعّل بعد"
        composeTestRule.setContent {
            FluentPathTheme(settings = AppSettings()) {
                WelcomeScreen(
                    onGuestContinue = {},
                    onGoogleSignInClick = {},
                    errorMessage = msg
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("auth_error_banner")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `safeFirebaseAuth and resolveDefaultWebClientId never throw when unconfigured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        safeFirebaseAuth()
        val clientId = resolveDefaultWebClientId(context)
        assertTrue(clientId == null || clientId.isNotBlank())
    }
}
