package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit = {},
    onNavigateHome: () -> Unit = {},
    onSkip: () -> Unit = {}
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "الوضع المحلي مفعل تلقائياً",
            style = MaterialTheme.typography.titleMedium
        )
    }
}
