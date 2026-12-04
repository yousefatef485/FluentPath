package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit = {},
    onNavigateHome: () -> Unit = {},
    onSkip: () -> Unit = {}
) {
    LaunchedEffect(Unit) {
        onAuthSuccess()
        onNavigateHome()
        onSkip()
    }
}
