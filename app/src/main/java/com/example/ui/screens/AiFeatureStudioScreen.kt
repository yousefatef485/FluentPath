package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
private fun OfflineNotice(title: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "التطبيق يعمل الآن في الوضع المحلي الكامل (Offline Mode) ويتم حفظ جميع أنشطتك وتقدمك على جهازك مباشرة.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onBack) { Text("رجوع") }
    }
}

@Composable
fun AiFeatureStudioScreen(
    onBack: () -> Unit = {},
    onNavigateBack: () -> Unit = {}
) {
    OfflineNotice(title = "الميزات المحلية", onBack = { onBack(); onNavigateBack() })
}
