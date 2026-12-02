package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppThemedCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pronunciation & Shadowing Coach card:
 * - Word-by-word accuracy comparison highlighting inaccurate/missed words
 * - Arabic pronunciation tip from Gemini
 * - Shadowing Mode: speaks sentence via TTS, runs a 2-second countdown, then auto-triggers microphone
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PronunciationCoachCard(
    targetSentence: String,
    spokenTranscript: String,
    isListening: Boolean,
    silentMode: Boolean,
    onSpeakSentence: (String, Float) -> Unit,
    onStartListening: () -> Unit,
    onRequestAiPronunciationTip: suspend (target: String, spoken: String, inaccurate: List<String>) -> String,
    onManualTypedAnswer: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var shadowingCountdown by remember { mutableIntStateOf(0) }
    var aiTip by remember(targetSentence) { mutableStateOf<String?>(null) }
    var loadingTip by remember { mutableStateOf(false) }
    var typedInput by remember { mutableStateOf("") }

    val targetWords = remember(targetSentence) {
        targetSentence.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    val spokenNormWords = remember(spokenTranscript) {
        spokenTranscript.lowercase()
            .replace(Regex("[^a-z\\s']"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .toSet()
    }

    val wordEval = remember(targetWords, spokenNormWords, spokenTranscript) {
        if (spokenTranscript.isBlank()) {
            targetWords.map { it to null as Boolean? }
        } else {
            targetWords.map { raw ->
                val clean = raw.lowercase().replace(Regex("[^a-z']"), "")
                raw to (clean.isEmpty() || clean in spokenNormWords)
            }
        }
    }
    val inaccurateWords = remember(wordEval) {
        wordEval.filter { it.second == false }.map { it.first }
    }
    val accuracyPct = remember(wordEval, spokenTranscript) {
        if (spokenTranscript.isBlank() || targetWords.isEmpty()) 0
        else ((wordEval.count { it.second == true } * 100f) / targetWords.size).toInt().coerceIn(0, 100)
    }

    AppThemedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("مدرب النطق وترديد الجمل (Shadowing)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }
                if (spokenTranscript.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (accuracyPct >= 75) SuccessGreenBg else DangerRedBg
                    ) {
                        Text(
                            "$accuracyPct%",
                            color = if (accuracyPct >= 75) SuccessGreen else DangerRed,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Highlighted target sentence word chips
            EnglishLtrBlock {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    wordEval.forEach { (word, hit) ->
                        val chipBg = when (hit) {
                            true -> SuccessGreenBg
                            false -> DangerRedBg
                            null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        }
                        val chipFg = when (hit) {
                            true -> SuccessGreen
                            false -> DangerRed
                            null -> MaterialTheme.colorScheme.onSurface
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = chipBg,
                            onClick = { onSpeakSentence(word, 0.85f) }
                        ) {
                            Text(
                                word,
                                color = chipFg,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (silentMode) {
                OutlinedTextField(
                    value = typedInput,
                    onValueChange = {
                        typedInput = it
                        onManualTypedAnswer(it)
                    },
                    label = { Text("الوضع الصامت مفعّل — اكتب الجملة بدلاً من الميكروفون") },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { onSpeakSentence(targetSentence, 0.95f) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("استماع", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onStartListening,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pronunciation_mic_btn")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isListening) "جاري الاستماع..." else "سجّل نطقك", style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (shadowingCountdown == 0) {
                            scope.launch {
                                onSpeakSentence(targetSentence, 0.90f)
                                val estMs = (targetWords.size * 380L).coerceIn(1600L, 4200L)
                                delay(estMs)
                                shadowingCountdown = 2
                                delay(1000L)
                                shadowingCountdown = 1
                                delay(1000L)
                                shadowingCountdown = 0
                                onStartListening()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("shadowing_mode_btn"),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (shadowingCountdown > 0) "ردّد الآن بعد $shadowingCountdown ثانية..."
                        else "وضع الترديد (Shadowing: استمع ثم انتظر ثانيتين)"
                    )
                }
            }

            if (spokenTranscript.isNotBlank()) {
                Text(
                    "نطقك الملتقط: \"$spokenTranscript\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = {
                        if (!loadingTip) {
                            loadingTip = true
                            scope.launch {
                                aiTip = onRequestAiPronunciationTip(targetSentence, spokenTranscript, inaccurateWords)
                                loadingTip = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("pronunciation_ai_tip_btn")
                ) {
                    if (loadingTip) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (inaccurateWords.isEmpty()) "اطلب تقييم Gemini التفصيلي"
                        else "نصيحة نطق للكلمات الصعبة (${inaccurateWords.size})"
                    )
                }
            }

            aiTip?.let { tip ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    ArabicTextBlock(
                        text = tip,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
