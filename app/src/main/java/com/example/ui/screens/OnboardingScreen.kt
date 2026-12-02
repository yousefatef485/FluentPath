package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CefrLevel

private data class PlacementQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int
)

private val placementQuestions = listOf(
    PlacementQuestion("1. She ____ to work by train every morning.", listOf("go", "goes", "going", "gone"), 1),
    PlacementQuestion("2. I have lived in this city ____ 2020.", listOf("since", "for", "during", "from"), 0),
    PlacementQuestion("3. If I ____ more time, I would learn Japanese too.", listOf("have", "had", "will have", "am having"), 1),
    PlacementQuestion("4. The report needs to be ____ before Friday afternoon.", listOf("submitting", "submit", "submitted", "submits"), 2),
    PlacementQuestion("5. Despite ____ exhausted, she finished the presentation.", listOf("being", "was", "to be", "been"), 0)
)

@Composable
fun OnboardingScreen(
    onFinishOnboarding: (goal: String, detectedLevel: CefrLevel, dailyMinutes: Int) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedGoal by remember { mutableStateOf("Work & Career Fluency") }
    val answers = remember { mutableStateListOf<Int?>().apply { repeat(placementQuestions.size) { add(null) } } }
    var dailyMinutes by remember { mutableIntStateOf(15) }

    val goals = listOf(
        "Work & Career Fluency" to "العمل والتواصل المهني والمقابلات",
        "Travel & Daily Conversation" to "السفر والمحادثات اليومية السريعة",
        "Academic / IELTS & TOEFL" to "الدراسة الأكاديمية واختبارات IELTS",
        "Reading Books & Comprehension" to "قراءة الكتب والقصص باللغة الإنجليزية"
    )

    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "إعداد مسارك الشخصي (${step + 1}/3)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { onFinishOnboarding(selectedGoal, CefrLevel.B1, dailyMinutes) }) {
                        Text("تخطي")
                    }
                }
                LinearProgressIndicator(
                    progress = { (step + 1) / 3f },
                    modifier = Modifier.fillMaxWidth()
                )

                when (step) {
                    0 -> {
                        Text(
                            "ما هو هدفك الأساسي من تعلم الإنجليزية؟",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "نخصص البطاقات والكتب والدروس اليومية لتناسب هدفك.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        goals.forEach { (en, ar) ->
                            val isSelected = selectedGoal == en
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedGoal = en }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ar, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                        Text(en, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (isSelected) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Text(
                            "اختبار تحديد المستوى السريع (5 أسئلة)",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        placementQuestions.forEachIndexed { idx, q ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(q.prompt, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        q.options.forEachIndexed { optIdx, opt ->
                                            val chosen = answers[idx] == optIdx
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { answers[idx] = optIdx }
                                            ) {
                                                Text(
                                                    opt,
                                                    color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Text(
                            "كم دقيقة تفضل للتعلم يومياً؟",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        listOf(
                            10 to "10 دقائق · مراجعة سريعة وحفظ كلمات",
                            15 to "15 دقيقة · المسار المتوازن الموصى به",
                            25 to "25 دقيقة · تقدم مكثف قراءة ومحادثة",
                            45 to "45 دقيقة · انغماس كامل للوصول للطلاقة"
                        ).forEach { (mins, desc) ->
                            val selected = dailyMinutes == mins
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { dailyMinutes = mins }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(desc, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("السابق")
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) {
                            step++
                        } else {
                            val score = placementQuestions.indices.count { answers[it] == placementQuestions[it].correctIndex }
                            val level = when {
                                score <= 1 -> CefrLevel.A1
                                score == 2 -> CefrLevel.A2
                                score == 3 -> CefrLevel.B1
                                score == 4 -> CefrLevel.B2
                                else -> CefrLevel.C1
                            }
                            onFinishOnboarding(selectedGoal, level, dailyMinutes)
                        }
                    },
                    modifier = Modifier.weight(1f).height(50.dp).testTag("onboarding_next_btn")
                ) {
                    Text(if (step < 2) "التالي" else "ابدأ رحلتك الآن")
                }
            }
        }
    }
}
