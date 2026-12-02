package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SmartAiResult
import com.example.data.SmartFlashcard
import com.example.data.SmartPlanStep
import com.example.ui.theme.AppThemedCard
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg

@Composable
fun DynamicAiResultView(
    result: SmartAiResult,
    onSpeak: (String) -> Unit,
    onSaveFlashcardsToSrs: (List<SmartFlashcard>) -> Unit,
    onOpenAudioStory: (title: String, titleAr: String, bodyEn: String, bodyAr: String) -> Unit,
    onStartRoleplay: (title: String, level: String, starterPrompt: String) -> Unit,
    onTogglePlanStep: (stepIndex: Int, checked: Boolean) -> Unit = { _, _ -> },
    planCheckedStates: List<Boolean> = emptyList()
) {
    AppThemedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(result.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(result.titleEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)

            when (result) {
                is SmartAiResult.CustomFlashcards -> {
                    Button(
                        onClick = { onSaveFlashcardsToSrs(result.cards) },
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ البطاقات (${result.cards.size}) في المراجعة المتباعدة SM-2")
                    }
                    result.cards.forEach { card ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        EnglishText(card.word, fontWeight = FontWeight.Bold)
                                        if (card.phonetic.isNotBlank()) {
                                            Text(card.phonetic, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    IconButton(onClick = { onSpeak(card.word) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak word")
                                    }
                                }
                                ArabicTextBlock(card.arabic, isTitle = true)
                                if (card.exampleEn.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        EnglishText(card.exampleEn, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                        IconButton(onClick = { onSpeak(card.exampleEn) }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak sentence", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is SmartAiResult.InteractiveQuiz -> {
                    val selected = remember(result) {
                        mutableStateListOf<Int?>().apply { repeat(result.questions.size) { add(null) } }
                    }
                    result.questions.forEachIndexed { qIdx, q ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                EnglishText("${qIdx + 1}. ${q.question}", fontWeight = FontWeight.Bold)
                                q.options.forEachIndexed { oIdx, opt ->
                                    val picked = selected[qIdx]
                                    val prefix = when {
                                        picked == null -> ""
                                        oIdx == q.answerIndex -> "✅ "
                                        picked == oIdx -> "❌ "
                                        else -> ""
                                    }
                                    OutlinedButton(
                                        onClick = { if (selected[qIdx] == null) selected[qIdx] = oIdx },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("$prefix$opt")
                                    }
                                }
                                if (selected[qIdx] != null && q.explanationArabic.isNotBlank()) {
                                    ArabicTextBlock("💡 ${q.explanationArabic}", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    val correct = result.questions.indices.count { i -> selected[i] == result.questions[i].answerIndex }
                    if (result.questions.isNotEmpty() && selected.all { it != null }) {
                        Text(
                            "النتيجة النهائية: $correct / ${result.questions.size}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                is SmartAiResult.AudioStory -> {
                    EnglishText(result.contentEn, isReaderText = true)
                    if (result.contentAr.isNotBlank()) {
                        ArabicTextBlock(result.contentAr, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { onSpeak(result.contentEn) },
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("استماع فوري")
                        }
                        Button(
                            onClick = {
                                onOpenAudioStory(result.titleEn, result.titleAr, result.contentEn, result.contentAr)
                            },
                            modifier = Modifier.weight(1f).height(46.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("فتح في القارئ الصوتي")
                        }
                    }
                }

                is SmartAiResult.StudyPlan -> {
                    result.steps.forEachIndexed { idx, step ->
                        val checked = planCheckedStates.getOrElse(idx) { step.completed }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (checked) SuccessGreenBg.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onTogglePlanStep(idx, it) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(step.dayLabel, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                    EnglishText(step.taskEn, fontWeight = FontWeight.SemiBold)
                                    if (step.taskAr.isNotBlank()) {
                                        ArabicTextBlock(step.taskAr, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                is SmartAiResult.RoleplayScenario -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${result.category} · Level ${result.level}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            EnglishText("\"${result.starterPrompt}\"")
                        }
                    }
                    Button(
                        onClick = { onStartRoleplay(result.titleEn, result.level, result.starterPrompt) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ابدأ جلسة المحادثة الصوتية فوراً")
                    }
                }

                is SmartAiResult.AppAction -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = SuccessGreenBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen)
                            ArabicTextBlock(result.summaryAr, isTitle = true, color = SuccessGreen)
                        }
                    }
                }
            }
        }
    }
}
