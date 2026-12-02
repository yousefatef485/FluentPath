package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.credentials.CredentialManager
import com.example.data.AppSettings
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.theme.FluentPathTheme

/**
 * Compatibility wrapper delegating to [WelcomeScreen] with built-in CredentialManager handling.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onToggleLanguage: () -> Unit = {}
) {
    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context, isPreview) {
        if (isPreview) null else runCatching { CredentialManager.create(context) }.getOrNull()
    }

    var isLoading by remember { mutableStateOf(false) }
    var autoChecking by remember { mutableStateOf(!isPreview) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isPreview) {
        if (!isPreview && credentialManager != null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    autoChecking = false
                    onAuthSuccess()
                },
                onUnauthenticated = {
                    autoChecking = false
                },
                scope = scope
            )
        } else {
            autoChecking = false
        }
    }

    WelcomeScreen(
        onGuestContinue = onContinueAsGuest,
        onGoogleSignInClick = {
            errorMessage = null
            val cm = credentialManager
            if (cm == null) {
                errorMessage = "تعذّر تهيئة مدير بيانات الاعتماد. يرجى المتابعة كضيف حالياً."
                return@WelcomeScreen
            }
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = cm,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    errorMessage = msg
                },
                scope = scope
            )
        },
        onToggleLanguage = onToggleLanguage,
        isGoogleLoading = isLoading,
        isCheckingSession = autoChecking,
        errorMessage = errorMessage
    )
}

@Preview(showBackground = true, showSystemUi = true, name = "AuthScreen Wrapper")
@Composable
private fun AuthScreenPreview() {
    FluentPathTheme(settings = AppSettings()) {
        AuthScreen(
            onAuthSuccess = {},
            onContinueAsGuest = {}
        )
    }
}
