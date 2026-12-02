package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundHapticsManager
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.CurriculumData
import com.example.data.CustomAiFeatureRow
import com.example.data.ImmersionMood
import com.example.data.LessonItem
import com.example.data.MistakeCategory
import com.example.data.SpeechAccent
import com.example.data.UserProgress
import com.example.data.room.GeneratedMiniLessonEntity
import com.example.ui.components.AccentToggleChip
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.AudioSpeakButton
import com.example.ui.components.CefrBadge
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.components.FahhemniChipButton
import com.example.ui.components.LanguagePillButton
import com.example.ui.components.LiveIconKind
import com.example.ui.components.LiveThemeIcon
import com.example.ui.components.PersonalNotesCard
import com.example.ui.theme.LocalFluentTypographyConfig
import kotlinx.coroutines.delay
import org.json.JSONArray

@Composable
fun LearnScreen(
    progress: UserProgress,
    settings: AppSettings,
    pinnedFeatures: List<CustomAiFeatureRow>,
    miniLessons: List<GeneratedMiniLessonEntity> = emptyList(),
    todayListeningMinutes: Int = 0,
    soundHaptics: SoundHapticsManager,
    onSelectLevel: (CefrLevel) -> Unit,
    onToggleAccent: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartDailyImmersion: (ImmersionMood) -> Unit = {},
    onOpenAudioLibrary: () -> Unit = {},
    onOpenTranslator: () -> Unit = {},
    onOpenGeoPath: () -> Unit,
    onOpenFeatureStudio: () -> Unit,
    onOpenSmartRequest: () -> Unit = {},
    onOpenSpecialtyPacks: () -> Unit = {},
    onGenerateMiniLesson: () -> Unit = {},
    onRunFeature: (CustomAiFeatureRow) -> Unit,
    onSpeak: (String) -> Unit,
    onCompleteLesson: (String, Long) -> Unit,
    onAwardDailyChallengeXp: (Long) -> Unit,
    onLogMistake: (MistakeCategory) -> Unit,
    onSaveStudyNote: (String, String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    val activeLevel = CefrLevel.fromCode(progress.currentLevel)
    val accent = SpeechAccent.fromCode(progress.accent)
    val isAr = LocalFluentTypographyConfig.current.isArabicUi
    var openLesson by remember { mutableStateOf<LessonItem?>(null) }
    var openMiniLesson by remember { mutableStateOf<GeneratedMiniLessonEntity?>(null) }
    var selectedMood by remember(settings.preferredImmersionMood) {
        mutableStateOf(ImmersionMood.fromId(settings.preferredImmersionMood))
    }

    if (openLesson != null) {
        LessonDetailView(
            lesson = openLesson!!,
            settings = settings,
            initialNote = settings.studyNotes["lesson_${openLesson!!.id}"].orEmpty(),
            isCompleted = progress.completedLessonIds.contains(openLesson!!.id),
            soundHaptics = soundHaptics,
            onBack = { openLesson = null },
            onSpeak = onSpeak,
            onComplete = { bonus ->
                onCompleteLesson(openLesson!!.id, bonus)
            },
            onLogMistake = onLogMistake,
            onSaveNote = onSaveStudyNote,
            onOpenFahhemni = onOpenFahhemni
        )
        return
    }

    val lessons = remember(activeLevel) { CurriculumData.lessonsFor(activeLevel) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top App Bar Row: Brand + Language Pill + Accent + Settings
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveThemeIcon(kind = LiveIconKind.STREAK_FLAME, size = 28.dp, contentDescription = "Streak Flame")
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "🔥 ${progress.streakDays}d · ⭐ ${progress.xp} XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LanguagePillButton(onToggleLanguage = onToggleLanguage)
                    AccentToggleChip(accent = accent, onToggle = onToggleAccent)
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Calm Top Hero Card: "جلسة اليوم • 4 دقائق" (Context & Dialogue Immersion)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                ),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_daily_immersion_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.daily_immersion_hero_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        CefrBadge(level = activeLevel)
                    }
                    Text(
                        text = stringResource(R.string.daily_immersion_hero_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ImmersionMood.entries.forEach { mood ->
                            FilterChip(
                                selected = selectedMood == mood,
                                onClick = { selectedMood = mood },
                                label = {
                                    Text("${mood.emoji} ${if (isAr) mood.labelAr else mood.labelEn}")
                                },
                                modifier = Modifier.testTag("mood_chip_${mood.id}")
                            )
                        }
                    }

                    Button(
                        onClick = { onStartDailyImmersion(selectedMood) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_daily_immersion_btn")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.daily_immersion_cta),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Calm Daily Progress Strip: Listening Minutes + Completed Dialogues
        item {
            val goalMins = settings.dailyGoalMinutes.coerceAtLeast(4)
            val listeningRatio = (todayListeningMinutes.toFloat() / goalMins.toFloat()).coerceIn(0f, 1f)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_daily_progress_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "🎧 دقائق الاستماع اليوم",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$todayListeningMinutes / $goalMins دقيقة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "💬 المحادثات المنجزة",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${settings.completedDialoguesCount} جلسة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { listeningRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                }
            }
        }

        // Quick Access: Audio Library & Translator
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenAudioLibrary,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("home_quick_audio_library_btn")
                ) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.quick_audio_library), maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenTranslator,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("home_quick_translator_btn")
                ) {
                    Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.quick_translator), maxLines = 1)
                }
            }
        }

        // Prominent GeoPath Academy Switcher Card
        item {
            Card(
                onClick = onOpenGeoPath,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_geopath_switcher_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("🪨", style = MaterialTheme.typography.headlineMedium)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.geopath_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = stringResource(R.string.geopath_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primary) {
                        Text(
                            text = stringResource(R.string.geopath_open_button),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Smart Studio ("اطلب من التطبيق"), Specialty Packs & Parallel Features
        item {
            Card(
                onClick = onOpenSmartRequest,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                modifier = Modifier.fillMaxWidth().testTag("home_smart_request_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiveThemeIcon(kind = LiveIconKind.AI_COMPASS_STAR, size = 34.dp, contentDescription = "Smart Studio")
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "اطلب من التطبيق (Smart Studio)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "اطلب قصة صوتية، اختبار، خطة تعلم أو محادثة بنقرة واحدة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onOpenSpecialtyPacks,
                    modifier = Modifier.testTag("home_specialty_packs_btn")
                ) {
                    Text("📦 حزم التخصصات")
                }
                FilledTonalButton(
                    onClick = onOpenFeatureStudio,
                    modifier = Modifier.testTag("home_add_ai_feature_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("✨ ${stringResource(R.string.feature_studio_title)}")
                }
                pinnedFeatures.forEach { feat ->
                    OutlinedButton(
                        onClick = { onRunFeature(feat) },
                        modifier = Modifier.testTag("home_pinned_feature_${feat.id}")
                    ) {
                        Text("${feat.iconEmoji} ${if (isAr) feat.titleAr else feat.titleEn}")
                    }
                }
            }
        }

        // Error-Based AI Remedial Mini-Lessons
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("🩺 دروس علاجية لنقاط ضعفك", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("يولّد الذكاء الاصطناعي درساً وقصة قصيرة بناءً على أخطائك", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(onClick = onGenerateMiniLesson, modifier = Modifier.testTag("generate_mini_lesson_btn")) {
                            Text("توليد درس")
                        }
                    }
                    miniLessons.take(3).forEach { ml ->
                        OutlinedButton(
                            onClick = { openMiniLesson = ml },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("📖 ${ml.titleAr} (${ml.level})", maxLines = 1)
                        }
                    }
                }
            }
        }

        // CEFR Level Selector Strip
        item {
            Text(
                text = stringResource(R.string.learn_header_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CefrLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = lvl == activeLevel,
                        onClick = { onSelectLevel(lvl) },
                        label = { Text("${lvl.code} · ${if (isAr) lvl.arabicLabel else lvl.label}") },
                        modifier = Modifier.testTag("level_chip_${lvl.code}")
                    )
                }
            }
        }

        // Lessons for Active Level
        items(lessons, key = { it.id }) { lesson ->
            val completed = progress.completedLessonIds.contains(lesson.id)
            Card(
                onClick = { openLesson = lesson },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_card_${lesson.id}")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CefrBadge(level = lesson.level)
                        if (completed) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Completed",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    EnglishText(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    ArabicTextBlock(
                        text = lesson.arabicTitle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    openMiniLesson?.let { ml ->
        val questions = remember(ml.id) {
            runCatching {
                val arr = JSONArray(ml.questionsJson)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val optsArr = o.optJSONArray("options") ?: JSONArray()
                    val opts = (0 until optsArr.length()).map { j -> optsArr.getString(j) }
                    Triple(o.optString("question"), opts, o.optInt("answerIndex", 0))
                }
            }.getOrDefault(emptyList())
        }
        AlertDialog(
            onDismissRequest = { openMiniLesson = null },
            title = { Text("🩺 ${ml.titleAr}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EnglishText(ml.storyEn, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        AudioSpeakButton(speaking = false, onClick = { onSpeak(ml.storyEn) })
                    }
                    ArabicTextBlock(ml.storyAr, color = MaterialTheme.colorScheme.primary)
                    questions.forEach { (q, opts, ans) ->
                        var picked by remember(q) { mutableStateOf<Int?>(null) }
                        EnglishText(q, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        opts.forEachIndexed { idx, opt ->
                            val mark = when {
                                picked == null -> ""
                                idx == ans -> "✅ "
                                picked == idx -> "❌ "
                                else -> ""
                            }
                            OutlinedButton(
                                onClick = { if (picked == null) picked = idx },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("$mark$opt") }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAwardDailyChallengeXp(25L)
                    openMiniLesson = null
                }) { Text("إنهاء (+25 XP)") }
            },
            dismissButton = {
                TextButton(onClick = { openMiniLesson = null }) { Text(stringResource(R.string.close)) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonDetailView(
    lesson: LessonItem,
    settings: AppSettings,
    initialNote: String,
    isCompleted: Boolean,
    soundHaptics: SoundHapticsManager,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onComplete: (Long) -> Unit,
    onLogMistake: (MistakeCategory) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    BackHandler { onBack() }
    val view = LocalView.current
    var showArabic by remember { mutableStateOf(!settings.challengeMode) }

    // Tap-to-Order Sentence Builder built from first lesson example
    val builderTarget = remember(lesson.id) { lesson.examples.firstOrNull()?.en.orEmpty() }
    val targetWords = remember(builderTarget) {
        builderTarget.split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    val shuffledWords = remember(builderTarget) { targetWords.shuffled() }
    var chosenWordIndices by remember(lesson.id) { mutableStateOf<List<Int>>(emptyList()) }
    var builderResult by remember(lesson.id) { mutableStateOf<Boolean?>(null) }

    // Quiz with Combo & Auto-Advance
    var qIndex by remember(lesson.id) { mutableIntStateOf(0) }
    var selectedOpt by remember(lesson.id, qIndex) { mutableStateOf<Int?>(null) }
    var comboCount by remember(lesson.id) { mutableIntStateOf(0) }
    var quizFinished by remember(lesson.id) { mutableStateOf(false) }

    val currentQuestion = lesson.quiz.getOrNull(qIndex)

    LaunchedEffect(selectedOpt, qIndex) {
        if (selectedOpt != null && settings.autoAdvanceQuiz && currentQuestion != null) {
            delay(1300)
            if (qIndex + 1 < lesson.quiz.size) {
                qIndex++
                selectedOpt = null
            } else if (!quizFinished) {
                quizFinished = true
                soundHaptics.playCelebration(settings.sfxEnabled, view)
                onComplete(30L + (comboCount * 5L))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("lesson_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                EnglishText(lesson.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                ArabicTextBlock(lesson.arabicTitle, color = MaterialTheme.colorScheme.primary)
            }
            FilledTonalButton(onClick = { showArabic = !showArabic }) {
                Text(stringResource(if (showArabic) R.string.hide_arabic_toggle else R.string.show_arabic_toggle))
            }
        }

        if (showArabic) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArabicTextBlock(text = lesson.arabicExplanation)
                    FahhemniChipButton(onClick = { onOpenFahhemni(lesson.title, lesson.arabicExplanation) })
                }
            }
        }

        // Bilingual Examples
        lesson.examples.forEach { ex ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EnglishText(ex.en, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        if (showArabic) {
                            ArabicTextBlock(ex.ar, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    AudioSpeakButton(speaking = false, onClick = { onSpeak(ex.en) })
                }
            }
        }

        // Tap-to-Order Sentence Builder
        if (targetWords.size >= 3) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🧩 ${stringResource(R.string.sentence_builder_title)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.sentence_builder_hint), style = MaterialTheme.typography.bodySmall)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val assembled = chosenWordIndices.joinToString(" ") { shuffledWords[it] }
                        EnglishText(
                            text = assembled.ifBlank { "..." },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    EnglishLtrBlock(modifier = Modifier.fillMaxWidth()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            shuffledWords.forEachIndexed { idx, word ->
                                val used = idx in chosenWordIndices
                                FilterChip(
                                    selected = used,
                                    onClick = {
                                        chosenWordIndices = if (used) chosenWordIndices - idx else chosenWordIndices + idx
                                        builderResult = null
                                    },
                                    label = { Text(word) }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            chosenWordIndices = emptyList()
                            builderResult = null
                        }) { Text(stringResource(R.string.clear_words)) }
                        Button(
                            onClick = {
                                val built = chosenWordIndices.joinToString(" ") { shuffledWords[it] }
                                val ok = built.equals(targetWords.joinToString(" "), ignoreCase = true)
                                builderResult = ok
                                if (ok) soundHaptics.playCorrect(settings.sfxEnabled, view)
                                else {
                                    soundHaptics.playError(settings.sfxEnabled, view)
                                    onLogMistake(MistakeCategory.GRAMMAR_TENSES)
                                }
                            },
                            enabled = chosenWordIndices.isNotEmpty()
                        ) { Text(stringResource(R.string.check_answer)) }
                    }
                    builderResult?.let { ok ->
                        Text(
                            text = if (ok) "✅ ممتاز! ترتيب الجملة صحيح تماماً" else "❌ حاول مرة أخرى — الجملة الصحيحة: $builderTarget",
                            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Interactive Lesson Quiz
        if (currentQuestion != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quiz ${qIndex + 1} / ${lesson.quiz.size}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (comboCount > 0) {
                            Text("🔥 Combo x$comboCount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    EnglishText(currentQuestion.question, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)

                    currentQuestion.options.forEachIndexed { idx, opt ->
                        val isCorrect = idx == currentQuestion.answerIndex
                        val prefix = when {
                            selectedOpt == null -> ""
                            isCorrect -> "✅ "
                            selectedOpt == idx -> "❌ "
                            else -> ""
                        }
                        OutlinedButton(
                            onClick = {
                                if (selectedOpt == null) {
                                    selectedOpt = idx
                                    if (isCorrect) {
                                        comboCount++
                                        soundHaptics.playCorrect(settings.sfxEnabled, view)
                                    } else {
                                        comboCount = 0
                                        soundHaptics.playError(settings.sfxEnabled, view)
                                        onLogMistake(MistakeCategory.GRAMMAR_TENSES)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("$prefix$opt")
                        }
                    }

                    if (selectedOpt != null) {
                        ArabicTextBlock("💡 ${currentQuestion.arabicExplanation}", color = MaterialTheme.colorScheme.primary)
                        if (!settings.autoAdvanceQuiz) {
                            Button(
                                onClick = {
                                    if (qIndex + 1 < lesson.quiz.size) {
                                        qIndex++
                                        selectedOpt = null
                                    } else if (!quizFinished) {
                                        quizFinished = true
                                        soundHaptics.playCelebration(settings.sfxEnabled, view)
                                        onComplete(30L + (comboCount * 5L))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text(stringResource(R.string.next)) }
                        }
                    }
                    if (quizFinished || isCompleted) {
                        Text(
                            text = "🎉 أحسنت! اكتمل هذا الدرس وحصلت على نقاط XP.",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Personal Study Notes
        PersonalNotesCard(
            noteKey = "lesson_${lesson.id}",
            initialNote = initialNote,
            onSaveNote = onSaveNote
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}
