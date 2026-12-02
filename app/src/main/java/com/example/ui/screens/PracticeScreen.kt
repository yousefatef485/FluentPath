package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.audio.CommuteAudioItem
import com.example.audio.CommuteAudioService
import com.example.audio.PronunciationScorer
import com.example.audio.SpeakingEvaluationResult
import com.example.audio.VoiceRecognizerController
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.CurriculumData
import com.example.data.DictionaryEntry
import com.example.data.ImmersionMood
import com.example.data.SpeechAccent
import com.example.data.UserProgress
import com.example.data.VoicePersona
import com.example.data.WordBookmark
import com.example.data.room.CachedWikiEntity
import com.example.data.room.CachedWordEntity
import com.example.ui.components.AudioSpeakButton
import com.example.ui.components.DictionaryEntrySheet
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.components.FahhemniChipButton
import com.example.ui.components.PronunciationCoachCard
import com.example.ui.components.VoicePersonaBar
import kotlinx.coroutines.launch

@Composable
fun PracticeScreen(
    progress: UserProgress,
    settings: AppSettings,
    bookmarks: List<WordBookmark>,
    onSpeak: (String) -> Unit,
    onSpeakWithRate: (String, Float) -> Unit = { text, _ -> onSpeak(text) },
    onStartDailyImmersion: (ImmersionMood) -> Unit = {},
    onRecordContextWordSilently: (String, DictionaryEntry?) -> Unit = { _, _ -> },
    onRequestAiPronunciationTip: suspend (String, String, List<String>) -> String = { _, _, _ -> "" },
    onCompleteReading: (String) -> Unit,
    onCompleteSpeaking: (String) -> Unit,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onLookupWordOffline: suspend (String) -> DictionaryEntry?,
    onSelectVoicePersona: (VoicePersona) -> Unit,
    onOpenFahhemni: (String, String) -> Unit,
    onLookupGlobalWord: (suspend (String) -> Result<CachedWordEntity>)? = null,
    onLookupWikipedia: (suspend (String) -> Result<CachedWikiEntity>)? = null
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val activeLevel = CefrLevel.fromCode(progress.currentLevel)
    val accent = SpeechAccent.fromCode(progress.accent)

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text(stringResource(R.string.practice_flashcards)) },
                modifier = Modifier.testTag("practice_tab_immersion")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text(stringResource(R.string.practice_reading)) },
                modifier = Modifier.testTag("practice_tab_reading")
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text(stringResource(R.string.practice_speaking)) },
                modifier = Modifier.testTag("practice_tab_speaking")
            )
        }

        when (activeTab) {
            0 -> ContextImmersionTab(
                progress = progress,
                settings = settings,
                onStartDailyImmersion = onStartDailyImmersion,
                onSelectVoicePersona = onSelectVoicePersona
            )
            1 -> ReadingLookupTab(
                level = activeLevel,
                accent = accent,
                bookmarks = bookmarks,
                onSpeak = onSpeak,
                onCompleteReading = onCompleteReading,
                onToggleBookmark = onToggleBookmark,
                onLookupWordOffline = onLookupWordOffline,
                onRecordContextWordSilently = onRecordContextWordSilently,
                onOpenFahhemni = onOpenFahhemni,
                onLookupGlobalWord = onLookupGlobalWord,
                onLookupWikipedia = onLookupWikipedia
            )
            2 -> SpeakingDrillTab(
                level = activeLevel,
                settings = settings,
                onSpeakWithRate = onSpeakWithRate,
                onRequestAiPronunciationTip = onRequestAiPronunciationTip,
                onCompleteSpeaking = onCompleteSpeaking
            )
        }
    }
}

@Composable
private fun ContextImmersionTab(
    progress: UserProgress,
    settings: AppSettings,
    onStartDailyImmersion: (ImmersionMood) -> Unit,
    onSelectVoicePersona: (VoicePersona) -> Unit
) {
    val context = LocalContext.current
    val commuteState by CommuteAudioService.state.collectAsState()
    var selectedMood by remember(settings.preferredImmersionMood) {
        mutableStateOf(ImmersionMood.fromId(settings.preferredImmersionMood))
    }
    var selectedTrackIdx by remember { mutableIntStateOf(0) }
    val audioTrack = CurriculumData.vocabDecks[selectedTrackIdx]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Contextual Story & Dialogue Immersion Card (Zero Flashcards)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f)
            ),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("practice_immersion_card")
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
                        Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "التعلّم بالسياق والمحادثة التفاعلية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "استمع، أكمل الحوار، ومارس 3 تبادلات قصيرة — الكلمات التي تترجمها أثناء القراءة تدخل تلقائياً في القصص القادمة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ImmersionMood.entries.forEach { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = { selectedMood = mood },
                            label = { Text("${mood.emoji} ${mood.labelAr}") }
                        )
                    }
                }

                Button(
                    onClick = { onStartDailyImmersion(selectedMood) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("practice_start_immersion_btn")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.daily_immersion_cta))
                }
            }
        }

        // Background Audio Commute Mode Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.commute_mode_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (commuteState.isRunning) {
                                "${commuteState.currentEnglish} — ${commuteState.currentArabic}"
                            } else {
                                stringResource(R.string.commute_mode_subtitle)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurriculumData.vocabDecks.forEachIndexed { idx, deck ->
                        FilterChip(
                            selected = selectedTrackIdx == idx,
                            onClick = { selectedTrackIdx = idx },
                            label = { Text("${deck.category} (${deck.levelRange})") }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!commuteState.isRunning) {
                        Button(
                            onClick = {
                                val items = audioTrack.words.map {
                                    CommuteAudioItem(it.word, it.arabicMeaning, it.example)
                                }
                                CommuteAudioService.start(context, items, progress.accent)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("start_commute_audio_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.commute_mode_start))
                        }
                    } else {
                        FilledTonalButton(onClick = { CommuteAudioService.togglePause(context) }) {
                            Icon(
                                if (commuteState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(if (commuteState.isPaused) R.string.play else R.string.pause))
                        }
                        FilledTonalButton(onClick = { CommuteAudioService.skipNext(context) }) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.next))
                        }
                        OutlinedButton(onClick = { CommuteAudioService.stop(context) }) {
                            Icon(Icons.Rounded.Stop, contentDescription = stringResource(R.string.stop))
                        }
                    }
                }
            }
        }

        VoicePersonaBar(
            selectedPersona = settings.voicePersona,
            onSelectPersona = onSelectVoicePersona
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingLookupTab(
    level: CefrLevel,
    accent: SpeechAccent,
    bookmarks: List<WordBookmark>,
    onSpeak: (String) -> Unit,
    onCompleteReading: (String) -> Unit,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onLookupWordOffline: suspend (String) -> DictionaryEntry?,
    onRecordContextWordSilently: (String, DictionaryEntry?) -> Unit,
    onOpenFahhemni: (String, String) -> Unit,
    onLookupGlobalWord: (suspend (String) -> Result<CachedWordEntity>)? = null,
    onLookupWikipedia: (suspend (String) -> Result<CachedWikiEntity>)? = null
) {
    val scope = rememberCoroutineScope()
    val items = remember(level) {
        CurriculumData.readingItems.filter { it.level == level }.ifEmpty { CurriculumData.readingItems }
    }
    var idx by remember(level) { mutableIntStateOf(0) }
    val item = items[idx % items.size]
    var chosenAnswer by remember(item.id) { mutableStateOf<Int?>(null) }
    var activeLookup by remember { mutableStateOf<DictionaryEntry?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            EnglishText(
                item.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            AudioSpeakButton(speaking = false, onClick = { onSpeak(item.text) })
        }

        Text(
            text = "اضغط على أي كلمة في النص لترجمتها فوراً — وستظهر لاحقاً داخل قصصك اليومية تلقائياً:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            EnglishLtrBlock(modifier = Modifier.padding(14.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.text.split(Regex("\\s+")).forEach { token ->
                        Surface(
                            onClick = {
                                scope.launch {
                                    val found = onLookupWordOffline(token) ?: DictionaryEntry(
                                        word = token.replace(Regex("[^A-Za-z'-]"), ""),
                                        phonetic = "",
                                        arabicMeaning = "اضغط «فهمني» لشرح الكلمة في السياق",
                                        example = item.text.take(140),
                                        category = "Reading"
                                    )
                                    onRecordContextWordSilently(found.word, found)
                                    activeLookup = found
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            EnglishText(
                                text = token,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EnglishText(item.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                item.options.forEachIndexed { oIdx, opt ->
                    val prefix = when {
                        chosenAnswer == null -> ""
                        oIdx == item.answerIndex -> "✅ "
                        chosenAnswer == oIdx -> "❌ "
                        else -> ""
                    }
                    OutlinedButton(
                        onClick = {
                            if (chosenAnswer == null) {
                                chosenAnswer = oIdx
                                if (oIdx == item.answerIndex) onCompleteReading(item.id)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) { Text("$prefix$opt") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { idx = (idx + 1) % items.size }) {
                        Text(stringResource(R.string.next))
                    }
                    FahhemniChipButton(onClick = { onOpenFahhemni(item.title, item.text) })
                }
            }
        }
    }

    activeLookup?.let { entry ->
        val isSaved = bookmarks.any { it.word.equals(entry.word, ignoreCase = true) }
        DictionaryEntrySheet(
            entry = entry,
            bookmarked = isSaved,
            accent = accent,
            onDismiss = { activeLookup = null },
            onSpeak = onSpeak,
            onToggleBookmark = { onToggleBookmark(entry) },
            onOpenFahhemni = { onOpenFahhemni(entry.word, item.text) },
            onLookupGlobalWord = onLookupGlobalWord,
            onLookupWikipedia = onLookupWikipedia
        )
    }
}

@Composable
private fun SpeakingDrillTab(
    level: CefrLevel,
    settings: AppSettings,
    onSpeakWithRate: (String, Float) -> Unit,
    onRequestAiPronunciationTip: suspend (String, String, List<String>) -> String,
    onCompleteSpeaking: (String) -> Unit
) {
    val context = LocalContext.current
    val recognizer = remember { VoiceRecognizerController(context) }
    DisposableEffect(Unit) { onDispose { recognizer.stopListening() } }

    val prompts = remember(level) {
        CurriculumData.speakingPrompts.filter { it.level == level }.ifEmpty { CurriculumData.speakingPrompts }
    }
    var idx by remember(level) { mutableIntStateOf(0) }
    val prompt = prompts[idx % prompts.size]

    var listening by remember { mutableStateOf(false) }
    var partial by remember { mutableStateOf("") }
    var spokenFinal by remember(prompt.id) { mutableStateOf("") }
    var evalResult by remember(prompt.id) { mutableStateOf<SpeakingEvaluationResult?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun beginListening() {
        errorMsg = null
        recognizer.startListening(
            accent = settings.recognitionDialect,
            onPartialResult = { partial = it },
            onFinalResult = { spoken ->
                partial = spoken
                spokenFinal = spoken
                val ev = PronunciationScorer.evaluate(prompt.text, spoken)
                evalResult = ev
                if (ev.matchPercent >= 65) onCompleteSpeaking(prompt.id)
            },
            onError = { errorMsg = it },
            onListeningChanged = { listening = it }
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginListening() else errorMsg = "Microphone permission is required."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "تلميح عربي: ${prompt.arabicHint}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PronunciationCoachCard(
            targetSentence = prompt.text,
            spokenTranscript = spokenFinal.ifBlank { partial },
            isListening = listening,
            silentMode = settings.silentMode,
            onSpeakSentence = { text, rate -> onSpeakWithRate(text, rate) },
            onStartListening = {
                if (listening) {
                    recognizer.stopListening()
                    listening = false
                } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    beginListening()
                } else {
                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onRequestAiPronunciationTip = onRequestAiPronunciationTip,
            onManualTypedAnswer = { typed ->
                spokenFinal = typed
                val ev = PronunciationScorer.evaluate(prompt.text, typed)
                evalResult = ev
                if (ev.matchPercent >= 65) onCompleteSpeaking(prompt.id)
            }
        )

        evalResult?.let { ev ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
                Text(
                    text = "🎯 Pronunciation Match: ${ev.matchPercent}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        OutlinedButton(
            onClick = { idx = (idx + 1) % prompts.size },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(stringResource(R.string.next))
        }
    }
}
