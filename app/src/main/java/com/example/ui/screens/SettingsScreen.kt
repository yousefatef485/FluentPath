package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.runtime.saveable.rememberSaveable

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.example.R
import com.example.audio.VoiceOption
import com.example.data.AppLanguageOption
import com.example.data.AppSettings
import com.example.data.AppThemeOption
import com.example.data.ArabicFontOption
import com.example.data.CefrLevel
import com.example.data.EnglishFontOption
import com.example.data.FontSizePreset
import com.example.data.InstinctMode
import com.example.data.LineSpacingPreset
import com.example.data.OfflineDbStats
import com.example.data.SpeechAccent
import com.example.data.ThemeMode
import com.example.data.UserProgress
import com.example.data.VoicePersona
import com.example.notifications.StudyReminderScheduler
import com.example.ui.components.themeNameRes
import com.example.ui.theme.AppIconPickerSheet
import com.example.ui.theme.AppShapeTheme
import com.example.ui.theme.AppShapeThemeSelector
import com.example.ui.theme.FluentLauncherIcon
import com.example.ui.theme.LauncherIconPreviewBox
import com.example.ui.theme.LiveThemeIcon
import com.example.ui.theme.LocalFluentTypographyConfig
import com.example.ui.theme.arabicFontFamilyFor
import com.example.ui.theme.englishFontFamilyFor
import com.example.ui.theme.themePreviewSwatch
import com.example.util.ExternalLinksHelper
import com.example.workers.WorkScheduler
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    progress: UserProgress,
    userEmail: String?,
    offlineStats: OfflineDbStats,
    availableVoices: List<VoiceOption>,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSelectLevel: (CefrLevel) -> Unit,
    onSelectAccent: (SpeechAccent) -> Unit,
    onPreviewVoice: () -> Unit,
    onOpenFeatureStudio: () -> Unit,
    onSyncNow: () -> Unit,
    onSyncCloudCurriculum: () -> Unit = {},
    onDownloadOfflineTranslationPack: () -> Unit = {},
    onExportProgressJson: () -> String,
    onSendTelegramBackupNow: ((String) -> Unit) -> Unit,
    onResetProgress: () -> Unit,
    onSignOut: () -> Unit,
    isGuestMode: Boolean = false,
    geoExpandedCount: Int = 0,
    vaultBusy: Boolean = false,
    onBackupVaultNow: () -> Unit = {},
    onRestoreVaultNow: () -> Unit = {},
    onExpandDatabaseNow: () -> Unit = {}
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = LocalFluentTypographyConfig.current.isArabicUi

    var instinctTestStatus by remember { mutableStateOf("") }
    var telegramTestStatus by remember { mutableStateOf("") }
    var resetStep by remember { mutableIntStateOf(0) } // 0=hidden, 1=step1, 2=step2
    var showIconPickerSheet by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateSettings { it.copy(reminderEnabled = true) }
            StudyReminderScheduler.scheduleDailyReminder(context, settings.reminderHour, settings.reminderMinute)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Prominent AI Feature Builder Studio Entry!
        Card(
            onClick = onOpenFeatureStudio,
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_open_feature_studio")
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "✨ ${stringResource(R.string.feature_studio_title)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(R.string.feature_studio_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // 1. App Language Switcher
        CollapsibleSettingsSection(title = "🌐 ${stringResource(R.string.settings_section_language)}") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    AppLanguageOption.SYSTEM to R.string.lang_system,
                    AppLanguageOption.ARABIC to R.string.lang_arabic,
                    AppLanguageOption.ENGLISH to R.string.lang_english
                ).forEach { (opt, labelRes) ->
                    FilterChip(
                        selected = settings.appLanguage == opt,
                        onClick = {
                            onUpdateSettings { it.copy(appLanguage = opt) }
                            val locales = if (opt.tag.isBlank()) {
                                LocaleListCompat.getEmptyLocaleList()
                            } else {
                                LocaleListCompat.forLanguageTags(opt.tag)
                            }
                            AppCompatDelegate.setApplicationLocales(locales)
                        },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.testTag("settings_lang_${opt.name.lowercase()}")
                    )
                }
            }
        }

        // 1B. Dynamic App Icon (12 Icons) & Multi-Shape 3D Theme Engine
        CollapsibleSettingsSection(title = "✨ أيقونة التطبيق (12 أيقونة) وهندسة الأشكال الحية") {
            val activeIcon = FluentLauncherIcon.fromId(settings.launcherIconId)
            val activeShape = AppShapeTheme.fromId(settings.shapeTheme)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LauncherIconPreviewBox(
                    icon = activeIcon,
                    modifier = Modifier.size(62.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${activeIcon.id}. ${activeIcon.titleAr}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "اضغط لاختيار أيقونة الشاشة الرئيسية من بين 12 أيقونة تكيفية (تشمل الأيقونة الكلاسيكية الأصلية)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LiveThemeIcon(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = "معاينة الأيقونة الحية",
                    shapeTheme = activeShape,
                    onClick = { showIconPickerSheet = true }
                )
            }
            FilledTonalButton(
                onClick = { showIconPickerSheet = true },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_icon_picker_btn")
            ) {
                Text("🎨 فتح معرض الـ 12 أيقونة وتغيير أيقونة التطبيق")
            }
            Spacer(modifier = Modifier.height(4.dp))
            AppShapeThemeSelector(
                activeShape = activeShape,
                onSelectShape = { nextShape ->
                    onUpdateSettings { it.copy(shapeTheme = nextShape.id) }
                }
            )
        }

        // 2. Theme Studio (9 Themes — Sky Blue Primary Default First!) & Typography (12 Fonts)
        CollapsibleSettingsSection(title = "🎨 ${stringResource(R.string.settings_section_appearance)}") {
            Text(stringResource(R.string.settings_theme_mode), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                        label = { Text(if (isAr) mode.labelAr else mode.labelEn) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(stringResource(R.string.settings_color_theme), style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeOption.entries.forEach { theme ->
                    val swatch = themePreviewSwatch(theme)
                    val selected = settings.appTheme == theme
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateSettings { it.copy(appTheme = theme) } }
                            .testTag("settings_theme_${theme.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(20.dp).clip(CircleShape).background(swatch.primary))
                                Box(Modifier.size(20.dp).clip(CircleShape).background(swatch.background))
                                Box(Modifier.size(20.dp).clip(CircleShape).background(swatch.surface))
                            }
                            Text(
                                text = stringResource(themeNameRes(theme)),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (theme == AppThemeOption.SKY_BLUE) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary) {
                                    Text(
                                        text = stringResource(R.string.default_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Arabic & English Font Selectors
            Spacer(modifier = Modifier.height(6.dp))
            Text(stringResource(R.string.settings_arabic_font), style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArabicFontOption.entries.forEach { font ->
                    FilterChip(
                        selected = settings.arabicFont == font,
                        onClick = { onUpdateSettings { it.copy(arabicFont = font) } },
                        label = { Text(font.displayName, fontFamily = arabicFontFamilyFor(font)) }
                    )
                }
            }

            Text(stringResource(R.string.settings_english_font), style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EnglishFontOption.entries.forEach { font ->
                    FilterChip(
                        selected = settings.englishFont == font,
                        onClick = { onUpdateSettings { it.copy(englishFont = font) } },
                        label = { Text(font.displayName, fontFamily = englishFontFamilyFor(font)) }
                    )
                }
            }

            Text("${stringResource(R.string.settings_font_size)} (${settings.readerFontSizeSp}sp)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontSizePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settings.fontSizePreset == preset,
                        onClick = { onUpdateSettings { it.copy(fontSizePreset = preset) } },
                        label = { Text(if (isAr) preset.labelAr else preset.labelEn) }
                    )
                }
            }
            Slider(
                value = settings.readerFontSizeSp.toFloat(),
                onValueChange = { v -> onUpdateSettings { it.copy(readerFontSizeSp = v.toInt()) } },
                valueRange = 14f..24f,
                steps = 9
            )

            Text(stringResource(R.string.settings_line_spacing), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LineSpacingPreset.entries.forEach { sp ->
                    FilterChip(
                        selected = settings.lineSpacingPreset == sp,
                        onClick = { onUpdateSettings { it.copy(lineSpacingPreset = sp) } },
                        label = { Text(if (isAr) sp.labelAr else sp.labelEn) }
                    )
                }
            }

            SettingsSwitchRow(
                label = stringResource(R.string.settings_show_ipa),
                checked = settings.showIpa,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showIpa = c) } }
            )
            SettingsSwitchRow(
                label = stringResource(R.string.settings_challenge_mode),
                checked = settings.challengeMode,
                onCheckedChange = { c -> onUpdateSettings { it.copy(challengeMode = c) } }
            )
        }

        // 3. Learning & Curriculum Preferences
        CollapsibleSettingsSection(title = "📚 ${stringResource(R.string.settings_section_learning)}") {
            Text(stringResource(R.string.settings_cefr_level), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CefrLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = progress.currentLevel == lvl.code,
                        onClick = { onSelectLevel(lvl) },
                        label = { Text("${lvl.code} · ${if (isAr) lvl.arabicLabel else lvl.label}") }
                    )
                }
            }
            Text(stringResource(R.string.settings_daily_goal), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 15, 30, 45).forEach { mins ->
                    FilterChip(
                        selected = settings.dailyGoalMinutes == mins,
                        onClick = { onUpdateSettings { it.copy(dailyGoalMinutes = mins) } },
                        label = { Text("$mins min") }
                    )
                }
            }
            SettingsSwitchRow(
                label = stringResource(R.string.settings_daily_reminder),
                checked = settings.reminderEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onUpdateSettings { it.copy(reminderEnabled = true) }
                            StudyReminderScheduler.scheduleDailyReminder(context, settings.reminderHour, settings.reminderMinute)
                        }
                    } else {
                        onUpdateSettings { it.copy(reminderEnabled = false) }
                        StudyReminderScheduler.cancelDailyReminder(context)
                    }
                }
            )
            if (settings.reminderEnabled) {
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                onUpdateSettings { it.copy(reminderHour = h, reminderMinute = m) }
                                StudyReminderScheduler.scheduleDailyReminder(context, h, m)
                            },
                            settings.reminderHour,
                            settings.reminderMinute,
                            true
                        ).show()
                    }
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${stringResource(R.string.settings_reminder_time)}: %02d:%02d".format(settings.reminderHour, settings.reminderMinute))
                }
            }
            SettingsSwitchRow(
                label = stringResource(R.string.settings_auto_advance),
                checked = settings.autoAdvanceQuiz,
                onCheckedChange = { c -> onUpdateSettings { it.copy(autoAdvanceQuiz = c) } }
            )
        }

        // 4. Audio & Multi-Voice Speech Studio
        CollapsibleSettingsSection(title = "🔊 ${stringResource(R.string.settings_section_audio)}") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpeechAccent.entries.forEach { acc ->
                    FilterChip(
                        selected = progress.accent == acc.code,
                        onClick = { onSelectAccent(acc) },
                        label = { Text(if (acc == SpeechAccent.US) "🇺🇸 US" else "🇬🇧 UK") }
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = onPreviewVoice, modifier = Modifier.testTag("settings_preview_voice_btn")) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.settings_preview_voice))
                }
            }

            Text(stringResource(R.string.settings_voice_accent), style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableVoices.forEach { v ->
                    FilterChip(
                        selected = settings.voiceName == v.voiceName,
                        onClick = { onUpdateSettings { it.copy(voiceName = v.voiceName) } },
                        label = { Text(v.displayLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text(stringResource(R.string.settings_voice_persona), style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoicePersona.entries.forEach { p ->
                    FilterChip(
                        selected = settings.voicePersona == p,
                        onClick = { onUpdateSettings { it.copy(voicePersona = p, speechSpeed = p.rate) } },
                        label = { Text(if (isAr) p.labelAr else p.labelEn) }
                    )
                }
            }

            Text(stringResource(R.string.settings_speech_speed), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.25f to "1.25x").forEach { (rate, lbl) ->
                    FilterChip(
                        selected = kotlin.math.abs(settings.speechSpeed - rate) < 0.06f,
                        onClick = { onUpdateSettings { it.copy(speechSpeed = rate) } },
                        label = { Text(lbl) }
                    )
                }
            }

            Text(stringResource(R.string.settings_recognition_dialect), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpeechAccent.entries.forEach { d ->
                    FilterChip(
                        selected = settings.recognitionDialect == d,
                        onClick = { onUpdateSettings { it.copy(recognitionDialect = d) } },
                        label = { Text(if (d == SpeechAccent.US) "en-US 🇺🇸" else "en-GB 🇬🇧") }
                    )
                }
            }

            SettingsSwitchRow(
                label = stringResource(R.string.settings_autoplay_audio),
                checked = settings.autoPlayAudio,
                onCheckedChange = { c -> onUpdateSettings { it.copy(autoPlayAudio = c) } }
            )
            SettingsSwitchRow(
                label = stringResource(R.string.settings_sfx_haptics),
                checked = settings.sfxEnabled,
                onCheckedChange = { c -> onUpdateSettings { it.copy(sfxEnabled = c) } }
            )
        }

        // 5. App Updates & Version Check
            CollapsibleSettingsSection(title = "🔄 التحقق من التحديثات • App Updates") {
                var updateStatus by remember { mutableStateOf("الإصدار المثبّت حالياً جاهز للعمل. اضغط للتحقق من وجود تحديث جديد على GitHub.") }
                Text(
                    text = updateStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = {
                        updateStatus = "جارٍ التحقق من أحدث إصدار..."
                        scope.launch {
                            val latestInfo = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching {
                                    val conn = java.net.URL("https://api.github.com/repos/yousefatef485/FluentPath/releases/latest").openConnection() as java.net.HttpURLConnection
                                    conn.setRequestProperty("Accept", "application/vnd.github+json")
                                    conn.connectTimeout = 8000
                                    conn.readTimeout = 8000
                                    val body = conn.inputStream.bufferedReader().readText()
                                    val tag = org.json.JSONObject(body).optString("tag_name", "")
                                    val url = org.json.JSONObject(body).optString("html_url", "https://github.com/yousefatef485/FluentPath/releases")
                                    tag to url
                                }.getOrNull()
                            }
                            if (latestInfo != null && latestInfo.first.isNotBlank()) {
                                updateStatus = "أحدث إصدار متاح على GitHub: ${latestInfo.first} — جارٍ فتح صفحة التحميل..."
                                runCatching {
                                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(latestInfo.second))
                                    context.startActivity(intent)
                                }
                            } else {
                                updateStatus = "تعذر الاتصال بالخادم حالياً، يمكنك فتح صفحة الإصدارات يدوياً."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("التحقق من التحديثات الآن")
                }
            }

            // 6. Beginner-Friendly App Guide
            CollapsibleSettingsSection(title = "📖 دليل فهم التطبيق واستخدامه") {
                var guideExpanded by remember { mutableStateOf(true) }
                TextButton(
                    onClick = { guideExpanded = !guideExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (guideExpanded) "إخفاء الشرح المبسط ▲" else "عرض شرح كل قسم في التطبيق ▼")
                }
                if (guideExpanded) {
                    val guideItems = listOf(
                        "📘 1. تبويب تعلّم (Learn)" to "يحتوي على منهج متدرج من المستوى المبتدئ A1 حتى المتقدم C2، يشمل القواعد المشروحة بالعربية والإنجليزية، وتمارين الترتيب والفهم.",
                        "🧭 2. تبويب تدرّب (Practice)" to "ينقسم إلى: (القراءة) للضغط على أي كلمة وترجمتها فوراً من القاموس المحلي بدون إنترنت، و(المحادثة) للتدرب على النطق والاستماع، و(البطاقات) لمراجعة المفردات.",
                        "✨ 3. تبويب المدرب الذكي (AI Tutor)" to "يضم 3 أدوات ذكية: (محادثة) للتكلم بالصوت، و(دردشة ذكية) للتحاور في مواقف الحياة والعمل مع تصحيح أخطائك، و(مختبر الكتابة) لتقييم مقالاتك وجملك.",
                        "📚 4. تبويب المكتبة (Library)" to "يجمع الكتب التفاعلية المقسمة لفصول، والقاموس الشامل، والمختبرات المتخصصة (مثل الجيولوجيا والمعادن والصخور) التي تعمل بالكامل بدون إنترنت.",
                        "👤 5. تبويب حسابي والإعدادات (Profile)" to "للتحكم في المظهر، سرعة الصوت، لهجة النطق (أمريكي أو بريطاني)، التحقق من تحديثات التطبيق، وتصدير نسخة احتياطية من تقدمك."
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        guideItems.forEach { (title, desc) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }

            // 7. Offline Database & Local Storage
        CollapsibleSettingsSection(title = "💾 ${stringResource(R.string.settings_section_storage)}") {
            Text(
                text = "English: ${offlineStats.wordCount} words · ${offlineStats.verbCount} verbs · ${offlineStats.idiomCount} idioms\nGeoPath: ${offlineStats.geoMineralCount} minerals · ${offlineStats.geoTermCount} terms · ${offlineStats.geoRockCount} rocks\nAuto-Expanded Online Items Saved in Room: $geoExpandedCount\nDB Size: ${offlineStats.dbSizeKb} KB (100% Offline)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        context.cacheDir?.deleteRecursively()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_clear_cache), maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        ExternalLinksHelper.shareTextContent(
                            context = context,
                            subject = "FluentPath Progress Backup",
                            content = onExportProgressJson(),
                            chooserTitle = context.getString(R.string.settings_export_progress)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = { resetStep = 1 },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().testTag("settings_reset_progress_btn")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.settings_reset_progress))
            }
        }

        // 7A. Permanent Phone Vault (Documents/FluentPath_Vault) & Auto-Expanding Database
        CollapsibleSettingsSection(title = "🔐 خزينة الهاتف الدائمة والتوسيع التلقائي") {
            Text(
                text = "تُحفظ بياناتك تلقائياً في مجلد الهاتف المشترك Documents/FluentPath_Vault/ لتبقى محفوظة وتُسترجع تلقائياً حتى بعد حذف التطبيق وإعادة تثبيته.\nالمعادن والصخور الموسّعة تلقائياً في Room: $geoExpandedCount",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onBackupVaultNow,
                    enabled = !vaultBusy,
                    modifier = Modifier.weight(1f).testTag("settings_vault_backup_btn")
                ) {
                    Text(if (vaultBusy) "جاري الحفظ..." else "💾 حفظ بالخزينة", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRestoreVaultNow,
                    enabled = !vaultBusy,
                    modifier = Modifier.weight(1f).testTag("settings_vault_restore_btn")
                ) {
                    Text("♻️ استرجاع الآن", maxLines = 1)
                }
            }
            Button(
                onClick = onExpandDatabaseNow,
                enabled = !vaultBusy,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_auto_expand_db_btn")
            ) {
                Text("🌐 توسيع قاعدة البيانات الآن (Wikipedia · Macrostrat · Gutendex)")
            }
        }

        // 7B. Hybrid Translation Engine & Inclusive Accessibility
        CollapsibleSettingsSection(title = "🌐 محرك الترجمة وسهولة الوصول للجميع") {
            Text(
                text = "اختر محرك الترجمة المفضل (يعمل ML Kit بدون إنترنت بالكامل بعد تحميل الحزمة):",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                com.example.translation.TranslationEngineType.entries.forEach { eng ->
                    FilterChip(
                        selected = settings.translationEngine == eng.id,
                        onClick = { onUpdateSettings { it.copy(translationEngine = eng.id) } },
                        label = { Text(eng.labelAr) }
                    )
                }
            }
            OutlinedButton(
                onClick = onDownloadOfflineTranslationPack,
                modifier = Modifier.fillMaxWidth().testTag("settings_download_mlkit_btn")
            ) {
                Text("⬇️ تحميل حزمة الترجمة الأوفلاين (EN ↔ AR)")
            }
            var deeplKey by remember(settings.deeplApiKey) { mutableStateOf(settings.deeplApiKey) }
            var gcloudKey by remember(settings.googleTranslateApiKey) { mutableStateOf(settings.googleTranslateApiKey) }
            OutlinedTextField(
                value = deeplKey,
                onValueChange = {
                    deeplKey = it
                    onUpdateSettings { s -> s.copy(deeplApiKey = it.trim()) }
                },
                label = { Text("مفتاح DeepL API (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = gcloudKey,
                onValueChange = {
                    gcloudKey = it
                    onUpdateSettings { s -> s.copy(googleTranslateApiKey = it.trim()) }
                },
                label = { Text("مفتاح Google Cloud Translation API (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SettingsSwitchRow(
                label = "الوضع الصامت (بدون ميكروفون — كتابة واستماع فقط)",
                checked = settings.silentNoMicMode,
                onCheckedChange = { c -> onUpdateSettings { it.copy(silentNoMicMode = c) } }
            )
            SettingsSwitchRow(
                label = "وضع الاستماع المستمر (للتركيز الصوتي أثناء التنقل)",
                checked = settings.continuousListeningMode,
                onCheckedChange = { c -> onUpdateSettings { it.copy(continuousListeningMode = c) } }
            )
            FilledTonalButton(
                onClick = {
                    onUpdateSettings {
                        it.copy(
                            englishFont = EnglishFontOption.ATKINSON,
                            fontSizePreset = FontSizePreset.LARGE
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("settings_atkinson_preset_btn")
            ) {
                Text("👁️ تفعيل وضع القراءة المريحة (خط Atkinson Hyperlegible + خط كبير)")
            }
        }

        // 8. Account & Cloud Sync
        CollapsibleSettingsSection(title = "☁️ ${stringResource(R.string.settings_section_account)}") {
            Text(
                text = if (isGuestMode && userEmail == null) {
                    "وضع الضيف (Guest Mode) — جميع بياناتك محفوظة محلياً بأمان"
                } else {
                    "${progress.displayName} (${userEmail ?: "Google Account"})"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            val syncText = if (settings.lastSyncTimestampMs > 0L) {
                SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()).format(Date(settings.lastSyncTimestampMs))
            } else "Auto-synced"
            Text("Last Sync: $syncText", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            SettingsSwitchRow(
                label = stringResource(R.string.settings_wifi_only),
                checked = settings.wifiOnlySync,
                onCheckedChange = { c ->
                    onUpdateSettings { it.copy(wifiOnlySync = c) }
                    WorkScheduler.schedulePlaylistSync(context, c)
                }
            )
            FilledTonalButton(
                onClick = onSyncCloudCurriculum,
                modifier = Modifier.fillMaxWidth().testTag("settings_sync_cloud_curriculum_btn")
            ) {
                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("☁️ تحديث المناهج والكتب السحابية إلى الجهاز")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onSyncNow, modifier = Modifier.weight(1f).testTag("settings_sync_now_btn")) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_sync_now))
                }
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).testTag("settings_sign_out_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isGuestMode && userEmail == null) "تسجيل دخول Google" else stringResource(R.string.sign_out))
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    // 12-Icon Dynamic Launcher Picker Sheet
    if (showIconPickerSheet) {
        AppIconPickerSheet(
            selectedIconId = settings.launcherIconId,
            onIconSelected = { picked ->
                onUpdateSettings { it.copy(launcherIconId = picked.id) }
            },
            onDismiss = { showIconPickerSheet = false }
        )
    }

    // 2-Step Arabic Confirmation Dialog for Reset Learning Progress
    if (resetStep == 1) {
        AlertDialog(
            onDismissRequest = { resetStep = 0 },
            title = { Text("إعادة ضبط التقدم التعليمي؟") },
            text = { Text("سيؤدي هذا الإجراء إلى تصفير نقاط XP وسلسلة الأيام وحذف الكلمات المحفوظة والملاحظات. هل أنت متأكد؟") },
            confirmButton = {
                Button(onClick = { resetStep = 2 }) { Text("نعم، متابعة") }
            },
            dismissButton = {
                TextButton(onClick = { resetStep = 0 }) { Text(stringResource(R.string.cancel)) }
            }
        )
    } else if (resetStep == 2) {
        AlertDialog(
            onDismissRequest = { resetStep = 0 },
            title = { Text("⚠️ تأكيد نهائي لا يمكن التراجع عنه") },
            text = { Text("اضغط «تأكيد الحذف النهائي» لمسح تقدمك السحابي والمحلي والبدء من جديد.") },
            confirmButton = {
                Button(
                    onClick = {
                        resetStep = 0
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("تأكيد الحذف النهائي") }
            },
            dismissButton = {
                TextButton(onClick = { resetStep = 0 }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}


@androidx.compose.runtime.Composable
fun CollapsibleSettingsSection(
    title: String,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false,
    content: @androidx.compose.runtime.Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    var expanded by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableStateOf(initiallyExpanded)
    }
    androidx.compose.material3.Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = androidx.compose.ui.Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = androidx.compose.ui.Modifier.fillMaxWidth()
        ) {
            androidx.compose.foundation.layout.Row(
                modifier = androidx.compose.ui.Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
            ) {
                androidx.compose.foundation.layout.Column(modifier = androidx.compose.ui.Modifier.weight(1f)) {
                    androidx.compose.material3.Text(
                        text = title,
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        androidx.compose.material3.Text(
                            text = subtitle,
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                androidx.compose.material3.Icon(
                    imageVector = if (expanded) androidx.compose.material.icons.Icons.Rounded.ExpandLess
                                  else androidx.compose.material.icons.Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "طي" else "توسيع"
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = expanded,
                enter = androidx.compose.animation.expandVertically(),
                exit = androidx.compose.animation.shrinkVertically()
            ) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    content = content
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
fun PinnedUpdatesBottomBar(
    appVersion: String = "v1.0.5-offline",
    onCheckUpdates: () -> Unit
) {
    androidx.compose.material3.Surface(
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        modifier = androidx.compose.ui.Modifier.fillMaxWidth()
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = androidx.compose.ui.Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
        ) {
            androidx.compose.foundation.layout.Column {
                androidx.compose.material3.Text(
                    text = "التحديثات والإصدار ($appVersion)",
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                )
                androidx.compose.material3.Text(
                    text = "الوضع المحلي المستقل (Offline)",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.FilledTonalButton(onClick = onCheckUpdates) {
                androidx.compose.material3.Icon(
                    imageVector = androidx.compose.material.icons.Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    modifier = androidx.compose.ui.Modifier.size(18.dp)
                )
                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.ui.Modifier.width(6.dp))
                androidx.compose.material3.Text("التحديثات")
            }
        }
    }
}
