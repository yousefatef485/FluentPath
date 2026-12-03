package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MutedGray

private data class HomeFeature(
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val onOpen: () -> Unit
)

@Composable
fun HomeScreen(
    onOpenAiTutor: () -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenGeology: () -> Unit,
    onOpenTranslator: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("fluentpath_home", Context.MODE_PRIVATE)
    }
    var showInstructions by remember {
        mutableStateOf(!prefs.getBoolean("instructions_seen", false))
    }
    val dismissInstructions = {
        prefs.edit().putBoolean("instructions_seen", true).apply()
        showInstructions = false
    }

    if (showInstructions) {
        AlertDialog(
            onDismissRequest = { dismissInstructions() },
            title = { Text("مرحباً بك في FluentPath") },
            text = {
                Text(
                    "تطبيقك الشامل لتعلم الإنجليزية والجيولوجيا.\n\n" +
                        "• تحدث مع المدرب الذكي.\n" +
                        "• تصفح القاموس بدون إنترنت.\n" +
                        "• استكشف المعادن بالصور."
                )
            },
            confirmButton = {
                TextButton(onClick = { dismissInstructions() }) { Text("ابدأ الآن") }
            }
        )
    }

    val features = listOf(
        HomeFeature("المدرب الذكي", "تحدث مع مساعدك اللغوي", Icons.Outlined.Forum, onOpenAiTutor),
        HomeFeature("القاموس", "كلمات وجمل بدون إنترنت", Icons.Outlined.Book, onOpenDictionary),
        HomeFeature("الجيولوجيا", "صخور ومعادن مصورة", Icons.Outlined.Landscape, onOpenGeology),
        HomeFeature("المترجم", "ترجمة فورية بالكاميرا", Icons.Outlined.CameraAlt, onOpenTranslator)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "FluentPath",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "رفيقك في التعلم",
            style = MaterialTheme.typography.bodyLarge,
            color = MutedGray,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(features) { feature ->
                ListItem(
                    headlineContent = { Text(feature.title, fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text(feature.desc) },
                    leadingContent = {
                        Icon(
                            feature.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier.clickable { feature.onOpen() },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}
