package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.room.StudyStatsEntity
import com.example.ui.theme.AppThemedCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsDashboardCard(
    recentStats: List<StudyStatsEntity>,
    totalMasteredWords: Int,
    totalDueSrs: Int,
    streakDays: Long,
    xp: Long
) {
    val barColor = MaterialTheme.colorScheme.primary
    val secondBarColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val last7 = recentStats.take(7).reversed()
    val totalPagesRead = recentStats.sumOf { it.pagesRead }
    val totalListeningMins = recentStats.sumOf { it.listeningMinutes }

    val badges = buildList {
        if (streakDays >= 3) add("🔥 مثابر 3 أيام+")
        if (totalMasteredWords >= 20) add("🧠 حاصد 20+ كلمة")
        if (totalPagesRead >= 5) add("📖 قارئ شغوف")
        if (totalListeningMins >= 10) add("🎧 مستمع متقن")
        if (xp >= 500) add("⭐ نجم 500 XP")
        if (isEmpty()) add("🌱 بداية الانطلاق")
    }

    AppThemedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "لوحة التحليلات والتقدم (Analytics & Badges)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricMiniBox("كلمات متقنة", "$totalMasteredWords", Modifier.weight(1f))
                MetricMiniBox("صفحات مقروءة", "$totalPagesRead", Modifier.weight(1f))
                MetricMiniBox("دقائق استماع", "$totalListeningMins", Modifier.weight(1f))
                MetricMiniBox("كلمات في السياق", "$totalDueSrs", Modifier.weight(1f))
            }

            Text(
                "النشاط الأسبوعي (XP والكلمات والصفحات)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                val bars = if (last7.isEmpty()) listOf(10, 20, 15, 25, 18, 30, 22) else last7.map { (it.xpEarned + it.pagesRead * 10 + it.wordsMastered * 8).coerceAtLeast(6) }
                val maxVal = (bars.maxOrNull() ?: 30).coerceAtLeast(10).toFloat()
                val slotW = size.width / bars.size.coerceAtLeast(1)
                val barW = slotW * 0.45f

                bars.forEachIndexed { idx, v ->
                    val ratio = (v / maxVal).coerceIn(0.1f, 1f)
                    val h = size.height * ratio
                    val x = idx * slotW + (slotW - barW) / 2f

                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = if (idx == bars.lastIndex) barColor else secondBarColor.copy(alpha = 0.78f),
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("الشارات المكتسبة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                badges.forEach { badge ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
