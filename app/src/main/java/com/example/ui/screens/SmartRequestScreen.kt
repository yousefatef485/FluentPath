package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.MissingGeminiApiKeyException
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
    hasEffectiveApiKey: Boolean = false,
    savedUserApiKey: String = "",
    onSaveApiKey: suspend (String) -> Unit = {},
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
    val clipboardManager = LocalClipboardManager.current

    var input by remember { mutableStateOf("") }
    if (voiceTranscriptHint.isNotBlank() && isListeningVoice) {
        input = voiceTranscriptHint
    }
    var isRunning by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var latestResult by remember { mutableStateOf<SmartAiResult?>(null) }

    var showApiKeyCard by remember { mutableStateOf(false) }
    var apiKeyDraft by remember(savedUserApiKey) { mutableStateOf(savedUserApiKey) }
    var revealKey by remember { mutableStateOf(false) }
    var pendingPromptAfterKeySave by remember { mutableStateOf<String?>(null) }

    fun triggerPromptExecution(promptText: String) {
        val cleaned = promptText.trim()
        if (cleaned.isBlank() || isRunning) return
        if (!hasEffectiveApiKey) {
            pendingPromptAfterKeySave = cleaned
            showApiKeyCard = true
            errorMsg = null
            return
        }
        isRunning = true
        errorMsg = null
        scope.launch {
            val res = onExecutePrompt(cleaned)
            isRunning = false
            res.onSuccess { latestResult = it }
                .onFailure { err ->
                    if (err is MissingGeminiApiKeyException) {
                        pendingPromptAfterKeySave = cleaned
                        showApiKeyCard = true
                        errorMsg = null
                    } else {
                        errorMsg = err.localizedMessage ?: "تعذر تنفيذ الطلب"
                    }
                }
        }
    }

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
                            Text("Direct Gemini REST Engine · Guest Ready", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("smart_request_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showApiKeyCard = !showApiKeyCard },
                        modifier = Modifier.testTag("smart_studio_key_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (hasEffectiveApiKey) Icons.Rounded.Verified else Icons.Rounded.Key,
                            contentDescription = "Gemini API Key settings",
                            tint = if (hasEffectiveApiKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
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
                AnimatedVisibility(visible = showApiKeyCard) {
                    AppThemedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("gemini_api_key_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "إعداد مفتاح Gemini API المباشر",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "يعمل مباشرة في وضع الضيف بدون Firebase. ألصق مفتاحك (AIza...) ليتم حفظه محلياً وتشغيل الطلب فوراً.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = apiKeyDraft,
                                onValueChange = { apiKeyDraft = it },
                                label = { Text("Gemini API Key (AIza...)") },
                                placeholder = { Text("AIzaSy...") },
                                singleLine = true,
                                visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    TextButton(onClick = { revealKey = !revealKey }) {
                                        Text(if (revealKey) "إخفاء" else "إظهار")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gemini_api_key_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        val candidate = apiKeyDraft.trim().ifBlank {
                                            clipboardManager.getText()?.text?.trim().orEmpty()
                                        }
                                        if (candidate.isBlank()) {
                                            errorMsg = "الحافظة فارغة — يرجى لصق مفتاح Gemini API (AIza...) في الحقل أعلاه."
                                            return@Button
                                        }
                                        apiKeyDraft = candidate
                                        errorMsg = null
                                        scope.launch {
                                            onSaveApiKey(candidate)
                                            showApiKeyCard = false
                                            val queued = pendingPromptAfterKeySave ?: input.trim()
                                            pendingPromptAfterKeySave = null
                                            if (queued.isNotBlank()) {
                                                isRunning = true
                                                val res = onExecutePrompt(queued)
                                                isRunning = false
                                                res.onSuccess { latestResult = it }
                                                    .onFailure { errorMsg = it.localizedMessage ?: "تعذر تنفيذ الطلب" }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("save_gemini_api_key_btn")
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("لصق وحفظ مفتاح Gemini API")
                                }

                                if (savedUserApiKey.isNotBlank()) {
                                    FilledTonalButton(
                                        onClick = {
                                            apiKeyDraft = ""
                                            scope.launch { onSaveApiKey("") }
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("مسح")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                AppThemedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("اكتب أو أملِ أي طلب بالعربية أو الإنجليزية:", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Surface(
                                onClick = { showApiKeyCard = !showApiKeyCard },
                                shape = RoundedCornerShape(99.dp),
                                color = if (hasEffectiveApiKey) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (hasEffectiveApiKey) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                    else MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.testTag("smart_studio_api_status_chip")
                            ) {
                                Text(
                                    text = if (hasEffectiveApiKey) "Gemini Key جاهز" else "أضف مفتاح API",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasEffectiveApiKey) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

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
                            onClick = { triggerPromptExecution(input) },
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
                                        triggerPromptExecution(suggestion)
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
