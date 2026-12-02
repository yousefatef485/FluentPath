package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SmartAiResult
import com.example.data.SmartFlashcard
import com.example.data.SmartPlanStep
import com.example.data.SmartQuizQuestion
import com.example.data.room.SavedAiCreationEntity
import com.example.ui.components.DynamicAiResultView
import com.example.ui.components.LiveIconKind
import com.example.ui.components.LiveThemeIcon
import com.example.ui.theme.AppThemedCard
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmartRequestScreen(
    savedCreations: List<SavedAiCreationEntity>,
    isListeningVoice: Boolean,
    silentMode: Boolean,
    voiceTranscriptHint: String,
    onStartVoiceDictation: () -> Unit,
    onExecutePrompt: suspend (String) -> Result<SmartAiResult>,
    onSpeak: (String) -> Unit,
    onSaveFlashcardsToSrs: (List<SmartFlashcard>) -> Unit,
    onOpenAudioStory: (title: String, titleAr: String, bodyEn: String, bodyAr: String) -> Unit,
    onStartRoleplay: (title: String, level: String, starterPrompt: String) -> Unit,
    onToggleSavedPlanStep: (creationId: String, nextChecklistJson: String) -> Unit,
    onDeleteCreation: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()

    var input by remember { mutableStateOf("") }
    if (voiceTranscriptHint.isNotBlank() && isListeningVoice) {
        input = voiceTranscriptHint
    }
    var isRunning by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var latestResult by remember { mutableStateOf<SmartAiResult?>(null) }

    val quickPrompts = listOf(
        "جهّز لي 8 بطاقات مفردات لاجتماع عمل مع النطق والأمثلة",
        "أنشئ لي اختبار تفاعلي من 5 أسئلة على الأزمنة الشرطية If",
        "اكتب قصة صوتية مشوّقة بمستوى B1 في مطعم في لندن",
        "اعمل خطة تعلم لمدة 5 أيام لتحسين التحدث والنطق",
        "أنشئ سيناريو محادثة في مقابلة عمل هندسية",
        "فعّل الوضع الداكن واجعل شكل التطبيق حجرياً"
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveThemeIcon(kind = LiveIconKind.AI_COMPASS_STAR, size = 24.dp, contentDescription = "Smart Studio")
                        Column {
                            Text("اطلب من التطبيق (Smart Studio)", fontWeight = FontWeight.Bold)
                            Text("Gemini Structured Builder & Action Engine", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("smart_request_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AppThemedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("اكتب أو أملِ أي طلب بالعربية أو الإنجليزية:", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = { Text("مثال: أنشئ لي بطاقات لمفردات السفر أو فعّل الوضع النهري...") },
                            minLines = 2,
                            maxLines = 4,
                            trailingIcon = {
                                if (!silentMode) {
                                    IconButton(onClick = onStartVoiceDictation) {
                                        Icon(
                                            Icons.Rounded.Mic,
                                            contentDescription = "Voice dictation",
                                            tint = if (isListeningVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("smart_request_input")
                        )

                        Button(
                            onClick = {
                                if (input.isNotBlank() && !isRunning) {
                                    isRunning = true
                                    errorMsg = null
                                    scope.launch {
                                        val res = onExecutePrompt(input)
                                        isRunning = false
                                        res.onSuccess { latestResult = it }
                                            .onFailure { errorMsg = it.localizedMessage ?: "تعذر تنفيذ الطلب" }
                                    }
                                }
                            },
                            enabled = !isRunning && input.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("smart_request_execute_btn")
                        ) {
                            if (isRunning) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (isRunning) "جاري البناء والتنفيذ عبر Gemini..." else "تنفيذ وبناء فوري")
                        }

                        errorMsg?.let { err ->
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
                                Text(err, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Text("اقتراحات جاهزة بنقرة واحدة:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            quickPrompts.forEach { suggestion ->
                                AssistChip(
                                    onClick = {
                                        input = suggestion
                                        if (!isRunning) {
                                            isRunning = true
                                            errorMsg = null
                                            scope.launch {
                                                val res = onExecutePrompt(suggestion)
                                                isRunning = false
                                                res.onSuccess { latestResult = it }
                                                    .onFailure { errorMsg = it.localizedMessage }
                                            }
                                        }
                                    },
                                    label = { Text(suggestion, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            }

            latestResult?.let { res ->
                item {
                    DynamicAiResultView(
                        result = res,
                        onSpeak = onSpeak,
                        onSaveFlashcardsToSrs = onSaveFlashcardsToSrs,
                        onOpenAudioStory = onOpenAudioStory,
                        onStartRoleplay = onStartRoleplay
                    )
                }
            }

            if (savedCreations.isNotEmpty()) {
                item {
                    Text(
                        "المكتبة الذكية المحفوظة (${savedCreations.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(savedCreations, key = { it.id }) { entity ->
                    val parsed = remember(entity.payloadJson, entity.actionType) {
                        decodeSavedCreation(entity)
                    }
                    val checklist = remember(entity.checklistProgressJson) {
                        runCatching {
                            val arr = JSONArray(entity.checklistProgressJson)
                            (0 until arr.length()).map { arr.optBoolean(it, false) }
                        }.getOrDefault(emptyList())
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "الطلب: ${entity.prompt}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            IconButton(onClick = { onDeleteCreation(entity.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete saved AI creation")
                            }
                        }
                        parsed?.let {
                            DynamicAiResultView(
                                result = it,
                                onSpeak = onSpeak,
                                onSaveFlashcardsToSrs = onSaveFlashcardsToSrs,
                                onOpenAudioStory = onOpenAudioStory,
                                onStartRoleplay = onStartRoleplay,
                                planCheckedStates = checklist,
                                onTogglePlanStep = { stepIdx, checked ->
                                    val stepsSize = (it as? SmartAiResult.StudyPlan)?.steps?.size ?: 7
                                    val next = MutableList(stepsSize) { idx ->
                                        if (idx == stepIdx) checked else checklist.getOrElse(idx) { false }
                                    }
                                    onToggleSavedPlanStep(entity.id, JSONArray(next).toString())
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun decodeSavedCreation(entity: SavedAiCreationEntity): SmartAiResult? {
    return runCatching {
        val json = JSONObject(entity.payloadJson)
        when (entity.actionType) {
            "INTERACTIVE_QUIZ" -> {
                val arr = json.optJSONArray("questions") ?: JSONArray()
                val qs = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val optArr = o.optJSONArray("options") ?: JSONArray()
                    SmartQuizQuestion(
                        question = o.optString("question"),
                        options = (0 until optArr.length()).map { optArr.optString(it) },
                        answerIndex = o.optInt("answerIndex", 0),
                        explanationArabic = o.optString("explanationArabic")
                    )
                }
                SmartAiResult.InteractiveQuiz(entity.titleEn, entity.titleAr, qs, entity.payloadJson)
            }
            "AUDIO_STORY" -> SmartAiResult.AudioStory(
                entity.titleEn,
                entity.titleAr,
                json.optString("level", "B1"),
                json.optString("storyEn"),
                json.optString("storyAr"),
                entity.payloadJson
            )
            "STUDY_PLAN" -> {
                val arr = json.optJSONArray("planSteps") ?: JSONArray()
                val steps = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    SmartPlanStep(o.optString("dayLabel"), o.optString("taskEn"), o.optString("taskAr"))
                }
                SmartAiResult.StudyPlan(entity.titleEn, entity.titleAr, steps, entity.payloadJson)
            }
            "ROLEPLAY_SCENARIO" -> SmartAiResult.RoleplayScenario(
                entity.titleEn,
                entity.titleAr,
                json.optString("roleplayCategory", "Custom"),
                json.optString("level", "B1"),
                json.optString("starterPrompt"),
                entity.payloadJson
            )
            else -> {
                val arr = json.optJSONArray("flashcards") ?: JSONArray()
                val cards = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    SmartFlashcard(o.optString("word"), o.optString("phonetic"), o.optString("arabic"), o.optString("exampleEn"))
                }
                SmartAiResult.CustomFlashcards(entity.titleEn, entity.titleAr, cards, entity.payloadJson)
            }
        }
    }.getOrNull()
}
