package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.fluentPathSettingsStore by preferencesDataStore(name = "fluentpath_prefs")

enum class ThemeMode(val labelEn: String, val labelAr: String) {
    SYSTEM("System", "النظام"),
    LIGHT("Light", "فاتح"),
    DARK("Dark", "داكن");

    companion object {
        fun fromName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class AppThemeOption(
    val id: String,
    val isDarkOnly: Boolean = false,
    val supportsLightAndDark: Boolean = false
) {
    SKY_BLUE("sky_blue", isDarkOnly = false, supportsLightAndDark = true),
    CLASSIC_LIGHT("classic_light", isDarkOnly = false),
    MIDNIGHT_OLED("midnight_oled", isDarkOnly = true),
    WARM_SEPIA("warm_sepia", isDarkOnly = false),
    ROYAL_INDIGO("royal_indigo", isDarkOnly = true),
    EMERALD_ACADEMY("emerald_academy", isDarkOnly = false),
    OCEAN_BREEZE("ocean_breeze", isDarkOnly = false),
    SUNSET_AMBER("sunset_amber", isDarkOnly = true),
    CYBER_NEON("cyber_neon", isDarkOnly = true);

    companion object {
        fun fromId(raw: String?): AppThemeOption =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: SKY_BLUE
    }
}

enum class AppLanguageOption(val tag: String) {
    SYSTEM(""),
    ARABIC("ar"),
    ENGLISH("en");

    companion object {
        fun fromTag(raw: String?): AppLanguageOption =
            entries.firstOrNull { it.tag == raw || it.name == raw } ?: SYSTEM
    }
}

enum class ArabicFontOption(val id: String, val displayName: String) {
    CAIRO("cairo", "Cairo"),
    AMIRI("amiri", "Amiri"),
    TAJAWAL("tajawal", "Tajawal"),
    IBM_PLEX_ARABIC("ibm_plex", "IBM Plex Sans Arabic"),
    NOTO_KUFI("noto_kufi", "Noto Kufi Arabic"),
    READEX_PRO("readex_pro", "Readex Pro");

    companion object {
        fun fromId(raw: String?): ArabicFontOption =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: CAIRO
    }
}

enum class EnglishFontOption(val id: String, val displayName: String) {
    INTER("inter", "Inter"),
    MERRIWEATHER("merriweather", "Merriweather"),
    LORA("lora", "Lora"),
    ATKINSON("atkinson", "Atkinson Hyperlegible"),
    PLUS_JAKARTA("plus_jakarta", "Plus Jakarta Sans"),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono"),
    TINOS("tinos", "Times New Roman (Tinos)");

    companion object {
        fun fromId(raw: String?): EnglishFontOption =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: PLUS_JAKARTA
    }
}

enum class FontSizePreset(val scale: Float, val labelEn: String, val labelAr: String) {
    SMALL(0.9f, "Small", "صغير"),
    NORMAL(1.0f, "Normal", "عادي"),
    LARGE(1.15f, "Large", "كبير");

    companion object {
        fun fromName(raw: String?): FontSizePreset =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class LineSpacingPreset(val multiplier: Float, val labelEn: String, val labelAr: String) {
    COMPACT(1.25f, "Compact", "مضغوط"),
    COMFORTABLE(1.45f, "Comfortable", "مريح"),
    SPACIOUS(1.70f, "Spacious", "واسع");

    companion object {
        fun fromName(raw: String?): LineSpacingPreset =
            entries.firstOrNull { it.name == raw } ?: COMFORTABLE
    }
}

enum class VoicePersona(
    val id: String,
    val rate: Float,
    val pitch: Float,
    val labelEn: String,
    val labelAr: String
) {
    SLOW_DICTATION("slow_dictation", 0.70f, 1.0f, "Slow Dictation (0.70x)", "إملاء بطيء (0.70x)"),
    CLEAR_TEACHER("clear_teacher", 0.90f, 1.02f, "Clear Teacher (0.90x)", "معلم واضح (0.90x)"),
    NATURAL_NATIVE("natural_native", 1.00f, 1.0f, "Natural Native (1.0x)", "متحدث طبيعي (1.0x)"),
    FAST_FLUENCY("fast_fluency", 1.25f, 1.04f, "Fast Fluency (1.25x)", "طلاقة سريعة (1.25x)");

    companion object {
        fun fromId(raw: String?): VoicePersona =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: NATURAL_NATIVE
    }
}

enum class InstinctMode(val id: String) {
    DIRECT_LINK("direct_link"),
    CUSTOM_API("custom_api");

    companion object {
        fun fromId(raw: String?): InstinctMode =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: DIRECT_LINK
    }
}

enum class MistakeCategory(val key: String) {
    GRAMMAR_TENSES("grammar"),
    PREPOSITIONS("prepositions"),
    VOCABULARY("vocabulary"),
    SPELLING("spelling")
}

enum class AppShapeTheme(val id: String, val labelEn: String, val labelAr: String) {
    CLASSIC("classic", "Classic Modern", "الشكل العصري"),
    STONE("stone", "Sculpted Stone", "الشكل الحجري"),
    RIVER("river", "Flowing River", "الشكل النهري"),
    CRYSTAL("crystal", "Polygonal Crystal", "الشكل البلوري"),
    NATURE("nature", "Organic Wood", "الشكل الطبيعي"),
    OBSIDIAN_GOLD("obsidian_gold", "Obsidian Gold", "المعدني الفاخر");

    companion object {
        fun fromId(raw: String?): AppShapeTheme =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: CLASSIC
    }
}

enum class ReaderPaperTexture(val id: String, val labelEn: String, val labelAr: String) {
    CREAM("cream", "Cream", "كريمي"),
    SEPIA("sepia", "Sepia", "ورقي قديم"),
    WHITE("white", "Pure White", "أبيض ساطع"),
    NIGHT("night", "Night Ink", "ليلي");

    companion object {
        fun fromId(raw: String?): ReaderPaperTexture =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: CREAM
    }
}

enum class LauncherIconOption(
    val id: String,
    val aliasSuffix: String,
    val labelEn: String,
    val labelAr: String
) {
    DEFAULT("default", ".MainActivityDefault", "Navy & Gold", "كحلي وذهبي"),
    SKY("sky", ".MainActivitySky", "Sky & River", "سماوي ونهري"),
    EMERALD("emerald", ".MainActivityEmerald", "Royal Emerald", "زمردي ملكي"),
    CYAN("cyan", ".MainActivityCyan", "Sci-Fi Cyan", "تقني سيان"),
    PURPLE("purple", ".MainActivityPurple", "Aurora Purple", "شفق بنفسجي"),
    COPPER("copper", ".MainActivityCopper", "Obsidian Copper", "نحاسي جيولوجي"),
    SAND("sand", ".MainActivitySand", "Sand & Turquoise", "رملي وفيروزي"),
    MINIMAL("minimal", ".MainActivityMinimal", "Swiss Minimal", "سويسري حديث");

    companion object {
        fun fromId(raw: String?): LauncherIconOption = when (raw?.lowercase()) {
            "stone" -> COPPER
            "river" -> SKY
            "crystal" -> PURPLE
            "gold" -> DEFAULT
            else -> entries.firstOrNull { it.id == raw || it.name == raw } ?: DEFAULT
        }
    }
}

data class AppSettings(
    val appLanguage: AppLanguageOption = AppLanguageOption.SYSTEM,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val appTheme: AppThemeOption = AppThemeOption.SKY_BLUE,
    val shapeTheme: AppShapeTheme = AppShapeTheme.CLASSIC,
    val fluentThemeStyleId: String = "",
    val paperTexture: ReaderPaperTexture = ReaderPaperTexture.CREAM,
    val launcherIcon: LauncherIconOption = LauncherIconOption.DEFAULT,
    val arabicFont: ArabicFontOption = ArabicFontOption.CAIRO,
    val englishFont: EnglishFontOption = EnglishFontOption.PLUS_JAKARTA,
    val fluentFontChoiceId: String = "",
    val fontSizePreset: FontSizePreset = FontSizePreset.NORMAL,
    val readerFontSizeSp: Int = 17,
    val lineSpacingPreset: LineSpacingPreset = LineSpacingPreset.COMFORTABLE,
    val showIpa: Boolean = true,
    val challengeMode: Boolean = false,
    val silentMode: Boolean = false,
    val continuousListeningMode: Boolean = false,
    val isGuestMode: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val onboardingGoal: String = "General Fluency",
    val dailyGoalMinutes: Int = 15,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val autoAdvanceQuiz: Boolean = true,
    val voiceName: String = "",
    val voicePersona: VoicePersona = VoicePersona.NATURAL_NATIVE,
    val speechSpeed: Float = 1.0f,
    val autoPlayAudio: Boolean = false,
    val recognitionDialect: SpeechAccent = SpeechAccent.US,
    val sfxEnabled: Boolean = true,
    val wifiOnlySync: Boolean = false,
    val lastSyncTimestampMs: Long = 0L,
    val lastCurriculumSyncMs: Long = 0L,
    val localCurriculumVersion: Int = 0,
    // Local Guest Persistence
    val guestXp: Long = 0L,
    val guestStreakDays: Long = 1L,
    val guestLevel: String = "B1",
    val guestAccent: String = "US",
    val guestCompletedLessonIds: List<String> = emptyList(),
    val guestMasteredWordIds: List<String> = emptyList(),
    // Instinct Integration
    val instinctMode: InstinctMode = InstinctMode.DIRECT_LINK,
    val instinctDirectUrl: String = "https://t.me/",
    val instinctEndpointUrl: String = "",
    val instinctApiKey: String = "",
    val geminiApiKey: String = "",
    // Telegram & Email Updates Center
    val telegramBotToken: String = "",
    val telegramChatId: String = "",
    val notificationEmail: String = "",
    val notifyDbUpdates: Boolean = true,
    val periodicStudyReportEnabled: Boolean = false,
    val checkAppVersionOnLaunch: Boolean = true,
    // Analytics, Games & Notes
    val activityHeatmap: Map<String, Int> = emptyMap(),
    val mistakeCounts: Map<String, Int> = emptyMap(),
    val wordBlitzHighScore: Int = 0,
    val completedDialoguesCount: Int = 0,
    val preferredImmersionMood: String = "daily_dialogue",
    val studyNotes: Map<String, String> = emptyMap(),
    val bookProgress: Map<String, Int> = emptyMap()
)

class AppSettingsStore(private val context: Context) {
    private object Keys {
        val appLanguage = stringPreferencesKey("app_language")
        val themeMode = stringPreferencesKey("theme_mode")
        val appTheme = stringPreferencesKey("app_theme")
        val arabicFont = stringPreferencesKey("arabic_font")
        val englishFont = stringPreferencesKey("english_font")
        val fluentFontChoiceId = stringPreferencesKey("fluent_font_choice_id")
        val fontSizePreset = stringPreferencesKey("font_size_preset")
        val readerFontSizeSp = intPreferencesKey("reader_font_size_sp")
        val lineSpacingPreset = stringPreferencesKey("line_spacing_preset")
        val showIpa = booleanPreferencesKey("show_ipa")
        val challengeMode = booleanPreferencesKey("challenge_mode")
        val dailyGoalMinutes = intPreferencesKey("daily_goal_minutes")
        val reminderEnabled = booleanPreferencesKey("reminder_enabled")
        val reminderHour = intPreferencesKey("reminder_hour")
        val reminderMinute = intPreferencesKey("reminder_minute")
        val autoAdvanceQuiz = booleanPreferencesKey("auto_advance_quiz")
        val voiceName = stringPreferencesKey("voice_name")
        val voicePersona = stringPreferencesKey("voice_persona")
        val speechSpeed = floatPreferencesKey("speech_speed")
        val autoPlayAudio = booleanPreferencesKey("auto_play_audio")
        val recognitionDialect = stringPreferencesKey("recognition_dialect")
        val sfxEnabled = booleanPreferencesKey("sfx_enabled")
        val wifiOnlySync = booleanPreferencesKey("wifi_only_sync")
        val lastSyncTimestampMs = longPreferencesKey("last_sync_ts")
        val instinctMode = stringPreferencesKey("instinct_mode")
        val instinctDirectUrl = stringPreferencesKey("instinct_direct_url")
        val instinctEndpointUrl = stringPreferencesKey("instinct_endpoint_url")
        val instinctApiKey = stringPreferencesKey("instinct_api_key")
        val geminiApiKey = stringPreferencesKey("gemini_api_key")
        val telegramBotToken = stringPreferencesKey("telegram_bot_token")
        val telegramChatId = stringPreferencesKey("telegram_chat_id")
        val notificationEmail = stringPreferencesKey("notification_email")
        val notifyDbUpdates = booleanPreferencesKey("notify_db_updates")
        val periodicStudyReportEnabled = booleanPreferencesKey("periodic_study_report")
        val checkAppVersionOnLaunch = booleanPreferencesKey("check_app_version")
        val activityHeatmapJson = stringPreferencesKey("activity_heatmap_json")
        val mistakeCountsJson = stringPreferencesKey("mistake_counts_json")
        val wordBlitzHighScore = intPreferencesKey("word_blitz_high_score")
        val completedDialoguesCount = intPreferencesKey("completed_dialogues_count")
        val preferredImmersionMood = stringPreferencesKey("preferred_immersion_mood")
        val studyNotesJson = stringPreferencesKey("study_notes_json")
        val bookProgressJson = stringPreferencesKey("book_progress_json")
        val shapeTheme = stringPreferencesKey("shape_theme")
        val fluentThemeStyleId = stringPreferencesKey("fluent_theme_style_id")
        val paperTexture = stringPreferencesKey("paper_texture")
        val launcherIcon = stringPreferencesKey("launcher_icon")
        val silentMode = booleanPreferencesKey("silent_mode")
        val continuousListeningMode = booleanPreferencesKey("continuous_listening_mode")
        val isGuestMode = booleanPreferencesKey("is_guest_mode")
        val hasCompletedOnboarding = booleanPreferencesKey("has_completed_onboarding")
        val onboardingGoal = stringPreferencesKey("onboarding_goal")
        val lastCurriculumSyncMs = longPreferencesKey("last_curriculum_sync_ms")
        val guestXp = longPreferencesKey("guest_xp")
        val guestStreakDays = longPreferencesKey("guest_streak_days")
        val guestLevel = stringPreferencesKey("guest_level")
        val guestAccent = stringPreferencesKey("guest_accent")
        val guestLessonsJson = stringPreferencesKey("guest_lessons_json")
        val guestWordsJson = stringPreferencesKey("guest_words_json")
        val localCurriculumVersion = intPreferencesKey("LOCAL_CURRICULUM_VERSION")
    }

    val settingsFlow: Flow<AppSettings> = context.fluentPathSettingsStore.data.map { p ->
        AppSettings(
            appLanguage = AppLanguageOption.fromTag(p[Keys.appLanguage]),
            themeMode = ThemeMode.fromName(p[Keys.themeMode]),
            appTheme = AppThemeOption.fromId(p[Keys.appTheme]),
            arabicFont = ArabicFontOption.fromId(p[Keys.arabicFont]),
            englishFont = EnglishFontOption.fromId(p[Keys.englishFont]),
            fluentFontChoiceId = p[Keys.fluentFontChoiceId].orEmpty(),
            fontSizePreset = FontSizePreset.fromName(p[Keys.fontSizePreset]),
            readerFontSizeSp = (p[Keys.readerFontSizeSp] ?: 17).coerceIn(14, 24),
            lineSpacingPreset = LineSpacingPreset.fromName(p[Keys.lineSpacingPreset]),
            showIpa = p[Keys.showIpa] ?: true,
            challengeMode = p[Keys.challengeMode] ?: false,
            dailyGoalMinutes = p[Keys.dailyGoalMinutes] ?: 15,
            reminderEnabled = p[Keys.reminderEnabled] ?: false,
            reminderHour = p[Keys.reminderHour] ?: 20,
            reminderMinute = p[Keys.reminderMinute] ?: 0,
            autoAdvanceQuiz = p[Keys.autoAdvanceQuiz] ?: true,
            voiceName = p[Keys.voiceName].orEmpty(),
            voicePersona = VoicePersona.fromId(p[Keys.voicePersona]),
            speechSpeed = (p[Keys.speechSpeed] ?: 1.0f).coerceIn(0.70f, 1.30f),
            autoPlayAudio = p[Keys.autoPlayAudio] ?: false,
            recognitionDialect = SpeechAccent.fromCode(p[Keys.recognitionDialect] ?: "US"),
            sfxEnabled = p[Keys.sfxEnabled] ?: true,
            wifiOnlySync = p[Keys.wifiOnlySync] ?: false,
            lastSyncTimestampMs = p[Keys.lastSyncTimestampMs] ?: 0L,
            instinctMode = InstinctMode.fromId(p[Keys.instinctMode]),
            instinctDirectUrl = p[Keys.instinctDirectUrl] ?: "https://t.me/",
            instinctEndpointUrl = p[Keys.instinctEndpointUrl].orEmpty(),
            instinctApiKey = p[Keys.instinctApiKey].orEmpty(),
            geminiApiKey = p[Keys.geminiApiKey].orEmpty(),
            telegramBotToken = p[Keys.telegramBotToken].orEmpty(),
            telegramChatId = p[Keys.telegramChatId].orEmpty(),
            notificationEmail = p[Keys.notificationEmail].orEmpty(),
            notifyDbUpdates = p[Keys.notifyDbUpdates] ?: true,
            periodicStudyReportEnabled = p[Keys.periodicStudyReportEnabled] ?: false,
            checkAppVersionOnLaunch = p[Keys.checkAppVersionOnLaunch] ?: true,
            activityHeatmap = parseIntMap(p[Keys.activityHeatmapJson]),
            mistakeCounts = parseIntMap(p[Keys.mistakeCountsJson]),
            wordBlitzHighScore = p[Keys.wordBlitzHighScore] ?: 0,
            completedDialoguesCount = p[Keys.completedDialoguesCount] ?: 0,
            preferredImmersionMood = p[Keys.preferredImmersionMood] ?: "daily_dialogue",
            studyNotes = parseStringMap(p[Keys.studyNotesJson]),
            bookProgress = parseIntMap(p[Keys.bookProgressJson]),
            shapeTheme = AppShapeTheme.fromId(p[Keys.shapeTheme]),
            fluentThemeStyleId = p[Keys.fluentThemeStyleId].orEmpty(),
            paperTexture = ReaderPaperTexture.fromId(p[Keys.paperTexture]),
            launcherIcon = LauncherIconOption.fromId(p[Keys.launcherIcon]),
            silentMode = p[Keys.silentMode] ?: false,
            continuousListeningMode = p[Keys.continuousListeningMode] ?: false,
            isGuestMode = p[Keys.isGuestMode] ?: false,
            hasCompletedOnboarding = p[Keys.hasCompletedOnboarding] ?: false,
            onboardingGoal = p[Keys.onboardingGoal] ?: "General Fluency",
            lastCurriculumSyncMs = p[Keys.lastCurriculumSyncMs] ?: 0L,
            localCurriculumVersion = p[Keys.localCurriculumVersion] ?: 0,
            guestXp = p[Keys.guestXp] ?: 0L,
            guestStreakDays = p[Keys.guestStreakDays] ?: 1L,
            guestLevel = p[Keys.guestLevel] ?: "B1",
            guestAccent = p[Keys.guestAccent] ?: "US",
            guestCompletedLessonIds = parseStringList(p[Keys.guestLessonsJson]),
            guestMasteredWordIds = parseStringList(p[Keys.guestWordsJson])
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.fluentPathSettingsStore.edit { p ->
            val current = AppSettings(
                appLanguage = AppLanguageOption.fromTag(p[Keys.appLanguage]),
                themeMode = ThemeMode.fromName(p[Keys.themeMode]),
                appTheme = AppThemeOption.fromId(p[Keys.appTheme]),
                arabicFont = ArabicFontOption.fromId(p[Keys.arabicFont]),
                englishFont = EnglishFontOption.fromId(p[Keys.englishFont]),
                fluentFontChoiceId = p[Keys.fluentFontChoiceId].orEmpty(),
                fontSizePreset = FontSizePreset.fromName(p[Keys.fontSizePreset]),
                readerFontSizeSp = (p[Keys.readerFontSizeSp] ?: 17).coerceIn(14, 24),
                lineSpacingPreset = LineSpacingPreset.fromName(p[Keys.lineSpacingPreset]),
                showIpa = p[Keys.showIpa] ?: true,
                challengeMode = p[Keys.challengeMode] ?: false,
                dailyGoalMinutes = p[Keys.dailyGoalMinutes] ?: 15,
                reminderEnabled = p[Keys.reminderEnabled] ?: false,
                reminderHour = p[Keys.reminderHour] ?: 20,
                reminderMinute = p[Keys.reminderMinute] ?: 0,
                autoAdvanceQuiz = p[Keys.autoAdvanceQuiz] ?: true,
                voiceName = p[Keys.voiceName].orEmpty(),
                voicePersona = VoicePersona.fromId(p[Keys.voicePersona]),
                speechSpeed = (p[Keys.speechSpeed] ?: 1.0f).coerceIn(0.70f, 1.30f),
                autoPlayAudio = p[Keys.autoPlayAudio] ?: false,
                recognitionDialect = SpeechAccent.fromCode(p[Keys.recognitionDialect] ?: "US"),
                sfxEnabled = p[Keys.sfxEnabled] ?: true,
                wifiOnlySync = p[Keys.wifiOnlySync] ?: false,
                lastSyncTimestampMs = p[Keys.lastSyncTimestampMs] ?: 0L,
                instinctMode = InstinctMode.fromId(p[Keys.instinctMode]),
                instinctDirectUrl = p[Keys.instinctDirectUrl] ?: "https://t.me/",
                instinctEndpointUrl = p[Keys.instinctEndpointUrl].orEmpty(),
                instinctApiKey = p[Keys.instinctApiKey].orEmpty(),
                geminiApiKey = p[Keys.geminiApiKey].orEmpty(),
                telegramBotToken = p[Keys.telegramBotToken].orEmpty(),
                telegramChatId = p[Keys.telegramChatId].orEmpty(),
                notificationEmail = p[Keys.notificationEmail].orEmpty(),
                notifyDbUpdates = p[Keys.notifyDbUpdates] ?: true,
                periodicStudyReportEnabled = p[Keys.periodicStudyReportEnabled] ?: false,
                checkAppVersionOnLaunch = p[Keys.checkAppVersionOnLaunch] ?: true,
                activityHeatmap = parseIntMap(p[Keys.activityHeatmapJson]),
                mistakeCounts = parseIntMap(p[Keys.mistakeCountsJson]),
                wordBlitzHighScore = p[Keys.wordBlitzHighScore] ?: 0,
                completedDialoguesCount = p[Keys.completedDialoguesCount] ?: 0,
                preferredImmersionMood = p[Keys.preferredImmersionMood] ?: "daily_dialogue",
                studyNotes = parseStringMap(p[Keys.studyNotesJson]),
                bookProgress = parseIntMap(p[Keys.bookProgressJson]),
                shapeTheme = AppShapeTheme.fromId(p[Keys.shapeTheme]),
                fluentThemeStyleId = p[Keys.fluentThemeStyleId].orEmpty(),
                paperTexture = ReaderPaperTexture.fromId(p[Keys.paperTexture]),
                launcherIcon = LauncherIconOption.fromId(p[Keys.launcherIcon]),
                silentMode = p[Keys.silentMode] ?: false,
                continuousListeningMode = p[Keys.continuousListeningMode] ?: false,
                isGuestMode = p[Keys.isGuestMode] ?: false,
                hasCompletedOnboarding = p[Keys.hasCompletedOnboarding] ?: false,
                onboardingGoal = p[Keys.onboardingGoal] ?: "General Fluency",
                lastCurriculumSyncMs = p[Keys.lastCurriculumSyncMs] ?: 0L,
                localCurriculumVersion = p[Keys.localCurriculumVersion] ?: 0,
                guestXp = p[Keys.guestXp] ?: 0L,
                guestStreakDays = p[Keys.guestStreakDays] ?: 1L,
                guestLevel = p[Keys.guestLevel] ?: "B1",
                guestAccent = p[Keys.guestAccent] ?: "US",
                guestCompletedLessonIds = parseStringList(p[Keys.guestLessonsJson]),
                guestMasteredWordIds = parseStringList(p[Keys.guestWordsJson])
            )
            val next = transform(current)
            p[Keys.appLanguage] = next.appLanguage.tag
            p[Keys.themeMode] = next.themeMode.name
            p[Keys.appTheme] = next.appTheme.id
            p[Keys.arabicFont] = next.arabicFont.id
            p[Keys.englishFont] = next.englishFont.id
            p[Keys.fluentFontChoiceId] = next.fluentFontChoiceId
            p[Keys.fontSizePreset] = next.fontSizePreset.name
            p[Keys.readerFontSizeSp] = next.readerFontSizeSp.coerceIn(14, 24)
            p[Keys.lineSpacingPreset] = next.lineSpacingPreset.name
            p[Keys.showIpa] = next.showIpa
            p[Keys.challengeMode] = next.challengeMode
            p[Keys.dailyGoalMinutes] = next.dailyGoalMinutes
            p[Keys.reminderEnabled] = next.reminderEnabled
            p[Keys.reminderHour] = next.reminderHour
            p[Keys.reminderMinute] = next.reminderMinute
            p[Keys.autoAdvanceQuiz] = next.autoAdvanceQuiz
            p[Keys.voiceName] = next.voiceName
            p[Keys.voicePersona] = next.voicePersona.id
            p[Keys.speechSpeed] = next.speechSpeed
            p[Keys.autoPlayAudio] = next.autoPlayAudio
            p[Keys.recognitionDialect] = next.recognitionDialect.code
            p[Keys.sfxEnabled] = next.sfxEnabled
            p[Keys.wifiOnlySync] = next.wifiOnlySync
            p[Keys.lastSyncTimestampMs] = next.lastSyncTimestampMs
            p[Keys.instinctMode] = next.instinctMode.id
            p[Keys.instinctDirectUrl] = next.instinctDirectUrl
            p[Keys.instinctEndpointUrl] = next.instinctEndpointUrl
            p[Keys.instinctApiKey] = next.instinctApiKey
            p[Keys.geminiApiKey] = next.geminiApiKey
            p[Keys.telegramBotToken] = next.telegramBotToken
            p[Keys.telegramChatId] = next.telegramChatId
            p[Keys.notificationEmail] = next.notificationEmail
            p[Keys.notifyDbUpdates] = next.notifyDbUpdates
            p[Keys.periodicStudyReportEnabled] = next.periodicStudyReportEnabled
            p[Keys.checkAppVersionOnLaunch] = next.checkAppVersionOnLaunch
            p[Keys.activityHeatmapJson] = encodeIntMap(next.activityHeatmap)
            p[Keys.mistakeCountsJson] = encodeIntMap(next.mistakeCounts)
            p[Keys.wordBlitzHighScore] = next.wordBlitzHighScore
            p[Keys.completedDialoguesCount] = next.completedDialoguesCount
            p[Keys.preferredImmersionMood] = next.preferredImmersionMood
            p[Keys.studyNotesJson] = encodeStringMap(next.studyNotes)
            p[Keys.bookProgressJson] = encodeIntMap(next.bookProgress)
            p[Keys.shapeTheme] = next.shapeTheme.id
            p[Keys.fluentThemeStyleId] = next.fluentThemeStyleId
            p[Keys.paperTexture] = next.paperTexture.id
            p[Keys.launcherIcon] = next.launcherIcon.id
            p[Keys.silentMode] = next.silentMode
            p[Keys.continuousListeningMode] = next.continuousListeningMode
            p[Keys.isGuestMode] = next.isGuestMode
            p[Keys.hasCompletedOnboarding] = next.hasCompletedOnboarding
            p[Keys.onboardingGoal] = next.onboardingGoal
            p[Keys.lastCurriculumSyncMs] = next.lastCurriculumSyncMs
            p[Keys.localCurriculumVersion] = next.localCurriculumVersion
            p[Keys.guestXp] = next.guestXp
            p[Keys.guestStreakDays] = next.guestStreakDays
            p[Keys.guestLevel] = next.guestLevel
            p[Keys.guestAccent] = next.guestAccent
            p[Keys.guestLessonsJson] = JSONArray(next.guestCompletedLessonIds).toString()
            p[Keys.guestWordsJson] = JSONArray(next.guestMasteredWordIds).toString()
        }
    }

    suspend fun recordDailyActivity(units: Int = 1) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        update { s ->
            val nextMap = s.activityHeatmap.toMutableMap()
            nextMap[today] = (nextMap[today] ?: 0) + units
            s.copy(activityHeatmap = nextMap)
        }
    }

    suspend fun logMistake(category: MistakeCategory) {
        update { s ->
            val nextMap = s.mistakeCounts.toMutableMap()
            nextMap[category.key] = (nextMap[category.key] ?: 0) + 1
            s.copy(mistakeCounts = nextMap)
        }
    }

    suspend fun saveStudyNote(key: String, note: String) {
        update { s ->
            val nextMap = s.studyNotes.toMutableMap()
            if (note.isBlank()) nextMap.remove(key) else nextMap[key] = note.trim()
            s.copy(studyNotes = nextMap)
        }
    }

    suspend fun saveBookChapterProgress(bookId: String, chapterIndex: Int) {
        update { s ->
            val nextMap = s.bookProgress.toMutableMap()
            nextMap[bookId] = chapterIndex
            s.copy(bookProgress = nextMap)
        }
    }

    suspend fun updateWordBlitzHighScore(score: Int) {
        update { s ->
            if (score > s.wordBlitzHighScore) s.copy(wordBlitzHighScore = score) else s
        }
    }

    suspend fun getLocalCurriculumVersion(): Int {
        return context.fluentPathSettingsStore.data.first()[Keys.localCurriculumVersion] ?: 0
    }

    suspend fun setLocalCurriculumVersion(version: Int) {
        context.fluentPathSettingsStore.edit { p ->
            p[Keys.localCurriculumVersion] = version
        }
    }

    private fun parseIntMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, Int>()
            obj.keys().forEach { k -> map[k] = obj.optInt(k, 0) }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeIntMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun parseStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            obj.keys().forEach { k -> map[k] = obj.optString(k, "") }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
