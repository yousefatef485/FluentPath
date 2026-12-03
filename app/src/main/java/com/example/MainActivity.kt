package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.SoundHapticsManager
import com.example.audio.VoiceRecognizerController
import com.example.data.AppLanguageOption
import com.example.data.CefrLevel
import com.example.data.CustomAiFeatureRow
import com.example.data.ImmersionMood
import com.example.data.SpeechAccent
import com.example.data.ThemeMode
import com.example.data.room.SpacedRepetitionEntity
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.configureAppCheck
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.safeAuthStateFlow
import com.example.firebase.safeFirebaseAuth
import com.example.firebase.signOutUser
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.FahhemniBottomSheet
import com.example.ui.screens.AiFeatureStudioScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.BookReaderScreen
import com.example.ui.screens.CodeAssistantScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.screens.CameraTranslatorScreen
import com.example.ui.screens.CloudAdminScreen
import com.example.ui.screens.CustomAiFeatureRunnerScreen
import com.example.ui.screens.DailyImmersionScreen
import com.example.ui.screens.DocumentTranslatorScreen
import com.example.ui.screens.GeoPathScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.LibraryToolsScreen
import com.example.ui.screens.MineralsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OpenBookTarget
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartRequestScreen
import com.example.ui.screens.SpecialtyPacksScreen
import com.example.ui.screens.ThemeAndIconStudioScreen
import com.example.ui.theme.AppShapeThemeEngine
import com.example.ui.theme.AppThemedBackground
import com.example.ui.theme.FluentFontChoice
import com.example.ui.theme.FluentPathTheme
import com.example.ui.theme.FluentThemeStyle
import com.example.ui.theme.LocalFluentTypographyConfig
import com.example.util.ErrorBoundary
import com.example.util.GlobalErrorHandler
import com.example.viewmodel.FluentPathViewModel
import com.example.workers.WorkScheduler
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase safely inside runCatching before App Check, Compose UI, or ViewModels.
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val initialFahhemniQuery = intent?.getStringExtra(ProcessTextLookupActivity.EXTRA_FAHHEMNI_QUERY)
        val initialNavTarget = intent?.getStringExtra("EXTRA_NAV_TARGET")

        setContent {
            val vm: FluentPathViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val recoverableError by GlobalErrorHandler.lastRecoverableError.collectAsStateWithLifecycle()

            LaunchedEffect(settings.wifiOnlySync) {
                WorkScheduler.schedulePlaylistSync(applicationContext, settings.wifiOnlySync)
                WorkScheduler.scheduleDueSrsReminder(applicationContext)
            }

            FluentPathTheme(settings = settings) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ErrorBoundary(
                        errorMessage = recoverableError,
                        onRetry = { GlobalErrorHandler.clearError() }
                    ) {
                        AppThemedBackground(
                            shapeTheme = settings.shapeTheme,
                            fluentStyle = FluentThemeStyle.fromKey(settings.fluentThemeStyleId)
                        ) {
                            FluentPathAppRoot(
                                viewModel = vm,
                                initialFahhemniQuery = initialFahhemniQuery,
                                initialNavTarget = initialNavTarget
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    LEARN("learn", R.string.nav_learn, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    PRACTICE("practice", R.string.nav_practice, Icons.Rounded.Explore, Icons.Outlined.Explore),
    AI_STUDIO("ai_studio", R.string.nav_ai_studio, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    LIBRARY("library", R.string.nav_bookmarks, Icons.Rounded.LocalLibrary, Icons.Outlined.LocalLibrary),
    PROFILE("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person),
    CODE_ASSISTANT("code_assistant", R.string.code_assistant, Icons.Rounded.Code, Icons.Outlined.Code)
}

private sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data object Settings : ActiveOverlay
    data object AiTutor : ActiveOverlay
    data object Minerals : ActiveOverlay
    data object GeoPath : ActiveOverlay
    data object FeatureStudio : ActiveOverlay
    data object ThemeStudio : ActiveOverlay
    data object SmartRequest : ActiveOverlay
    data object CameraTranslator : ActiveOverlay
    data object DocumentTranslator : ActiveOverlay
    data object SpecialtyPacks : ActiveOverlay
    data object CloudAdmin : ActiveOverlay
    data class DailyImmersion(val mood: ImmersionMood) : ActiveOverlay
    data class FeatureRunner(val feature: CustomAiFeatureRow) : ActiveOverlay
    data class BookReader(val target: OpenBookTarget) : ActiveOverlay
}

@Composable
private fun FluentPathAppRoot(
    viewModel: FluentPathViewModel,
    initialFahhemniQuery: String?,
    initialNavTarget: String?
) {
    val initialAuthUser = remember { runCatching { safeFirebaseAuth()?.currentUser }.getOrNull() }
    val currentUser by remember { safeAuthStateFlow() }
        .collectAsStateWithLifecycle(initialValue = initialAuthUser)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dueSrsCount by viewModel.dueSrsCount.collectAsStateWithLifecycle()
    val miniLessons by viewModel.miniLessons.collectAsStateWithLifecycle()
    val savedAiCreations by viewModel.savedAiCreations.collectAsStateWithLifecycle()
    val recentStats by viewModel.recentStudyStats.collectAsStateWithLifecycle()
    val todayDateKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayListeningMinutes = remember(recentStats, todayDateKey) {
        recentStats.firstOrNull { it.dateKey == todayDateKey }?.listeningMinutes ?: 0
    }
    val remoteFlags by viewModel.remoteFeatureFlags.collectAsStateWithLifecycle()
    val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()
    val cachedGeoRocks by viewModel.cachedGeoRocks.collectAsStateWithLifecycle()
    val roomBooks by viewModel.roomBooks.collectAsStateWithLifecycle()
    val cachedGlobalCatalog by viewModel.cachedGlobalCatalog.collectAsStateWithLifecycle()
    val isArUi = LocalFluentTypographyConfig.current.isArabicUi

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val soundHaptics = remember { SoundHapticsManager() }
    val smartVoiceRecognizer = remember { VoiceRecognizerController(context) }
    DisposableEffect(Unit) {
        onDispose {
            soundHaptics.release()
            smartVoiceRecognizer.stopListening()
        }
    }

    LaunchedEffect(currentUser?.uid) {
        val u = currentUser
        if (u != null) viewModel.onAuthenticatedUser(u)
    }

    LaunchedEffect(initialFahhemniQuery, currentUser?.uid, settings.isGuestMode) {
        if (!initialFahhemniQuery.isNullOrBlank() && (currentUser != null || settings.isGuestMode)) {
            viewModel.openFahhemni(initialFahhemniQuery)
        }
    }

    val user = currentUser
    if (user == null && !settings.isGuestMode) {
        var autoChecking by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    autoChecking = false
                    viewModel.setAuthLoading(false)
                },
                onUnauthenticated = {
                    autoChecking = false
                },
                scope = scope
            )
        }
        WelcomeScreen(
            onGuestContinue = {
                viewModel.enterGuestMode()
            },
            onGoogleSignInClick = {
                viewModel.setAuthLoading(true)
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        viewModel.setAuthLoading(false)
                    },
                    onAuthError = { msg ->
                        viewModel.setAuthError(msg)
                    },
                    scope = scope
                )
            },
            onToggleLanguage = {
                val next = if (isArUi) AppLanguageOption.ENGLISH else AppLanguageOption.ARABIC
                viewModel.updateSettings { it.copy(appLanguage = next) }
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(next.tag))
            },
            isGoogleLoading = uiState.authLoading,
            isCheckingSession = autoChecking,
            errorMessage = uiState.authError
        )
        return
    }

    if (!settings.hasCompletedOnboarding && !settings.isGuestMode) {
        OnboardingScreen(onFinishOnboarding = viewModel::completeOnboarding)
        return
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var activeOverlay by remember { mutableStateOf<ActiveOverlay>(ActiveOverlay.None) }
    var handledDeepLink by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialNavTarget, uiState.grammarBook, uiState.storyBook) {
        if (!handledDeepLink && !initialNavTarget.isNullOrBlank()) {
            when (initialNavTarget) {
                "camera" -> {
                    activeOverlay = ActiveOverlay.CameraTranslator
                    handledDeepLink = true
                }
                "reader" -> {
                    val book = uiState.storyBook?.let { OpenBookTarget.Stories(it) }
                        ?: uiState.grammarBook?.let { OpenBookTarget.Grammar(it) }
                    if (book != null) {
                        activeOverlay = ActiveOverlay.BookReader(book)
                        handledDeepLink = true
                    }
                }
            }
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // Smart Studio voice dictation state
    var smartListening by remember { mutableStateOf(false) }
    var smartVoiceTranscript by remember { mutableStateOf("") }
    fun beginSmartVoiceDictation() {
        smartVoiceRecognizer.startListening(
            accent = settings.recognitionDialect,
            onPartialResult = { smartVoiceTranscript = it },
            onFinalResult = { smartVoiceTranscript = it },
            onError = { viewModel.showToast(it) },
            onListeningChanged = { smartListening = it }
        )
    }
    val smartMicPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginSmartVoiceDictation() else viewModel.showToast("مطلوب إذن الميكروفون للإملاء الصوتي")
    }

    fun toggleAppLanguage() {
        val next = if (isArUi) AppLanguageOption.ENGLISH else AppLanguageOption.ARABIC
        viewModel.updateSettings { it.copy(appLanguage = next) }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(next.tag))
    }

    fun performSignOut() {
        viewModel.ttsController.stop()
        signOutUser(credentialManager = credentialManager, scope = scope)
        viewModel.updateSettings { it.copy(isGuestMode = false) }
        viewModel.signOut()
    }

    val showBottomChrome = activeOverlay == ActiveOverlay.None

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomChrome && !useNavRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Maintenance / Remote Config notice or OTA Release Update Banner
                if (remoteFlags.bannerAnnouncementAr.isNotBlank()) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = remoteFlags.bannerAnnouncementAr,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                uiState.releaseUpdate?.let { rel ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🚀 تحديث جديد v${rel.latestVersionName} متاح الآن!",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (rel.downloadUrl.isNotBlank()) {
                                TextButton(onClick = { viewModel.openReleaseDialogFromBanner(rel) }) {
                                    Text("تحديث وتثبيت")
                                }
                            }
                            TextButton(onClick = viewModel::dismissReleaseBanner) {
                                Text(stringResource(R.string.close))
                            }
                        }
                    }
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (showBottomChrome && useNavRail) {
                        NavigationRail {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (val overlay = activeOverlay) {
                            ActiveOverlay.Settings -> SettingsScreen(
                                settings = settings,
                                progress = uiState.progress,
                                userEmail = user?.email ?: "وضع الضيف (محلي)",
                                offlineStats = uiState.offlineStats,
                                availableVoices = uiState.availableVoices,
                                onBack = { activeOverlay = ActiveOverlay.None },
                                onUpdateSettings = viewModel::updateSettings,
                                onSelectLevel = viewModel::selectLevel,
                                onSelectAccent = viewModel::selectAccent,
                                onPreviewVoice = viewModel::previewCurrentVoice,
                                onOpenFeatureStudio = { activeOverlay = ActiveOverlay.FeatureStudio },
                                onOpenThemeStudio = { activeOverlay = ActiveOverlay.ThemeStudio },
                                onSelectLauncherIcon = viewModel::selectLauncherIcon,
                                onCheckUpdates = viewModel::checkAppUpdatesNow,
                                isCheckingUpdates = uiState.isCheckingUpdates,
                                updateStatusMessage = uiState.updateStatusMessage,
                                onOpenCloudAdmin = { activeOverlay = ActiveOverlay.CloudAdmin },
                                onSyncNow = viewModel::syncNow,
                                onExportProgressJson = viewModel::exportProgressJson,
                                onSendTelegramBackupNow = viewModel::sendTelegramBackupNow,
                                onResetProgress = viewModel::resetLearningProgress,
                                onSignOut = ::performSignOut
                            )

                            ActiveOverlay.ThemeStudio -> ThemeAndIconStudioScreen(
                                settings = settings,
                                onSelectShapeTheme = { shape ->
                                    viewModel.updateSettings { it.copy(shapeTheme = shape, fluentThemeStyleId = "") }
                                },
                                onSelectFluentStyle = { style ->
                                    viewModel.selectFluentThemeStyle(style)
                                },
                                onSelectFontChoice = { choice: FluentFontChoice ->
                                    viewModel.updateSettings {
                                        it.copy(
                                            fluentFontChoiceId = choice.name,
                                            arabicFont = choice.arabicOption,
                                            englishFont = choice.englishOption
                                        )
                                    }
                                },
                                onSelectLauncherIcon = viewModel::selectLauncherIcon,
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            ActiveOverlay.SmartRequest -> SmartRequestScreen(
                                savedCreations = savedAiCreations,
                                isListeningVoice = smartListening,
                                silentMode = settings.silentMode,
                                voiceTranscriptHint = smartVoiceTranscript,
                                hasEffectiveApiKey = viewModel.resolveEffectiveGeminiApiKey(settings.geminiApiKey).isNotBlank(),
                                savedUserApiKey = settings.geminiApiKey,
                                onSaveApiKey = viewModel::saveUserGeminiApiKey,
                                onStartVoiceDictation = {
                                    if (smartListening) {
                                        smartVoiceRecognizer.stopListening()
                                        smartListening = false
                                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                        beginSmartVoiceDictation()
                                    } else {
                                        smartMicPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                onExecutePrompt = viewModel::executeSmartStudioPrompt,
                                onSpeak = { text -> viewModel.speak(text) },
                                onSaveFlashcardsToSrs = viewModel::saveSmartFlashcardsToSrs,
                                onOpenAudioStory = { title, titleAr, bodyEn, bodyAr ->
                                    activeOverlay = ActiveOverlay.BookReader(
                                        OpenBookTarget.AudioStory(title, titleAr, bodyEn, bodyAr)
                                    )
                                },
                                onStartRoleplay = { title, _, starter ->
                                    viewModel.selectRoleplayScenario(title)
                                    if (starter.isNotBlank()) viewModel.sendRoleplayMessage(starter)
                                    activeOverlay = ActiveOverlay.None
                                    currentTab = AppTab.AI_STUDIO
                                },
                                onToggleSavedPlanStep = viewModel::toggleSavedPlanStep,
                                onDeleteCreation = viewModel::deleteSavedAiCreation,
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            ActiveOverlay.CameraTranslator -> CameraTranslatorScreen(
                                translationEngine = viewModel.translationEngine,
                                onSpeak = { text -> viewModel.speak(text) },
                                onSavedToSrs = { word ->
                                    viewModel.showToast("✅ تمت إضافة «$word» للمراجعة السياقية التلقائية")
                                },
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            ActiveOverlay.DocumentTranslator -> DocumentTranslatorScreen(
                                translationEngine = viewModel.translationEngine,
                                onOpenInAudioReader = { title, bodyEn, bodyAr ->
                                    activeOverlay = ActiveOverlay.BookReader(
                                        OpenBookTarget.AudioStory(title, title, bodyEn, bodyAr)
                                    )
                                },
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            ActiveOverlay.AiTutor -> AiTutorScreen(
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            ActiveOverlay.Minerals -> MineralsScreen(
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            ActiveOverlay.SpecialtyPacks -> SpecialtyPacksScreen(
                                syncManager = viewModel.curriculumSyncManager,
                                onBack = { activeOverlay = ActiveOverlay.None },
                                onPackStatusChanged = { msg -> viewModel.showToast(msg) }
                            )

                            ActiveOverlay.CloudAdmin -> CloudAdminScreen(
                                onBack = { activeOverlay = ActiveOverlay.Settings }
                            )

                            ActiveOverlay.GeoPath -> GeoPathScreen(
                                minerals = uiState.geoMinerals,
                                geoTerms = uiState.geoTerms,
                                rocks = uiState.geoRocks,
                                analyticalKb = uiState.geoAnalyticalKb,
                                geoAiResult = uiState.geoAiResult,
                                geoAiAddedTermsCount = uiState.geoAiAddedTermsCount,
                                geoAiLoading = uiState.geoAiLoading,
                                geoAiError = uiState.geoAiError,
                                geoFollowUpAnswer = uiState.geoFollowUpAnswer,
                                isOnline = uiState.isOnline,
                                onBack = { activeOverlay = ActiveOverlay.None },
                                onFilterMinerals = viewModel::filterGeoMinerals,
                                onFilterTerms = viewModel::filterGeoTerms,
                                onFilterRocks = viewModel::filterGeoRocks,
                                onSearchKb = viewModel::searchGeoAnalyticalKb,
                                onAnalyzeGeoscience = viewModel::analyzeGeoscience,
                                onAskFollowUp = viewModel::askGeoFollowUp,
                                onSpeak = { text, acc -> viewModel.speak(text, acc) },
                                onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx, isGeoscience = true) },
                                onAwardGeoXp = { xp -> viewModel.awardPracticeXp(xp, 2) },
                                cachedGeoRocks = cachedGeoRocks,
                                onSyncMacrostratRocks = viewModel::syncMacrostratRocks
                            )

                            ActiveOverlay.FeatureStudio -> AiFeatureStudioScreen(
                                features = uiState.customFeatures,
                                generating = uiState.featureGenerating,
                                error = uiState.featureError,
                                isOnline = uiState.isOnline,
                                onBack = { activeOverlay = ActiveOverlay.None },
                                onGenerateOrRefine = viewModel::generateOrRefineCustomFeature,
                                onRunFeature = { feat -> activeOverlay = ActiveOverlay.FeatureRunner(feat) },
                                onTogglePin = viewModel::togglePinCustomFeature,
                                onDuplicate = viewModel::duplicateCustomFeature,
                                onDelete = viewModel::deleteCustomFeature
                            )

                            is ActiveOverlay.FeatureRunner -> CustomAiFeatureRunnerScreen(
                                feature = overlay.feature,
                                offlineDb = viewModel.offlineDb,
                                onBack = { activeOverlay = ActiveOverlay.FeatureStudio },
                                onSpeak = { text, acc -> viewModel.speak(text, acc) },
                                onSaveWord = viewModel::toggleBookmark,
                                onAddXp = { xp -> viewModel.awardPracticeXp(xp, 1) },
                                onOpenFahhemni = { topic -> viewModel.openFahhemni(topic) }
                            )

                            is ActiveOverlay.BookReader -> BookReaderScreen(
                                target = overlay.target,
                                settings = settings,
                                accent = SpeechAccent.fromCode(uiState.progress.accent),
                                bookmarks = uiState.bookmarks,
                                audioManager = viewModel.audioSpeechManager,
                                onBack = { activeOverlay = ActiveOverlay.None },
                                onUpdateSettings = viewModel::updateSettings,
                                onSaveChapterProgress = viewModel::saveBookChapterProgress,
                                onSpeak = { text -> viewModel.speak(text) },
                                onLookupWordOffline = viewModel::lookupWordOffline,
                                onTranslateSentence = viewModel::translateSentenceContextual,
                                onSummarizeChapterArabic = viewModel::summarizeChapterArabic,
                                onGenerateChapterQuiz = viewModel::generateChapterQuiz,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onSaveNote = viewModel::saveStudyNote,
                                onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx) },
                                onRecordPageRead = viewModel::recordPageRead,
                                onLookupGlobalWord = viewModel::lookupGlobalWord,
                                onLookupWikipedia = viewModel::lookupWikipediaSummary
                            )

                            is ActiveOverlay.DailyImmersion -> DailyImmersionScreen(
                                initialMood = overlay.mood,
                                settings = settings,
                                onLoadSession = viewModel::loadDailyImmersionSession,
                                onSendChatTurn = viewModel::sendImmersionChatTurn,
                                onLookupWordOffline = viewModel::lookupWordOffline,
                                onRecordContextWordSilently = viewModel::recordContextWordSilently,
                                onSpeak = { text, rate, onDone ->
                                    viewModel.ttsController.speak(
                                        text = text,
                                        accent = SpeechAccent.fromCode(uiState.progress.accent),
                                        speechRate = rate,
                                        preferredVoiceName = settings.voiceName,
                                        persona = settings.voicePersona,
                                        onDone = onDone
                                    )
                                },
                                onStopSpeech = { viewModel.ttsController.stop() },
                                onCompleteSession = viewModel::completeDailyImmersionSession,
                                onBack = { activeOverlay = ActiveOverlay.None },
                                onLookupGlobalWord = viewModel::lookupGlobalWord,
                                onLookupWikipedia = viewModel::lookupWikipediaSummary
                            )

                            ActiveOverlay.None -> when (currentTab) {
                                AppTab.HOME -> HomeScreen(
                                    onOpenAiTutor = { activeOverlay = ActiveOverlay.AiTutor },
                                    onOpenDictionary = { currentTab = AppTab.LIBRARY },
                                    onOpenGeology = { activeOverlay = ActiveOverlay.Minerals },
                                    onOpenTranslator = { activeOverlay = ActiveOverlay.CameraTranslator }
                                )

                                AppTab.LEARN -> LearnScreen(
                                    progress = uiState.progress,
                                    settings = settings,
                                    pinnedFeatures = uiState.customFeatures.filter { it.isPinned },
                                    miniLessons = miniLessons,
                                    todayListeningMinutes = todayListeningMinutes,
                                    soundHaptics = soundHaptics,
                                    onSelectLevel = viewModel::selectLevel,
                                    onToggleAccent = viewModel::toggleAccent,
                                    onToggleLanguage = ::toggleAppLanguage,
                                    onOpenSettings = { activeOverlay = ActiveOverlay.Settings },
                                    onStartDailyImmersion = { mood ->
                                        activeOverlay = ActiveOverlay.DailyImmersion(mood)
                                    },
                                    onOpenAudioLibrary = { currentTab = AppTab.LIBRARY },
                                    onOpenTranslator = { activeOverlay = ActiveOverlay.DocumentTranslator },
                                    onOpenGeoPath = { activeOverlay = ActiveOverlay.GeoPath },
                                    onOpenFeatureStudio = { activeOverlay = ActiveOverlay.FeatureStudio },
                                    onOpenSmartRequest = { activeOverlay = ActiveOverlay.SmartRequest },
                                    onOpenSpecialtyPacks = { activeOverlay = ActiveOverlay.SpecialtyPacks },
                                    onGenerateMiniLesson = viewModel::generateErrorBasedMiniLessonNow,
                                    onRunFeature = { feat -> activeOverlay = ActiveOverlay.FeatureRunner(feat) },
                                    onSpeak = { text -> viewModel.speak(text) },
                                    onCompleteLesson = viewModel::completeLesson,
                                    onAwardDailyChallengeXp = { xp -> viewModel.awardPracticeXp(xp, 3) },
                                    onLogMistake = viewModel::logMistake,
                                    onSaveStudyNote = viewModel::saveStudyNote,
                                    onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx) }
                                )

                                AppTab.PRACTICE -> PracticeScreen(
                                    progress = uiState.progress,
                                    settings = settings,
                                    bookmarks = uiState.bookmarks,
                                    onSpeak = { text -> viewModel.speak(text) },
                                    onSpeakWithRate = { text, rate ->
                                        viewModel.ttsController.speak(
                                            text = text,
                                            accent = SpeechAccent.fromCode(uiState.progress.accent),
                                            speechRate = rate,
                                            preferredVoiceName = settings.voiceName,
                                            persona = settings.voicePersona
                                        )
                                    },
                                    onStartDailyImmersion = { mood ->
                                        activeOverlay = ActiveOverlay.DailyImmersion(mood)
                                    },
                                    onRecordContextWordSilently = viewModel::recordContextWordSilently,
                                    onRequestAiPronunciationTip = viewModel::requestPronunciationTip,
                                    onCompleteReading = viewModel::completeReading,
                                    onCompleteSpeaking = viewModel::completeSpeaking,
                                    onToggleBookmark = viewModel::toggleBookmark,
                                    onLookupWordOffline = viewModel::lookupWordOffline,
                                    onSelectVoicePersona = { persona ->
                                        viewModel.updateSettings { it.copy(voicePersona = persona, speechSpeed = persona.rate) }
                                    },
                                    onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx) },
                                    onLookupGlobalWord = viewModel::lookupGlobalWord,
                                    onLookupWikipedia = viewModel::lookupWikipediaSummary
                                )

                                AppTab.AI_STUDIO -> AiStudioScreen(
                                    level = CefrLevel.fromCode(uiState.progress.currentLevel),
                                    settings = settings,
                                    isOnline = uiState.isOnline,
                                    voiceScenario = uiState.voiceScenario,
                                    voiceTurns = uiState.voiceTurns,
                                    voiceLoading = uiState.voiceLoading,
                                    voiceError = uiState.voiceError,
                                    shadowingTarget = uiState.shadowingTargetSentence,
                                    onSelectVoiceScenario = viewModel::selectVoiceScenario,
                                    onSubmitVoiceUtterance = viewModel::submitVoiceUtterance,
                                    onStartShadowing = viewModel::startShadowingRetry,
                                    onCancelShadowing = viewModel::cancelShadowingMode,
                                    roleplayScenario = uiState.roleplayScenario,
                                    roleplayMessages = uiState.roleplayMessages,
                                    roleplayLoading = uiState.roleplayLoading,
                                    roleplayError = uiState.roleplayError,
                                    onSelectRoleplayScenario = viewModel::selectRoleplayScenario,
                                    onSendRoleplayMessage = viewModel::sendRoleplayMessage,
                                    writingLoading = uiState.writingLoading,
                                    writingError = uiState.writingError,
                                    latestWritingEval = uiState.latestWritingEvaluation,
                                    writingHistory = uiState.writingHistory,
                                    onEvaluateWriting = viewModel::evaluateWriting,
                                    onDeleteWriting = viewModel::deleteWritingEntry,
                                    onSpeak = { text -> viewModel.speak(text) },
                                    onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx) }
                                )

                                AppTab.LIBRARY -> LibraryToolsScreen(
                                    settings = settings,
                                    accentCode = uiState.progress.accent,
                                    bookmarks = uiState.bookmarks,
                                    dictWords = uiState.dictWords,
                                    dictVerbs = uiState.dictVerbs,
                                    dictIdioms = uiState.dictIdioms,
                                    dictHasMoreWords = uiState.dictHasMoreWords,
                                    grammarBook = uiState.grammarBook,
                                    storyBook = uiState.storyBook,
                                    importedBooks = uiState.importedBooks,
                                    bookImportProgress = uiState.bookImportProgress,
                                    syntaxSegments = uiState.syntaxSegments,
                                    syntaxLoading = uiState.syntaxLoading,
                                    youtubePlaylists = uiState.youtubePlaylists,
                                    selectedPlaylistVideos = uiState.selectedPlaylistVideos,
                                    youtubeSyncing = uiState.youtubeSyncing,
                                    youtubeStatusMessage = uiState.youtubeStatusMessage,
                                    soundHaptics = soundHaptics,
                                    onOpenBook = { target -> activeOverlay = ActiveOverlay.BookReader(target) },
                                    onImportBook = viewModel::importBookAndExtractVocab,
                                    onDeleteImportedBook = viewModel::deleteImportedBook,
                                    onSearchWords = viewModel::searchOfflineWords,
                                    onSearchVerbs = viewModel::searchOfflineVerbs,
                                    onSearchIdioms = viewModel::searchOfflineIdioms,
                                    onToggleBookmark = viewModel::toggleBookmark,
                                    onRemoveBookmark = viewModel::removeBookmark,
                                    onSpeak = { text -> viewModel.speak(text) },
                                    onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx) },
                                    onAnalyzeSyntax = viewModel::analyzeSentenceSyntax,
                                    onUpdateWordBlitzHighScore = viewModel::updateWordBlitzHighScore,
                                    onAwardLabXp = { xp -> viewModel.awardPracticeXp(xp, 1) },
                                    onLogMistake = viewModel::logMistake,
                                    onAddPlaylist = viewModel::addYouTubePlaylist,
                                    onSelectPlaylist = viewModel::loadPlaylistVideos,
                                    onSyncPlaylist = viewModel::syncYouTubePlaylistNow,
                                    onDeletePlaylist = viewModel::deleteYouTubePlaylist,
                                    onOpenCameraTranslator = { activeOverlay = ActiveOverlay.CameraTranslator },
                                    onOpenDocumentTranslator = { activeOverlay = ActiveOverlay.DocumentTranslator },
                                    onOpenSpecialtyPacks = { activeOverlay = ActiveOverlay.SpecialtyPacks },
                                    roomBooks = roomBooks,
                                    cachedGlobalCatalog = cachedGlobalCatalog,
                                    onSearchGlobalBooks = viewModel::searchGlobalBooks,
                                    onDownloadGlobalBook = viewModel::downloadGlobalBook
                                )

                                AppTab.PROFILE -> ProfileScreen(
                                    progress = uiState.progress,
                                    userEmail = user?.email ?: "وضع الضيف (محلي)",
                                    bookmarkCount = uiState.bookmarks.size,
                                    settings = settings,
                                    recentStats = recentStats,
                                    dueSrsCount = dueSrsCount,
                                    isCheckingUpdates = uiState.isCheckingUpdates,
                                    updateStatusMessage = uiState.updateStatusMessage,
                                    onCheckUpdates = viewModel::checkAppUpdatesNow,
                                    onOpenSettings = { activeOverlay = ActiveOverlay.Settings },
                                    onOpenFeatureStudio = { activeOverlay = ActiveOverlay.FeatureStudio },
                                    onAwardDrillXp = { xp -> viewModel.awardPracticeXp(xp, 2) },
                                    onSignOut = ::performSignOut
                                )

                                AppTab.CODE_ASSISTANT -> CodeAssistantScreen(
                                    onBack = { currentTab = AppTab.HOME }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    uiState.githubReleaseDialog?.let { release ->
        AppUpdateDialog(
            release = release,
            downloadState = updateDownloadState,
            onUpdateAndInstall = viewModel::startGitHubUpdateDownload,
            onOpenInstallPermissionSettings = viewModel::openInstallPermissionSettings,
            onRetryInstallFile = viewModel::retryInstallDownloadedApk,
            onDismiss = viewModel::dismissGitHubUpdateDialog
        )
    }

    // Global Contextual "💡 فهمني" Smart Helper Sheet
    uiState.fahhemniRequest?.let { req ->
        FahhemniBottomSheet(
            request = req,
            offlineEntry = uiState.fahhemniOfflineEntry,
            aiBreakdown = uiState.fahhemniAiBreakdown,
            aiLoading = uiState.fahhemniLoading,
            aiError = uiState.fahhemniError,
            isOnline = uiState.isOnline,
            settings = settings,
            currentLevel = CefrLevel.fromCode(uiState.progress.currentLevel),
            onRequestAiBreakdown = viewModel::requestFahhemniAiBreakdown,
            onSpeak = { text, acc -> viewModel.speak(text, acc) },
            onSaveToReview = { entry ->
                scope.launch {
                    if (user != null) {
                        viewModel.toggleBookmark(entry)
                    } else {
                        viewModel.roomDb.srsDao().upsertReview(
                            SpacedRepetitionEntity(
                                wordId = "bm_${entry.word.lowercase()}",
                                word = entry.word,
                                phonetic = entry.phonetic,
                                arabicMeaning = entry.arabicMeaning,
                                exampleEn = entry.example,
                                domain = entry.category
                            )
                        )
                    }
                    viewModel.showToast("✅ تم الحفظ للمراجعة")
                }
            },
            onDismiss = viewModel::closeFahhemni
        )
    }
}
