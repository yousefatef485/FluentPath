package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.VoiceRecognizerController
import com.example.data.AppSettings
import com.example.data.DictionaryEntry
import com.example.data.GlobalKnowledgeRepository
import com.example.data.ImmersionMood
import com.example.data.ImmersionSessionContent
import com.example.data.MicroChatMessage
import com.example.data.room.CachedWikiEntity
import com.example.data.room.CachedWordEntity
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.AudioSpeakButton
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.theme.PhoneticTextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun DailyImmersionScreen(
    initialMood: ImmersionMood,
    settings: AppSettings,
    onLoadSession: suspend (ImmersionMood, Int) -> ImmersionSessionContent,
    onSendChatTurn: suspend (ImmersionSessionContent, List<MicroChatMessage>, String, Int) -> MicroChatMessage,
    onLookupWordOffline: suspend (String) -> DictionaryEntry?,
    onRecordContextWordSilently: (String, DictionaryEntry?) -> Unit,
    onSpeak: (text: String, rate: Float, onDone: (() -> Unit)?) -> Unit,
    onStopSpeech: () -> Unit,
    onCompleteSession: (ImmersionMood, List<String>, Int) -> Unit,
    onBack: () -> Unit,
    onLookupGlobalWord: (suspend (String) -> Result<CachedWordEntity>)? = null,
    onLookupWikipedia: (suspend (String) -> Result<CachedWikiEntity>)? = null,
    onTranslateSentence: (suspend (String) -> String)? = null,
    onTranslateWordToArabic: (suspend (String) -> String)? = onTranslateSentence
) {
    BackHandler {
        onStopSpeech()
        onBack()
    }

    val scope = rememberCoroutineScope()
    var selectedMood by remember(initialMood) { mutableStateOf(initialMood) }
    var refreshSeed by remember { mutableIntStateOf(0) }
    var session by remember { mutableStateOf<ImmersionSessionContent?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var stage by remember { mutableIntStateOf(0) } // 0 = Context Listen+Read, 1 = Dialogue Blank, 2 = 3-Turn MicroChat

    DisposableEffect(Unit) {
        onDispose { onStopSpeech() }
    }

    LaunchedEffect(selectedMood, refreshSeed) {
        isLoading = true
        onStopSpeech()
        stage = 0
        session = onLoadSession(selectedMood, refreshSeed)
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Calm Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    onStopSpeech()
                    onBack()
                },
                modifier = Modifier.testTag("immersion_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "جلسة اليوم • 4 دقائق",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${selectedMood.emoji} ${selectedMood.labelAr}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = { refreshSeed += 1 },
                modifier = Modifier.testTag("immersion_refresh_btn")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "تجديد الجلسة")
            }
        }

        // 3-Stage Stepper Indicator
        ImmersionStageIndicator(currentStage = stage)

        if (isLoading || session == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "نُعدّ لك جلسة استماع وسياق هادئة...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val activeSession = session!!
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (stage) {
                    0 -> StageOneContextListenRead(
                        session = activeSession,
                        settings = settings,
                        onLookupWordOffline = onLookupWordOffline,
                        onLookupGlobalWord = onLookupGlobalWord,
                        onLookupWikipedia = onLookupWikipedia,
                        onTranslateSentence = onTranslateSentence,
                        onTranslateWordToArabic = onTranslateWordToArabic,
                        onRecordContextWordSilently = onRecordContextWordSilently,
                        onSpeak = onSpeak,
                        onStopSpeech = onStopSpeech,
                        onNextStage = {
                            onStopSpeech()
                            stage = 1
                        }
                    )
                    1 -> StageTwoDialogueCompletion(
                        session = activeSession,
                        speechSpeed = settings.speechSpeed,
                        onSpeak = onSpeak,
                        onStopSpeech = onStopSpeech,
                        onNextStage = {
                            onStopSpeech()
                            stage = 2
                        }
                    )
                    else -> StageThreeMicroChat(
                        session = activeSession,
                        settings = settings,
                        onSendChatTurn = onSendChatTurn,
                        onSpeak = onSpeak,
                        onStopSpeech = onStopSpeech,
                        onComplete = {
                            onStopSpeech()
                            onCompleteSession(activeSession.mood, activeSession.targetWords, 4)
                            onBack()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ImmersionStageIndicator(currentStage: Int) {
    val stages = listOf(
        "1. استمع واقرأ",
        "2. أكمل الحوار",
        "3. محادثة سريعة"
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LinearProgressIndicator(
            progress = { (currentStage + 1f) / 3f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            stages.forEachIndexed { idx, label ->
                val active = idx == currentStage
                val done = idx < currentStage
                Text(
                    text = if (done) "✓ $label" else label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        active -> MaterialTheme.colorScheme.primary
                        done -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageOneContextListenRead(
    session: ImmersionSessionContent,
    settings: AppSettings,
    onLookupWordOffline: suspend (String) -> DictionaryEntry?,
    onLookupGlobalWord: (suspend (String) -> Result<CachedWordEntity>)? = null,
    onLookupWikipedia: (suspend (String) -> Result<CachedWikiEntity>)? = null,
    onTranslateSentence: (suspend (String) -> String)? = null,
    onTranslateWordToArabic: (suspend (String) -> String)? = null,
    onRecordContextWordSilently: (String, DictionaryEntry?) -> Unit,
    onSpeak: (text: String, rate: Float, onDone: (() -> Unit)?) -> Unit,
    onStopSpeech: () -> Unit,
    onNextStage: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var activeSentenceIdx by remember(session) { mutableIntStateOf(0) }
    var isAutoPlaying by remember(session) { mutableStateOf(false) }
    var playbackRate by remember(settings.speechSpeed) { mutableFloatStateOf(settings.speechSpeed) }
    var showArabicTranslations by remember(session) { mutableStateOf(true) }
    val sentenceTranslations = remember(session) {
        mutableStateMapOf<Int, String>().apply {
            session.sentenceTranslationsAr.forEachIndexed { idx, ar ->
                if (ar.isNotBlank()) put(idx, ar)
            }
        }
    }
    var bubbleWord by remember(session) { mutableStateOf<DictionaryEntry?>(null) }
    var bubbleGlobalWord by remember(session) { mutableStateOf<CachedWordEntity?>(null) }
    var bubbleWiki by remember(session) { mutableStateOf<CachedWikiEntity?>(null) }
    var bubbleWikiLoading by remember(session) { mutableStateOf(false) }
    var bubbleWikiError by remember(session) { mutableStateOf<String?>(null) }

    fun playSentenceAt(index: Int, continuous: Boolean) {
        if (index !in session.sentences.indices) {
            isAutoPlaying = false
            return
        }
        activeSentenceIdx = index
        onSpeak(session.sentences[index], playbackRate) {
            scope.launch(Dispatchers.Main) {
                if (continuous && isAutoPlaying) {
                    val next = index + 1
                    if (next < session.sentences.size) {
                        playSentenceAt(next, true)
                    } else {
                        isAutoPlaying = false
                    }
                }
            }
        }
    }

    // Gentle auto-play on stage entry if autoPlayAudio is enabled
    LaunchedEffect(session) {
        if (settings.autoPlayAudio && !settings.silentNoMicMode && session.sentences.isNotEmpty()) {
            isAutoPlaying = true
            playSentenceAt(0, true)
        }
    }

    // Populate any missing per-sentence Arabic translations on demand
    LaunchedEffect(session, showArabicTranslations, onTranslateSentence) {
        if (showArabicTranslations && onTranslateSentence != null) {
            session.sentences.forEachIndexed { idx, sentence ->
                if (sentenceTranslations[idx].isNullOrBlank()) {
                    val translated = runCatching { onTranslateSentence(sentence) }.getOrNull().orEmpty().trim()
                    if (translated.isNotBlank() && !translated.equals(sentence, ignoreCase = true)) {
                        sentenceTranslations[idx] = translated
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Playback Controls
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المرحلة 1 • استمع واقرأ في السياق (60 ثانية)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (session.generatedByAi) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "مخصص لك",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                EnglishText(
                    text = session.titleEn,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                ArabicTextBlock(
                    text = session.titleAr,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Primary Listen button on its own full-width row to avoid cramped wrapping
                Button(
                    onClick = {
                        if (isAutoPlaying) {
                            isAutoPlaying = false
                            onStopSpeech()
                        } else {
                            isAutoPlaying = true
                            playSentenceAt(activeSentenceIdx, true)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("immersion_play_toggle_btn")
                ) {
                    Icon(
                        if (isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isAutoPlaying) "إيقاف الاستماع" else "استمع للفقرة",
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Speed & Translation Toggle on a dedicated equal-width horizontal row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            playbackRate = if (playbackRate < 0.95f) 1.0f else 0.85f
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("immersion_speed_btn")
                    ) {
                        Text(
                            text = if (playbackRate < 0.95f) "0.85x هادئ" else "1.0x طبيعي",
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    FilledTonalButton(
                        onClick = { showArabicTranslations = !showArabicTranslations },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("immersion_toggle_translation_btn")
                    ) {
                        Text(
                            text = if (showArabicTranslations) "إخفاء الترجمة" else "إظهار الترجمة",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // In-place Floating Word Translation & Pronunciation Bubble (Bold Arabic Meaning First)
        AnimatedVisibility(
            visible = bubbleWord != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            bubbleWord?.let { entry ->
                val effectivePhonetic = entry.phonetic.ifBlank { bubbleGlobalWord?.phonetic.orEmpty() }
                val globalDefs = remember(bubbleGlobalWord) {
                    bubbleGlobalWord?.let { GlobalKnowledgeRepository.parseDefinitions(it.definitionsJson) }.orEmpty()
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("immersion_word_bubble")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EnglishText(
                                    text = entry.word,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (effectivePhonetic.isNotBlank()) {
                                    Text(
                                        text = effectivePhonetic,
                                        style = PhoneticTextStyle,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AudioSpeakButton(
                                    speaking = false,
                                    onClick = { onSpeak(entry.word, playbackRate, null) }
                                )
                                IconButton(onClick = {
                                    bubbleWord = null
                                    bubbleGlobalWord = null
                                    bubbleWiki = null
                                    bubbleWikiError = null
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = entry.arabicMeaning,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("immersion_word_arabic_meaning")
                            )
                        }
                        if (globalDefs.isNotEmpty()) {
                            EnglishLtrBlock(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    globalDefs.take(2).forEach { def ->
                                        EnglishText(
                                            text = "• [${def.partOfSpeech}] ${def.definition}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    val syn = bubbleGlobalWord?.synonyms.orEmpty()
                                    if (syn.isNotBlank()) {
                                        EnglishText(
                                            text = "Synonyms: $syn",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                        if (onLookupWikipedia != null) {
                            FilledTonalButton(
                                onClick = {
                                    if (!bubbleWikiLoading) {
                                        bubbleWikiLoading = true
                                        bubbleWikiError = null
                                        scope.launch {
                                            onLookupWikipedia(entry.word)
                                                .onSuccess { bubbleWiki = it }
                                                .onFailure { bubbleWikiError = it.localizedMessage ?: "تعذر جلب نبذة ويكيبيديا" }
                                            bubbleWikiLoading = false
                                        }
                                    }
                                },
                                modifier = Modifier.height(48.dp).testTag("immersion_wiki_btn")
                            ) {
                                Text("🌐 نبذة من ويكيبيديا")
                            }
                            if (bubbleWikiLoading) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            bubbleWikiError?.let { err ->
                                Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                            bubbleWiki?.let { wiki ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier.fillMaxWidth().testTag("immersion_wiki_extract")
                                ) {
                                    EnglishText(
                                        text = wiki.extract,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "حُفظت تلقائياً في مراجعتك السياقية القادمة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }

        Text(
            text = "اضغط على أي كلمة داخل النص لمعرفة معناها ونطقها فوراً دون مغادرة الشاشة:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Sentence-by-sentence Context Reader with Highlight & Tap-to-Translate Tokens
        session.sentences.forEachIndexed { idx, sentence ->
            val isHighlighted = idx == activeSentenceIdx
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isHighlighted) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    width = if (isHighlighted) 1.5.dp else 1.dp,
                    color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("immersion_sentence_$idx")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "جملة ${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = {
                                isAutoPlaying = false
                                playSentenceAt(idx, false)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.cd_listen_audio),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    EnglishLtrBlock(modifier = Modifier.fillMaxWidth()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            sentence.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { token ->
                                val cleanWord = token.replace(Regex("^[^A-Za-z]+|[^A-Za-z'-]+$"), "")
                                val isTarget = session.targetWords.any { it.equals(cleanWord, ignoreCase = true) }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isTarget) {
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                                    },
                                    modifier = Modifier.clickable(enabled = cleanWord.isNotBlank()) {
                                        isAutoPlaying = false
                                        onStopSpeech()
                                        scope.launch {
                                            val lookup = onLookupWordOffline(cleanWord)
                                            val initialEntry = lookup ?: DictionaryEntry(
                                                word = cleanWord,
                                                phonetic = "",
                                                arabicMeaning = if (onTranslateWordToArabic != null) "جاري الترجمة للعربية..." else session.titleAr,
                                                example = sentence,
                                                category = session.mood.labelEn
                                            )
                                            bubbleGlobalWord = null
                                            bubbleWiki = null
                                            bubbleWikiError = null
                                            bubbleWord = initialEntry
                                            onRecordContextWordSilently(cleanWord, lookup)
                                            onSpeak(cleanWord, playbackRate, null)

                                            if (lookup == null && onTranslateWordToArabic != null) {
                                                val arMeaning = runCatching { onTranslateWordToArabic(cleanWord) }
                                                    .getOrNull().orEmpty().trim()
                                                if (arMeaning.isNotBlank() && !arMeaning.equals(cleanWord, ignoreCase = true)) {
                                                    val updated = initialEntry.copy(arabicMeaning = arMeaning)
                                                    if (bubbleWord?.word.equals(cleanWord, ignoreCase = true)) {
                                                        bubbleWord = updated
                                                    }
                                                } else if (bubbleWord?.word.equals(cleanWord, ignoreCase = true)) {
                                                    bubbleWord = initialEntry.copy(arabicMeaning = "اضغط نبذة ويكيبيديا أو استمع للنطق")
                                                }
                                            }

                                            onLookupGlobalWord?.invoke(cleanWord)?.onSuccess {
                                                bubbleGlobalWord = it
                                            }
                                        }
                                    }
                                ) {
                                    EnglishText(
                                        text = token,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isTarget) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showArabicTranslations) {
                        val arSentence = sentenceTranslations[idx].orEmpty()
                        if (arSentence.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ArabicTextBlock(
                                    text = arSentence,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("immersion_sentence_ar_$idx")
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showArabicTranslations && session.arabicSummary.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "الفكرة العامة:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ArabicTextBlock(text = session.arabicSummary)
                }
            }
        }

        Button(
            onClick = onNextStage,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("immersion_to_stage2_btn")
        ) {
            Text("المرحلة التالية: أكمل الحوار بالاستماع")
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun StageTwoDialogueCompletion(
    session: ImmersionSessionContent,
    speechSpeed: Float,
    onSpeak: (text: String, rate: Float, onDone: (() -> Unit)?) -> Unit,
    onStopSpeech: () -> Unit,
    onNextStage: () -> Unit
) {
    val challenge = session.dialogueChallenge
    var selectedOption by remember(session) { mutableStateOf<String?>(null) }
    val isCorrectSelection = selectedOption?.equals(challenge.missingPhrase, ignoreCase = true) == true

    LaunchedEffect(session) {
        onSpeak(challenge.line1En, speechSpeed, null)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "المرحلة 2 • أكمل الحوار بالاستماع",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "استمع للطرف الأول ثم اختر العبارة الأنسب لإكمال الرد الطبيعي:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Line 1 Bubble
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = challenge.line1Speaker,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    EnglishText(
                        text = challenge.line1En,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
                FilledTonalIconButton(
                    onClick = { onSpeak(challenge.line1En, speechSpeed, null) },
                    modifier = Modifier.testTag("immersion_dialogue_listen_btn")
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = stringResource(R.string.cd_listen_audio))
                }
            }
        }

        // Line 2 Reply Bubble (Blank or Completed)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (selectedOption != null) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                }
            ),
            border = BorderStroke(
                1.dp,
                if (selectedOption != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = challenge.line2Speaker,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                EnglishText(
                    text = if (selectedOption != null) challenge.line2CompleteEn else challenge.line2WithBlankEn,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (selectedOption != null) {
                    ArabicTextBlock(
                        text = challenge.line2CompleteAr,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AudioSpeakButton(
                            speaking = false,
                            onClick = { onSpeak(challenge.line2CompleteEn, speechSpeed, null) }
                        )
                        Text(
                            text = if (isCorrectSelection) {
                                "✨ اختيار طبيعي وممتاز!"
                            } else {
                                "العبارة الأنسب في هذا الموقف هي «${challenge.missingPhrase}» — استمع للرد الطبيعي."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Phrase Options
        challenge.options.forEachIndexed { idx, option ->
            val isChosen = selectedOption == option
            val isMissingAnswer = option.equals(challenge.missingPhrase, ignoreCase = true)
            OutlinedButton(
                onClick = {
                    selectedOption = option
                    onStopSpeech()
                    onSpeak(challenge.line2CompleteEn, speechSpeed, null)
                },
                border = BorderStroke(
                    width = if (isChosen || (selectedOption != null && isMissingAnswer)) 2.dp else 1.dp,
                    color = when {
                        selectedOption != null && isMissingAnswer -> MaterialTheme.colorScheme.primary
                        isChosen -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("dialogue_option_$idx")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EnglishText(text = option, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    if (selectedOption != null && isMissingAnswer) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f, fill = false))

        Button(
            onClick = onNextStage,
            enabled = selectedOption != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("immersion_to_stage3_btn")
        ) {
            Text("المرحلة الأخيرة: محادثة تطبيقية (3 تبادلات)")
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StageThreeMicroChat(
    session: ImmersionSessionContent,
    settings: AppSettings,
    onSendChatTurn: suspend (ImmersionSessionContent, List<MicroChatMessage>, String, Int) -> MicroChatMessage,
    onSpeak: (text: String, rate: Float, onDone: (() -> Unit)?) -> Unit,
    onStopSpeech: () -> Unit,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recognizer = remember { VoiceRecognizerController(context) }
    DisposableEffect(Unit) { onDispose { recognizer.stopListening() } }

    val messages = remember(session) {
        mutableStateListOf(
            MicroChatMessage(
                isUser = false,
                textEn = session.chatOpeningEn,
                hintAr = session.chatOpeningAr
            )
        )
    }
    var userInput by remember(session) { mutableStateOf("") }
    var userTurnsCount by remember(session) { mutableIntStateOf(0) }
    var isSending by remember(session) { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }

    fun beginMicListening() {
        voiceError = null
        onStopSpeech()
        recognizer.startListening(
            accent = settings.recognitionDialect,
            onPartialResult = { userInput = it },
            onFinalResult = { spoken -> userInput = spoken },
            onError = { voiceError = it },
            onListeningChanged = { isListening = it }
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginMicListening() else voiceError = "مطلوب إذن الميكروفون للتحدث"
    }

    fun submitUserTurn() {
        val clean = userInput.trim()
        if (clean.isBlank() || isSending || userTurnsCount >= 3) return
        val nextTurn = userTurnsCount + 1
        userTurnsCount = nextTurn
        userInput = ""
        voiceError = null
        messages.add(MicroChatMessage(isUser = true, textEn = clean))
        isSending = true
        scope.launch {
            val reply = onSendChatTurn(session, messages.toList(), clean, nextTurn)
            messages.add(reply)
            isSending = false
            if (!settings.silentNoMicMode) {
                onSpeak(reply.textEn, settings.speechSpeed, null)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Partner Persona & Turn Counter
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "المرحلة 3 • ${session.chatPersonaTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "محادثة هادئة من 3 تبادلات — اكتب أو تحدث بالإنجليزية",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("immersion_turn_badge")
                ) {
                    Text(
                        text = "$userTurnsCount / 3",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Target Words Helper Chips (Tap to insert)
        if (userTurnsCount < 3 && session.targetWords.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                session.targetWords.forEach { w ->
                    AssistChip(
                        onClick = {
                            userInput = if (userInput.isBlank()) w else "$userInput $w"
                        },
                        label = { Text("+ $w") }
                    )
                }
            }
        }

        // Conversation Transcript
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            messages.forEach { msg ->
                val bg = if (msg.isUser) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = bg),
                    border = if (msg.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (msg.isUser) "أنت" else session.chatPersonaTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!msg.isUser) {
                                AudioSpeakButton(
                                    speaking = false,
                                    onClick = { onSpeak(msg.textEn, settings.speechSpeed, null) }
                                )
                            }
                        }
                        EnglishText(text = msg.textEn, style = MaterialTheme.typography.bodyLarge)
                        if (msg.hintAr.isNotBlank()) {
                            ArabicTextBlock(
                                text = msg.hintAr,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (isSending) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(4.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("يكتب الشريك رداً لطيفاً...", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        voiceError?.let { err ->
            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (userTurnsCount >= 3 && !isSending) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "✨ أتممت جلسة الانغماس اليومية!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "استمعت للسياق، أكملت الحوار، ومارست 3 تبادلات فعلية دون أي بطاقات حفظ تقليدية.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onComplete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("immersion_finish_btn")
                    ) {
                        Text("إنهاء الجلسة وتسجيل التقدم (+30 XP)")
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = userInput,
                    onValueChange = { userInput = it },
                    placeholder = { Text("اكتب ردك بالإنجليزية...") },
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("immersion_chat_input")
                )
                FilledTonalIconButton(
                    onClick = {
                        if (isListening) {
                            recognizer.stopListening()
                            isListening = false
                        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            beginMicListening()
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("immersion_chat_mic_btn")
                ) {
                    Icon(
                        if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.cd_start_speaking),
                        tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
                FilledTonalIconButton(
                    onClick = { submitUserTurn() },
                    enabled = userInput.isNotBlank() && !isSending,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("immersion_chat_send_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_message)
                    )
                }
            }
        }
    }
}
