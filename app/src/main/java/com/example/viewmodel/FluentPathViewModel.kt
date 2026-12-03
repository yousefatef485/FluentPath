package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.audio.AudioSpeechManager
import com.example.audio.RichSpeechResult
import com.example.audio.TtsController
import com.example.audio.VoiceOption
import com.example.data.AiTutorRepository
import com.example.data.AppReleaseInfo
import com.example.data.AppSettings
import com.example.data.AppSettingsStore
import com.example.data.AppShapeTheme
import com.example.data.BookRepository
import com.example.data.CefrLevel
import com.example.data.ChapterQuizBundle
import com.example.data.CurriculumData
import com.example.data.CurriculumSyncManager
import com.example.data.CustomAiFeatureRow
import com.example.data.DictionaryEntry
import com.example.data.FahhemniAiBreakdown
import com.example.data.GeminiRepository
import com.example.data.GeoAiAnalysisResult
import com.example.data.GeoAnalyticalKbRow
import com.example.data.GeoMineralRow
import com.example.data.GeoRockRow
import com.example.data.GeoTermRow
import com.example.data.GlobalKnowledgeRepository
import com.example.data.GrammarBook
import com.example.data.IdiomRow
import com.example.data.ImmersionMood
import com.example.data.ImmersionSessionContent
import com.example.data.ImmersionSessionGenerator
import com.example.data.ImportedBookRow
import com.example.data.IrregularVerbRow
import com.example.data.LauncherIconOption
import com.example.data.LinguisticLabsData
import com.example.data.MicroChatMessage
import com.example.data.MistakeCategory
import com.example.data.OfflineDbStats
import com.example.data.OfflineDictionaryHelper
import com.example.data.OfflineWordRow
import com.example.data.PlaylistVideoRow
import com.example.data.RoleplayMessage
import com.example.data.SmartAiResult
import com.example.data.SmartFlashcard
import com.example.data.SpeechAccent
import com.example.data.StoryBook
import com.example.data.SyntaxSegment
import com.example.data.ThemeMode
import com.example.data.TranslationEngineManager
import com.example.data.UserProgress
import com.example.data.UserProgressRepository
import com.example.data.VoiceCoachEvaluation
import com.example.data.WordBookmark
import com.example.data.WritingEntry
import com.example.data.WritingEvaluation
import com.example.data.YouTubeFeedParser
import com.example.data.YouTubePlaylistRow
import com.example.data.local.CurriculumDatabaseSeeder
import com.example.data.local.CurriculumLocalRepository
import com.example.data.local.GrammarLessonEntity
import com.example.data.local.IdiomEntity
import com.example.data.local.RoleplayScenarioEntity as LocalRoleplayScenarioEntity
import com.example.data.local.SeedDataLoader
import com.example.data.local.VocabularyEntity
import com.example.data.room.BookEntity
import com.example.data.room.CachedGeoMineralEntity
import com.example.data.room.CachedGeoRockEntity
import com.example.data.room.CachedGlobalBookEntity
import com.example.data.room.CachedWikiEntity
import com.example.data.room.CachedWordEntity
import com.example.data.room.CurriculumAssetsImporter
import com.example.data.room.FluentPathDatabase
import com.example.data.room.GeneratedMiniLessonEntity
import com.example.data.room.SavedAiCreationEntity
import com.example.data.room.Sm2Algorithm
import com.example.data.room.SpacedRepetitionEntity
import com.example.data.room.StudyStatsEntity
import com.example.firebase.RemoteConfigManager
import com.example.firebase.RemoteFeatureFlags
import com.example.firebase.safeFirebaseAuth
import com.example.ui.components.FahhemniRequest
import com.example.ui.theme.AppShapeThemeEngine
import com.example.ui.theme.FluentThemeStyle
import com.example.util.ExternalLinksHelper
import com.example.util.GitHubAppUpdater
import com.example.util.GitHubReleaseInfo
import com.example.util.GlobalErrorHandler
import com.example.util.UpdateDownloadState
import com.example.widget.FluentPathAppWidgetProvider
import com.englishmastery.fluentpath.LiveIconManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToLong

data class VoiceDialogueTurn(
    val id: String = UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val richSpeech: RichSpeechResult? = null,
    val evaluation: VoiceCoachEvaluation? = null
)

data class BookImportProgress(
    val isImporting: Boolean = false,
    val currentChunk: Int = 0,
    val totalChunks: Int = 0,
    val statusMessage: String = ""
)

data class FluentPathUiState(
    val currentUser: FirebaseUser? = null,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val isOnline: Boolean = true,
    val progress: UserProgress = UserProgress(),
    val bookmarks: List<WordBookmark> = emptyList(),
    val writingHistory: List<WritingEntry> = emptyList(),
    val offlineStats: OfflineDbStats = OfflineDbStats(),
    val availableVoices: List<VoiceOption> = emptyList(),
    val releaseUpdate: AppReleaseInfo? = null,
    val githubReleaseDialog: GitHubReleaseInfo? = null,
    val isCheckingUpdates: Boolean = false,
    val updateStatusMessage: String? = null,
    val toastMessage: String? = null,
    // Roleplay AI Chat
    val roleplayScenario: String = "Job Interview",
    val roleplayMessages: List<RoleplayMessage> = emptyList(),
    val roleplayLoading: Boolean = false,
    val roleplayError: String? = null,
    // Voice Conversation & Pronunciation Coach
    val voiceScenario: String = "Free Talk",
    val voiceTurns: List<VoiceDialogueTurn> = emptyList(),
    val voiceLoading: Boolean = false,
    val voiceError: String? = null,
    val shadowingTargetSentence: String? = null,
    val shadowingBaselineScore: Int = 0,
    // Writing Lab
    val writingLoading: Boolean = false,
    val writingError: String? = null,
    val latestWritingEvaluation: WritingEvaluation? = null,
    // Fahhemni Helper Sheet
    val fahhemniRequest: FahhemniRequest? = null,
    val fahhemniOfflineEntry: DictionaryEntry? = null,
    val fahhemniAiBreakdown: FahhemniAiBreakdown? = null,
    val fahhemniLoading: Boolean = false,
    val fahhemniError: String? = null,
    // Offline Dictionary Pagination
    val dictWords: List<OfflineWordRow> = emptyList(),
    val dictVerbs: List<IrregularVerbRow> = emptyList(),
    val dictIdioms: List<IdiomRow> = emptyList(),
    val dictHasMoreWords: Boolean = true,
    // Books & Importer
    val grammarBook: GrammarBook? = null,
    val storyBook: StoryBook? = null,
    val importedBooks: List<ImportedBookRow> = emptyList(),
    val bookImportProgress: BookImportProgress = BookImportProgress(),
    // Visual Sentence Structure Analyzer
    val syntaxSegments: List<SyntaxSegment> = emptyList(),
    val syntaxLoading: Boolean = false,
    // GeoPath State
    val geoMinerals: List<GeoMineralRow> = emptyList(),
    val geoTerms: List<GeoTermRow> = emptyList(),
    val geoRocks: List<GeoRockRow> = emptyList(),
    val geoAnalyticalKb: List<GeoAnalyticalKbRow> = emptyList(),
    val geoAiResult: GeoAiAnalysisResult? = null,
    val geoAiAddedTermsCount: Int = 0,
    val geoAiLoading: Boolean = false,
    val geoAiError: String? = null,
    val geoFollowUpAnswer: String? = null,
    // AI Feature Builder Studio
    val customFeatures: List<CustomAiFeatureRow> = emptyList(),
    val featureGenerating: Boolean = false,
    val featureError: String? = null,
    // YouTube Playlists Auto-Updater
    val youtubePlaylists: List<YouTubePlaylistRow> = emptyList(),
    val selectedPlaylistVideos: List<PlaylistVideoRow> = emptyList(),
    val youtubeSyncing: Boolean = false,
    val youtubeStatusMessage: String = ""
)

class FluentPathViewModel(application: Application) : AndroidViewModel(application) {

    private val auth: FirebaseAuth?
        get() = safeFirebaseAuth()
    private val progressRepo = UserProgressRepository(application)
    private val aiRepo = AiTutorRepository()
    val offlineDb = OfflineDictionaryHelper(application)
    val roomDb = FluentPathDatabase.getInstance(application)
    val settingsStore = AppSettingsStore(application)
    val ttsController = TtsController(application)
    val audioSpeechManager = AudioSpeechManager(ttsController)
    val geminiRepo = GeminiRepository { settingsStore.getSnapshot().geminiApiKey }
    val translationEngine = TranslationEngineManager(geminiRepo, offlineDb)
    val curriculumSyncManager = CurriculumSyncManager(application, roomDb)
    val localCurriculumRepo = CurriculumLocalRepository(application, roomDb, settingsStore)
    val globalKnowledgeRepo = GlobalKnowledgeRepository(roomDb.globalCacheDao(), roomDb.booksDao())
    val githubUpdater = GitHubAppUpdater(application)
    val updateDownloadState: StateFlow<UpdateDownloadState> = githubUpdater.downloadState

    val cachedGeoRocks: StateFlow<List<CachedGeoRockEntity>> = globalKnowledgeRepo.observeCachedGeoRocks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cachedGeoMinerals: StateFlow<List<CachedGeoMineralEntity>> = globalKnowledgeRepo.observeCachedGeoMinerals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val roomBooks: StateFlow<List<BookEntity>> = globalKnowledgeRepo.observeRoomBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cachedGlobalCatalog: StateFlow<List<CachedGlobalBookEntity>> = globalKnowledgeRepo.observeCatalogBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val vmExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) return@CoroutineExceptionHandler
        GlobalErrorHandler.reportError(throwable, "FluentPathViewModel")
        showToast(throwable.localizedMessage ?: "حدث خطأ غير متوقع")
    }

    val remoteFeatureFlags: StateFlow<RemoteFeatureFlags> = RemoteConfigManager.flags

    val localVocabulary: StateFlow<List<VocabularyEntity>> = localCurriculumRepo.observeVocabulary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dueLocalVocabulary: StateFlow<List<VocabularyEntity>> = localCurriculumRepo.observeDueVocabulary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localGrammarLessons: StateFlow<List<GrammarLessonEntity>> = localCurriculumRepo.observeGrammarLessons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localRoleplayScenarios: StateFlow<List<LocalRoleplayScenarioEntity>> = localCurriculumRepo.observeRoleplayScenarios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localIdioms: StateFlow<List<IdiomEntity>> = localCurriculumRepo.observeIdioms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val srsReviews: StateFlow<List<SpacedRepetitionEntity>> = roomDb.srsDao().observeAllReviews()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dueSrsCount: StateFlow<Int> = roomDb.srsDao().observeDueCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val miniLessons: StateFlow<List<GeneratedMiniLessonEntity>> = roomDb.aiCreationsDao().observeMiniLessons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedAiCreations: StateFlow<List<SavedAiCreationEntity>> = roomDb.aiCreationsDao().observeAiCreations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentStudyStats: StateFlow<List<StudyStatsEntity>> = roomDb.aiCreationsDao().observeRecentStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    private val _uiState = MutableStateFlow(FluentPathUiState(currentUser = auth?.currentUser))
    val uiState: StateFlow<FluentPathUiState> = _uiState.asStateFlow()

    private var userDataJobs: List<Job> = emptyList()
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null

    init {
        observeNetworkConnectivity()
        viewModelScope.launch(vmExceptionHandler) {
            CurriculumAssetsImporter.ensureSeeded(application, roomDb)
            CurriculumDatabaseSeeder.seedIfNeeded(application, roomDb, settingsStore)
            SeedDataLoader(application, roomDb).loadIfNeeded()
        }
        viewModelScope.launch(vmExceptionHandler) {
            RemoteConfigManager.fetchAndActivate()
        }
        viewModelScope.launch(vmExceptionHandler) {
            translationEngine.ensureOfflineModelsReady()
        }
        viewModelScope.launch {
            ttsController.availableVoices.collect { voices ->
                _uiState.update { it.copy(availableVoices = voices) }
            }
        }
        viewModelScope.launch {
            settings.collect { s ->
                FluentPathAppWidgetProvider.syncWidgetAppearance(
                    context = getApplication(),
                    theme = s.appTheme
                )
                if (auth?.currentUser == null && s.isGuestMode) {
                    _uiState.update {
                        it.copy(
                            progress = UserProgress(
                                userId = "guest",
                                displayName = "متعلم زائر (ضيف)",
                                currentLevel = s.guestLevel,
                                accent = s.guestAccent,
                                xp = s.guestXp,
                                streakDays = s.guestStreakDays,
                                completedLessonIds = s.guestCompletedLessonIds,
                                masteredWordIds = s.guestMasteredWordIds
                            )
                        )
                    }
                }
            }
        }
        loadInitialOfflineData()
        viewModelScope.launch(vmExceptionHandler) {
            val s = settingsStore.getSnapshot()
            if (s.checkAppVersionOnLaunch) {
                val ghRelease = githubUpdater.checkLatestRelease().getOrNull()
                if (ghRelease != null) {
                    _uiState.update {
                        it.copy(
                            releaseUpdate = AppReleaseInfo(
                                latestVersionCode = ghRelease.versionCode,
                                latestVersionName = ghRelease.versionName,
                                releaseNotes = ghRelease.releaseNotes,
                                downloadUrl = ghRelease.downloadUrl
                            ),
                            githubReleaseDialog = ghRelease
                        )
                    }
                } else {
                    val release = progressRepo.checkLatestReleaseVersion(BuildConfig.VERSION_CODE)
                    if (release != null) {
                        _uiState.update { it.copy(releaseUpdate = release) }
                    }
                }
            }
            curriculumSyncManager.syncFromCloud()
        }
        auth?.currentUser?.let { onAuthenticatedUser(it) }
    }

    private fun observeNetworkConnectivity() {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val currentlyOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        _uiState.update { it.copy(isOnline = currentlyOnline) }

        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _uiState.update { it.copy(isOnline = true) }
            }
            override fun onLost(network: Network) {
                _uiState.update { it.copy(isOnline = false) }
            }
        }
        connectivityCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    private fun loadInitialOfflineData() {
        viewModelScope.launch {
            val stats = offlineDb.getStats()
            val words = offlineDb.searchWords("", null, OfflineDictionaryHelper.PAGE_SIZE, 0)
            val verbs = offlineDb.searchIrregularVerbs("", 120, 0)
            val idioms = offlineDb.searchIdioms("", 60, 0)
            val grammar = runCatching { BookRepository.loadGrammarHandbook(getApplication()) }.getOrNull()
            val stories = runCatching { BookRepository.loadBilingualStories(getApplication()) }.getOrNull()
            val imported = offlineDb.getImportedBooks()
            val minerals = offlineDb.searchGeoMinerals()
            val geoTerms = offlineDb.searchGeoTerms()
            val rocks = offlineDb.searchGeoRocks()
            val kb = offlineDb.searchAnalyticalKb()
            val features = offlineDb.getCustomFeatures()
            val playlists = offlineDb.getYouTubePlaylists()

            _uiState.update {
                it.copy(
                    offlineStats = stats,
                    dictWords = words,
                    dictVerbs = verbs,
                    dictIdioms = idioms,
                    dictHasMoreWords = words.size >= OfflineDictionaryHelper.PAGE_SIZE,
                    grammarBook = grammar,
                    storyBook = stories,
                    importedBooks = imported,
                    geoMinerals = minerals,
                    geoTerms = geoTerms,
                    geoRocks = rocks,
                    geoAnalyticalKb = kb,
                    customFeatures = features,
                    youtubePlaylists = playlists
                )
            }
        }
    }

    fun onAuthenticatedUser(user: FirebaseUser) {
        _uiState.update { it.copy(currentUser = user, authLoading = false, authError = null) }
        userDataJobs.forEach { it.cancel() }
        val uid = user.uid

        viewModelScope.launch(vmExceptionHandler) {
            settingsStore.update { it.copy(isGuestMode = false) }
            progressRepo.ensureUserProfileExists(user.displayName ?: "Learner")
            val currentSettings = settingsStore.getSnapshot()
            if (currentSettings.notificationEmail.isBlank() && !user.email.isNullOrBlank()) {
                settingsStore.update { it.copy(notificationEmail = user.email.orEmpty()) }
            }
            if (currentSettings.checkAppVersionOnLaunch) {
                val release = progressRepo.checkLatestReleaseVersion(BuildConfig.VERSION_CODE)
                if (release != null) {
                    _uiState.update { it.copy(releaseUpdate = release) }
                }
            }
            curriculumSyncManager.syncFromCloud()
            curriculumSyncManager.syncSrsCardsWithCloud(uid)
            curriculumSyncManager.syncBooksWithCloud(uid)
        }

        val j1 = viewModelScope.launch {
            progressRepo.observeUserProgress(uid)
                .catch { }
                .collect { prog ->
                    _uiState.update { it.copy(progress = prog) }
                    FluentPathAppWidgetProvider.syncWidgetAppearance(
                        context = getApplication(),
                        theme = settings.value.appTheme,
                        xp = prog.xp,
                        streak = prog.streakDays
                    )
                }
        }
        val j2 = viewModelScope.launch {
            progressRepo.observeBookmarks(uid)
                .catch { }
                .collect { list -> _uiState.update { it.copy(bookmarks = list) } }
        }
        val j3 = viewModelScope.launch {
            progressRepo.observeWritingHistory(uid)
                .catch { }
                .collect { list -> _uiState.update { it.copy(writingHistory = list) } }
        }
        userDataJobs = listOf(j1, j2, j3)
    }

    fun enterGuestMode() {
        viewModelScope.launch {
            settingsStore.update {
                it.copy(
                    isGuestMode = true,
                    hasCompletedOnboarding = true
                )
            }
            showToast("مرحباً بك في وضع الضيف — بياناتك محفوظة محلياً")
        }
    }

    fun completeOnboarding(goal: String, detectedLevel: CefrLevel, dailyMinutes: Int) {
        viewModelScope.launch {
            settingsStore.update {
                it.copy(
                    hasCompletedOnboarding = true,
                    onboardingGoal = goal,
                    dailyGoalMinutes = dailyMinutes,
                    guestLevel = detectedLevel.code
                )
            }
            if (auth?.currentUser != null) {
                progressRepo.updateLevel(detectedLevel)
            }
        }
    }

    fun checkAppUpdatesNow() {
        viewModelScope.launch(vmExceptionHandler) {
            _uiState.update { it.copy(isCheckingUpdates = true, updateStatusMessage = null) }
            val ghResult = githubUpdater.checkLatestRelease()
            if (ghResult.isSuccess) {
                val ghRelease = ghResult.getOrNull()
                if (ghRelease != null) {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            githubReleaseDialog = ghRelease,
                            releaseUpdate = AppReleaseInfo(
                                latestVersionCode = ghRelease.versionCode,
                                latestVersionName = ghRelease.versionName,
                                releaseNotes = ghRelease.releaseNotes,
                                downloadUrl = ghRelease.downloadUrl
                            ),
                            updateStatusMessage = "يتوفر إصدار جديد v${ghRelease.versionName} (${ghRelease.apkSizeMbFormatted})"
                        )
                    }
                    showToast("يتوفر إصدار جديد v${ghRelease.versionName}!")
                } else {
                    val upToDateMsg = "أنت تستخدم أحدث إصدار بالفعل (v${BuildConfig.VERSION_NAME})"
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            githubReleaseDialog = null,
                            updateStatusMessage = upToDateMsg
                        )
                    }
                    showToast(upToDateMsg)
                }
            } else {
                val fallbackRelease = progressRepo.checkLatestReleaseVersion(BuildConfig.VERSION_CODE)
                if (fallbackRelease != null) {
                    val mapped = GitHubReleaseInfo(
                        tagName = "v${fallbackRelease.latestVersionName}",
                        versionName = fallbackRelease.latestVersionName,
                        versionCode = fallbackRelease.latestVersionCode,
                        releaseNotes = fallbackRelease.releaseNotes.ifBlank { "تحديث جديد للتطبيق." },
                        downloadUrl = fallbackRelease.downloadUrl,
                        apkSizeBytes = 0L
                    )
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            releaseUpdate = fallbackRelease,
                            githubReleaseDialog = mapped
                        )
                    }
                } else {
                    val errMsg = ghResult.exceptionOrNull()?.localizedMessage
                        ?: "تعذر التحقق من التحديثات حالياً. تأكد من اتصالك بالإنترنت."
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            updateStatusMessage = errMsg
                        )
                    }
                    showToast(errMsg)
                }
            }
        }
    }

    fun startGitHubUpdateDownload(release: GitHubReleaseInfo) {
        githubUpdater.downloadAndInstall(release)
    }

    fun openInstallPermissionSettings() {
        githubUpdater.openInstallUnknownAppsSettings()
    }

    fun retryInstallDownloadedApk() {
        val state = updateDownloadState.value
        if (state is UpdateDownloadState.ReadyToInstall) {
            githubUpdater.launchApkInstaller(state.apkFile)
        }
    }

    fun dismissGitHubUpdateDialog() {
        if (updateDownloadState.value !is UpdateDownloadState.Downloading) {
            _uiState.update { it.copy(githubReleaseDialog = null) }
        }
    }

    fun openReleaseDialogFromBanner(rel: AppReleaseInfo) {
        val info = GitHubReleaseInfo(
            tagName = "v${rel.latestVersionName}",
            versionName = rel.latestVersionName,
            versionCode = rel.latestVersionCode,
            releaseNotes = rel.releaseNotes.ifBlank { "تحسينات في الأداء وإصلاحات عامة." },
            downloadUrl = rel.downloadUrl,
            apkSizeBytes = 0L
        )
        _uiState.update { it.copy(githubReleaseDialog = info) }
    }

    fun setAuthLoading(loading: Boolean) {
        _uiState.update { it.copy(authLoading = loading, authError = null) }
    }

    fun setAuthError(error: String?) {
        _uiState.update { it.copy(authLoading = false, authError = error) }
    }

    fun signOut() {
        userDataJobs.forEach { it.cancel() }
        userDataJobs = emptyList()
        runCatching { auth?.signOut() }
        _uiState.update { FluentPathUiState(currentUser = null, isOnline = it.isOnline) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun dismissReleaseBanner() {
        _uiState.update { it.copy(releaseUpdate = null) }
    }

    // --- Settings & Progress ---
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun selectLevel(level: CefrLevel) {
        viewModelScope.launch {
            if (auth?.currentUser != null) {
                progressRepo.updateLevel(level)
            } else {
                settingsStore.update { it.copy(guestLevel = level.code) }
            }
        }
    }

    fun selectAccent(accent: SpeechAccent) {
        viewModelScope.launch {
            if (auth?.currentUser != null) {
                progressRepo.updateAccent(accent)
            } else {
                settingsStore.update { it.copy(guestAccent = accent.code) }
            }
        }
    }

    fun toggleAccent() {
        val current = SpeechAccent.fromCode(_uiState.value.progress.accent)
        selectAccent(if (current == SpeechAccent.US) SpeechAccent.UK else SpeechAccent.US)
    }

    fun speak(
        text: String,
        overrideAccent: SpeechAccent? = null,
        onDone: (() -> Unit)? = null
    ) {
        val s = settings.value
        val accent = overrideAccent ?: SpeechAccent.fromCode(_uiState.value.progress.accent)
        ttsController.speak(
            text = text,
            accent = accent,
            speechRate = s.speechSpeed,
            preferredVoiceName = s.voiceName,
            persona = s.voicePersona,
            onDone = onDone
        )
    }

    fun previewCurrentVoice() {
        val s = settings.value
        val accent = SpeechAccent.fromCode(_uiState.value.progress.accent)
        ttsController.previewVoice(accent, s.voiceName, s.voicePersona, s.speechSpeed)
    }

    fun completeLesson(lessonId: String, xpBonus: Long = 30L) {
        val mult = remoteFeatureFlags.value.dailyBonusXpMultiplier.coerceAtLeast(1.0)
        val totalXp = (xpBonus * mult).roundToLong()
        viewModelScope.launch {
            if (auth?.currentUser != null) {
                progressRepo.markLessonCompleted(_uiState.value.progress, lessonId, totalXp)
            } else {
                settingsStore.update { s ->
                    val nextLessons = (s.guestCompletedLessonIds + lessonId).distinct()
                    s.copy(guestXp = s.guestXp + totalXp, guestCompletedLessonIds = nextLessons)
                }
            }
            recordStudyStatDelta(xpDelta = totalXp.toInt())
            settingsStore.recordDailyActivity(3)
        }
    }

    fun toggleWordMastered(wordId: String) {
        viewModelScope.launch {
            if (auth?.currentUser != null) {
                progressRepo.toggleWordMastered(_uiState.value.progress, wordId)
            } else {
                settingsStore.update { s ->
                    val cur = s.guestMasteredWordIds.toMutableList()
                    val added = if (wordId in cur) { cur.remove(wordId); false } else { cur.add(wordId); true }
                    s.copy(
                        guestMasteredWordIds = cur,
                        guestXp = if (added) s.guestXp + 10L else s.guestXp
                    )
                }
            }
            recordStudyStatDelta(wordsDelta = 1, xpDelta = 10)
            settingsStore.recordDailyActivity(1)
        }
    }

    fun completeReading(readingId: String) {
        viewModelScope.launch {
            if (auth?.currentUser != null) {
                progressRepo.markReadingCompleted(_uiState.value.progress, readingId)
            } else {
                settingsStore.update { it.copy(guestXp = it.guestXp + 20L) }
            }
            recordStudyStatDelta(pagesDelta = 1, xpDelta = 20)
            settingsStore.recordDailyActivity(2)
        }
    }

    fun completeSpeaking(speakingId: String) {
        viewModelScope.launch {
            if (auth?.currentUser != null) {
                progressRepo.markSpeakingCompleted(_uiState.value.progress, speakingId)
            } else {
                settingsStore.update { it.copy(guestXp = it.guestXp + 25L) }
            }
            recordStudyStatDelta(xpDelta = 25)
            settingsStore.recordDailyActivity(2)
        }
    }

    fun awardPracticeXp(delta: Long, activityUnits: Int = 1) {
        val mult = remoteFeatureFlags.value.dailyBonusXpMultiplier.coerceAtLeast(1.0)
        val total = (delta * mult).roundToLong()
        viewModelScope.launch {
            if (auth?.currentUser != null) {
                progressRepo.awardPracticeXp(_uiState.value.progress, total)
            } else {
                settingsStore.update { it.copy(guestXp = it.guestXp + total) }
            }
            recordStudyStatDelta(xpDelta = total.toInt())
            settingsStore.recordDailyActivity(activityUnits)
        }
    }

    fun recordPageRead() {
        viewModelScope.launch { recordStudyStatDelta(pagesDelta = 1, xpDelta = 5) }
    }

    fun recordSrsReview(item: SpacedRepetitionEntity, quality: Int) {
        viewModelScope.launch {
            val updated = Sm2Algorithm.scheduleNext(item, quality)
            roomDb.srsDao().upsertReview(updated)
            recordStudyStatDelta(wordsDelta = if (quality >= 3) 1 else 0, xpDelta = 12)
            awardPracticeXp(12L, 1)
        }
    }

    /**
     * Invisible Context Review: silently saves tapped reading words into Room `srs_reviews`
     * so upcoming Daily Immersion stories & dialogues weave them naturally without flashcards.
     */
    fun recordContextWordSilently(word: String, entry: DictionaryEntry? = null) {
        val clean = word.trim().replace(Regex("^[^A-Za-z]+|[^A-Za-z'-]+$"), "")
        if (clean.length < 2) return
        viewModelScope.launch {
            runCatching {
                val lower = clean.lowercase(Locale.US)
                val ctxId = "ctx_$lower"
                val existing = roomDb.srsDao().getByWordId(ctxId)
                    ?: roomDb.srsDao().getByWordId("bm_$lower")
                if (existing == null) {
                    val resolved = entry ?: offlineDb.lookupWord(clean)
                    roomDb.srsDao().upsertReview(
                        SpacedRepetitionEntity(
                            wordId = ctxId,
                            word = clean,
                            phonetic = resolved?.phonetic.orEmpty(),
                            arabicMeaning = resolved?.arabicMeaning.orEmpty(),
                            exampleEn = resolved?.example.orEmpty(),
                            level = _uiState.value.progress.currentLevel,
                            domain = resolved?.category?.ifBlank { "Context" } ?: "Context",
                            nextReviewEpochMs = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    suspend fun loadDailyImmersionSession(
        mood: ImmersionMood,
        seedOffset: Int = 0
    ): ImmersionSessionContent {
        val due = runCatching { roomDb.srsDao().getDueReviews(limit = 6) }.getOrDefault(emptyList())
        val fallbackPool = if (due.size < 4) {
            runCatching { roomDb.srsDao().getAllReviewsOnce().take(6) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val combinedWords = (due + fallbackPool).distinctBy { it.word.lowercase(Locale.US) }
        val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
        val seed = settings.value.completedDialoguesCount + seedOffset
        return ImmersionSessionGenerator.generateSession(
            mood = mood,
            level = level,
            invisibleReviewWords = combinedWords,
            geminiRepository = geminiRepo,
            sessionSeed = seed
        )
    }

    suspend fun sendImmersionChatTurn(
        session: ImmersionSessionContent,
        history: List<MicroChatMessage>,
        userText: String,
        turnNumber: Int
    ): MicroChatMessage = ImmersionSessionGenerator.generateMicroChatReply(
        session = session,
        history = history,
        userInput = userText,
        turnNumber = turnNumber,
        geminiRepository = geminiRepo
    )

    fun completeDailyImmersionSession(
        mood: ImmersionMood,
        targetWords: List<String>,
        listeningMinutes: Int = 4
    ) {
        viewModelScope.launch(vmExceptionHandler) {
            val nowMs = System.currentTimeMillis()
            val allExisting = runCatching { roomDb.srsDao().getAllReviewsOnce() }.getOrDefault(emptyList())
            targetWords.distinctBy { it.lowercase(Locale.US) }.forEach { rawWord ->
                val clean = rawWord.trim()
                if (clean.length >= 2) {
                    val match = allExisting.firstOrNull { it.word.equals(clean, ignoreCase = true) }
                    if (match != null) {
                        roomDb.srsDao().upsertReview(Sm2Algorithm.scheduleNext(match, quality = 4, nowMs = nowMs))
                    } else {
                        val resolved = offlineDb.lookupWord(clean)
                        val base = SpacedRepetitionEntity(
                            wordId = "ctx_${clean.lowercase(Locale.US)}",
                            word = clean,
                            phonetic = resolved?.phonetic.orEmpty(),
                            arabicMeaning = resolved?.arabicMeaning.orEmpty(),
                            exampleEn = resolved?.example.orEmpty(),
                            level = _uiState.value.progress.currentLevel,
                            domain = resolved?.category?.ifBlank { "Context" } ?: "Context"
                        )
                        roomDb.srsDao().upsertReview(Sm2Algorithm.scheduleNext(base, quality = 4, nowMs = nowMs))
                    }
                }
            }
            recordStudyStatDelta(
                wordsDelta = targetWords.size.coerceAtLeast(1),
                listeningDelta = listeningMinutes.coerceAtLeast(1),
                xpDelta = 0
            )
            settingsStore.update {
                it.copy(
                    completedDialoguesCount = it.completedDialoguesCount + 1,
                    preferredImmersionMood = mood.id
                )
            }
            awardPracticeXp(30L, activityUnits = listeningMinutes.coerceAtLeast(1))
            showToast("✨ أحسنت! أتممت جلسة الانغماس اليومية (+30 XP)")
        }
    }

    private suspend fun recordStudyStatDelta(
        wordsDelta: Int = 0,
        pagesDelta: Int = 0,
        listeningDelta: Int = 0,
        xpDelta: Int = 0
    ) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val prev = roomDb.aiCreationsDao().getStatsForDate(today) ?: StudyStatsEntity(dateKey = today)
        roomDb.aiCreationsDao().upsertStudyStats(
            prev.copy(
                wordsMastered = prev.wordsMastered + wordsDelta,
                pagesRead = prev.pagesRead + pagesDelta,
                listeningMinutes = prev.listeningMinutes + listeningDelta,
                xpEarned = prev.xpEarned + xpDelta
            )
        )
    }

    fun logMistake(category: MistakeCategory) {
        viewModelScope.launch { settingsStore.logMistake(category) }
    }

    fun saveStudyNote(key: String, note: String) {
        viewModelScope.launch {
            settingsStore.saveStudyNote(key, note)
            if (note.isNotBlank() && auth?.currentUser != null) {
                progressRepo.saveBookmark(
                    DictionaryEntry(
                        word = "Note: ${key.take(40)}",
                        phonetic = "",
                        arabicMeaning = note.take(190),
                        example = key,
                        category = "StudyNote"
                    )
                )
            }
        }
    }

    fun saveBookChapterProgress(bookId: String, chapterIndex: Int) {
        viewModelScope.launch { settingsStore.saveBookChapterProgress(bookId, chapterIndex) }
    }

    fun updateWordBlitzHighScore(score: Int) {
        viewModelScope.launch {
            settingsStore.updateWordBlitzHighScore(score)
            if (score > 0) {
                awardPracticeXp((score * 2L).coerceAtMost(80L), 2)
            }
        }
    }

    fun toggleBookmark(entry: DictionaryEntry) {
        viewModelScope.launch {
            if (auth?.currentUser != null) {
                val existing = _uiState.value.bookmarks.firstOrNull {
                    it.word.equals(entry.word, ignoreCase = true)
                }
                if (existing != null) {
                    progressRepo.removeBookmark(existing.id)
                } else {
                    progressRepo.saveBookmark(entry)
                }
            } else {
                roomDb.srsDao().upsertReview(
                    SpacedRepetitionEntity(
                        wordId = "bm_${entry.word.lowercase()}",
                        word = entry.word,
                        phonetic = entry.phonetic,
                        arabicMeaning = entry.arabicMeaning,
                        exampleEn = entry.example,
                        domain = entry.category
                    )
                )
                showToast("✅ تمت إضافة «${entry.word}» للمراجعة السياقية التلقائية")
            }
        }
    }

    fun removeBookmark(bookmarkId: String) {
        viewModelScope.launch {
            if (auth?.currentUser != null) progressRepo.removeBookmark(bookmarkId)
        }
    }

    fun syncNow() {
        viewModelScope.launch(vmExceptionHandler) {
            val uid = auth?.currentUser?.uid
            val res = if (uid != null) progressRepo.syncNow() else Result.success(System.currentTimeMillis())
            val curriculumRes = curriculumSyncManager.syncFromCloud()
            if (uid != null) {
                curriculumSyncManager.syncSrsCardsWithCloud(uid)
                curriculumSyncManager.syncBooksWithCloud(uid)
            }
            if (res.isSuccess || curriculumRes.isSuccess) {
                val ts = res.getOrDefault(System.currentTimeMillis())
                settingsStore.update { it.copy(lastSyncTimestampMs = ts, lastCurriculumSyncMs = ts) }
                showToast("✅ تمت المزامنة السحابية للمراجعة السياقية والكتب والمناهج")
            } else {
                showToast("⚠️ تعذرت المزامنة — البيانات محفوظة محلياً")
            }
        }
    }

    fun resetLearningProgress() {
        viewModelScope.launch {
            progressRepo.resetProgress()
            settingsStore.update {
                it.copy(
                    activityHeatmap = emptyMap(),
                    mistakeCounts = emptyMap(),
                    wordBlitzHighScore = 0,
                    studyNotes = emptyMap(),
                    bookProgress = emptyMap()
                )
            }
            showToast("تمت إعادة ضبط التقدم بنجاح")
        }
    }

    fun exportProgressJson(): String {
        val p = _uiState.value.progress
        val s = settings.value
        val obj = JSONObject().apply {
            put("app", "FluentPath & GeoPath")
            put("displayName", p.displayName)
            put("level", p.currentLevel)
            put("xp", p.xp)
            put("streakDays", p.streakDays)
            put("completedLessons", p.completedLessonIds.size)
            put("masteredWords", p.masteredWordIds.size)
            put("wordBlitzHighScore", s.wordBlitzHighScore)
            put("savedWords", JSONArray().apply {
                _uiState.value.bookmarks.forEach { b ->
                    put(JSONObject().apply {
                        put("word", b.word)
                        put("arabic", b.arabicMeaning)
                        put("category", b.category)
                    })
                }
            })
        }
        return obj.toString(2)
    }

    fun sendTelegramBackupNow(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val s = settings.value
            val p = _uiState.value.progress
            val caption = "📊 FluentPath Backup\nLevel: ${p.currentLevel} | XP: ${p.xp} | Streak: ${p.streakDays}d | Words: ${_uiState.value.offlineStats.wordCount} | GeoTerms: ${_uiState.value.offlineStats.geoTermCount}"
            val (_, msg) = ExternalLinksHelper.sendTelegramDocumentBackup(
                botToken = s.telegramBotToken,
                chatId = s.telegramChatId,
                fileName = "fluentpath_backup.json",
                jsonContent = exportProgressJson(),
                caption = caption
            )
            onResult(msg)
        }
    }

    // --- Offline Lookup, Global Cache-First Knowledge & Fahhemni ---
    suspend fun lookupWordOffline(rawWord: String): DictionaryEntry? = offlineDb.lookupWord(rawWord)

    suspend fun lookupGlobalWord(rawWord: String): Result<CachedWordEntity> =
        globalKnowledgeRepo.lookupLiveWord(rawWord)

    suspend fun lookupWikipediaSummary(title: String): Result<CachedWikiEntity> =
        globalKnowledgeRepo.lookupWikipediaSummary(title)

    suspend fun searchGlobalBooks(query: String): Result<List<CachedGlobalBookEntity>> =
        globalKnowledgeRepo.searchGlobalBooks(query)

    suspend fun downloadGlobalBook(item: CachedGlobalBookEntity): Result<BookEntity> {
        val res = globalKnowledgeRepo.downloadBookToRoom(item)
        res.onSuccess { book ->
            showToast("📚 تم تحميل «${book.title}» إلى هاتفك للقراءة أوفلاين")
        }.onFailure { err ->
            showToast("⚠️ تعذر تحميل الكتاب: ${err.localizedMessage}")
        }
        return res
    }

    suspend fun syncMacrostratRocks(rockFilter: String = "sandstone"): Result<List<CachedGeoRockEntity>> {
        val res = globalKnowledgeRepo.syncMacrostratRocks(rockFilter)
        res.onSuccess { rocks ->
            showToast("🪨 تمت مزامنة ${rocks.size} صخراً ووحدة جيولوجية من Macrostrat")
        }.onFailure { err ->
            showToast("⚠️ تعذر مزامنة Macrostrat: ${err.localizedMessage}")
        }
        return res
    }

    suspend fun resolveGeoImageUrl(title: String): String? =
        globalKnowledgeRepo.resolveWikipediaImageUrl(title)

    suspend fun searchGlobalGeology(query: String): Result<Int> {
        val res = globalKnowledgeRepo.searchAndCacheGlobalGeology(query, translationEngine)
        return res.map { (minerals, rocks) ->
            val total = minerals.size + rocks.size
            if (total > 0) {
                showToast("🌍 تم جلب $total عينة من Macrostrat وويكيبيديا وحفظها أوفلاين")
            }
            total
        }.onFailure { err ->
            showToast("⚠️ ${err.localizedMessage ?: "تعذر البحث في القواعد الجيولوجية العالمية"}")
        }
    }

    fun openFahhemni(topic: String, contextSnippet: String = "", isGeoscience: Boolean = false) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank()) return
        _uiState.update {
            it.copy(
                fahhemniRequest = FahhemniRequest(cleanTopic, contextSnippet, isGeoscience),
                fahhemniOfflineEntry = null,
                fahhemniAiBreakdown = null,
                fahhemniLoading = false,
                fahhemniError = null
            )
        }
        viewModelScope.launch {
            val entry = offlineDb.lookupWord(cleanTopic)
            _uiState.update { it.copy(fahhemniOfflineEntry = entry) }
        }
    }

    fun requestFahhemniAiBreakdown() {
        val req = _uiState.value.fahhemniRequest ?: return
        _uiState.update { it.copy(fahhemniLoading = true, fahhemniError = null) }
        viewModelScope.launch {
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            val res = aiRepo.explainConcept(req.topic, req.contextSnippet, level, settings.value)
            res.onSuccess { breakdown ->
                _uiState.update { it.copy(fahhemniLoading = false, fahhemniAiBreakdown = breakdown) }
            }.onFailure { err ->
                _uiState.update { it.copy(fahhemniLoading = false, fahhemniError = err.localizedMessage) }
            }
        }
    }

    fun closeFahhemni() {
        _uiState.update { it.copy(fahhemniRequest = null) }
    }

    // --- Offline Dictionary Search & Pagination ---
    fun searchOfflineWords(query: String, level: CefrLevel?, reset: Boolean = true) {
        viewModelScope.launch {
            val offset = if (reset) 0 else _uiState.value.dictWords.size
            val rows = offlineDb.searchWords(query, level, OfflineDictionaryHelper.PAGE_SIZE, offset)
            _uiState.update {
                it.copy(
                    dictWords = if (reset) rows else it.dictWords + rows,
                    dictHasMoreWords = rows.size >= OfflineDictionaryHelper.PAGE_SIZE
                )
            }
        }
    }

    fun searchOfflineVerbs(query: String) {
        viewModelScope.launch {
            val rows = offlineDb.searchIrregularVerbs(query, 120, 0)
            _uiState.update { it.copy(dictVerbs = rows) }
        }
    }

    fun searchOfflineIdioms(query: String) {
        viewModelScope.launch {
            val rows = offlineDb.searchIdioms(query, 60, 0)
            _uiState.update { it.copy(dictIdioms = rows) }
        }
    }

    // --- Roleplay Chat ---
    fun selectRoleplayScenario(scenario: String) {
        _uiState.update { it.copy(roleplayScenario = scenario, roleplayMessages = emptyList(), roleplayError = null) }
    }

    fun sendRoleplayMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        val userMsg = RoleplayMessage(id = UUID.randomUUID().toString(), fromUser = true, text = trimmed)
        val currentHistory = _uiState.value.roleplayMessages + userMsg
        _uiState.update { it.copy(roleplayMessages = currentHistory, roleplayLoading = true, roleplayError = null) }

        viewModelScope.launch {
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            val result = aiRepo.sendRoleplayTurn(trimmed, _uiState.value.roleplayScenario, level, currentHistory, settings.value)
            result.onSuccess { eval ->
                val aiMsg = RoleplayMessage(
                    id = UUID.randomUUID().toString(),
                    fromUser = false,
                    text = eval.reply,
                    correction = eval.correction,
                    arabicTip = eval.arabicTip
                )
                _uiState.update { it.copy(roleplayMessages = it.roleplayMessages + aiMsg, roleplayLoading = false) }
                awardPracticeXp(10L)
            }.onFailure { err ->
                _uiState.update { it.copy(roleplayLoading = false, roleplayError = err.localizedMessage) }
            }
        }
    }

    // --- Interactive AI Voice Conversation & Pronunciation Coach ---
    fun selectVoiceScenario(scenario: String) {
        _uiState.update {
            it.copy(
                voiceScenario = scenario,
                voiceTurns = emptyList(),
                voiceError = null,
                shadowingTargetSentence = null,
                shadowingBaselineScore = 0
            )
        }
    }

    fun startShadowingRetry(targetSentence: String, baselineScore: Int) {
        _uiState.update {
            it.copy(
                shadowingTargetSentence = targetSentence,
                shadowingBaselineScore = baselineScore
            )
        }
        speak(targetSentence)
    }

    fun cancelShadowingMode() {
        _uiState.update { it.copy(shadowingTargetSentence = null, shadowingBaselineScore = 0) }
    }

    fun submitVoiceUtterance(
        richSpeech: RichSpeechResult,
        autoSpeakReply: Boolean,
        onReplySpokenDone: (() -> Unit)? = null
    ) {
        val spoken = richSpeech.transcript.trim()
        if (spoken.isBlank()) return

        val shadowTarget = _uiState.value.shadowingTargetSentence
        if (shadowTarget != null) {
            val match = com.example.audio.PronunciationScorer.evaluate(shadowTarget, spoken)
            val combinedScore = ((match.matchPercent + richSpeech.overallScore) / 2).coerceIn(0, 100)
            val improved = combinedScore > _uiState.value.shadowingBaselineScore
            val bonusXp = if (improved) 20L else 10L
            awardPracticeXp(bonusXp, 2)
            _uiState.update {
                it.copy(
                    shadowingTargetSentence = null,
                    shadowingBaselineScore = 0,
                    toastMessage = if (improved) {
                        "🎯 ممتاز! تحسن نطقك إلى $combinedScore% (+$bonusXp XP)"
                    } else {
                        "محاولة جيدة ($combinedScore%) — استمر في التكرار (+$bonusXp XP)"
                    }
                )
            }
            return
        }

        val userTurn = VoiceDialogueTurn(fromUser = true, text = spoken, richSpeech = richSpeech)
        _uiState.update { it.copy(voiceTurns = it.voiceTurns + userTurn, voiceLoading = true, voiceError = null) }

        viewModelScope.launch {
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            val lowWords = richSpeech.words.filter { it.confidencePercent < 65 }.map { it.word }
            val historyLines = _uiState.value.voiceTurns.takeLast(6).map {
                "${if (it.fromUser) "Learner" else "Coach"}: ${it.text}"
            }
            val res = aiRepo.sendVoiceConversationTurn(
                spokenText = spoken,
                scenario = _uiState.value.voiceScenario,
                level = level,
                pronunciationScore = richSpeech.overallScore,
                lowConfidenceWords = lowWords,
                recentHistory = historyLines
            )
            res.onSuccess { eval ->
                val aiTurn = VoiceDialogueTurn(fromUser = false, text = eval.reply, evaluation = eval)
                _uiState.update { it.copy(voiceTurns = it.voiceTurns + aiTurn, voiceLoading = false) }
                if (eval.hasMistakes) logMistake(MistakeCategory.GRAMMAR_TENSES)
                awardPracticeXp(15L, 2)
                if (autoSpeakReply) {
                    speak(eval.reply, onDone = onReplySpokenDone)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(voiceLoading = false, voiceError = err.localizedMessage) }
            }
        }
    }

    // --- Writing Lab ---
    fun evaluateWriting(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        _uiState.update { it.copy(writingLoading = true, writingError = null) }
        viewModelScope.launch {
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            val res = aiRepo.evaluateWriting(trimmed, level)
            res.onSuccess { eval ->
                _uiState.update { it.copy(writingLoading = false, latestWritingEvaluation = eval) }
                progressRepo.saveWritingEntry(level, trimmed, eval)
                awardPracticeXp(25L, 2)
            }.onFailure { err ->
                _uiState.update { it.copy(writingLoading = false, writingError = err.localizedMessage) }
            }
        }
    }

    fun deleteWritingEntry(id: String) {
        viewModelScope.launch { progressRepo.deleteWritingEntry(id) }
    }

    // --- Visual Sentence Structure Analyzer ---
    fun analyzeSentenceSyntax(sentence: String) {
        val trimmed = sentence.trim()
        if (trimmed.isBlank()) return
        val localPreview = LinguisticLabsData.analyzeSentenceLocally(trimmed)
        _uiState.update { it.copy(syntaxSegments = localPreview, syntaxLoading = _uiState.value.isOnline) }
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            val res = aiRepo.analyzeSentenceStructure(trimmed)
            res.onSuccess { segs ->
                _uiState.update { it.copy(syntaxSegments = segs, syntaxLoading = false) }
            }.onFailure {
                _uiState.update { it.copy(syntaxLoading = false) }
            }
        }
    }

    // --- Smart Book Importer & Automated AI Vocab Extractor ---
    fun importBookAndExtractVocab(uri: Uri, preferGeoscience: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    bookImportProgress = BookImportProgress(
                        isImporting = true,
                        currentChunk = 0,
                        totalChunks = 1,
                        statusMessage = "جاري قراءة الكتاب وتجهيز الفصول..."
                    )
                )
            }
            val parsed = runCatching { BookRepository.parseUriDocument(getApplication(), uri, maxPdfRenderPages = 3) }
                .getOrElse { err ->
                    _uiState.update { it.copy(bookImportProgress = BookImportProgress()) }
                    showToast("تعذر قراءة الملف: ${err.localizedMessage}")
                    return@launch
                }

            val bookId = "imported_${System.currentTimeMillis()}"
            val contentJson = BookRepository.encodeChaptersToJson(parsed.chapters)
            val chunksToProcess = parsed.chapters.take(4)
            var totalAdded = 0

            chunksToProcess.forEachIndexed { idx, (_, text) ->
                _uiState.update {
                    it.copy(
                        bookImportProgress = BookImportProgress(
                            isImporting = true,
                            currentChunk = idx + 1,
                            totalChunks = chunksToProcess.size,
                            statusMessage = "تحليل الفصل ${idx + 1} من ${chunksToProcess.size} واستخراج المفردات…"
                        )
                    )
                }
                if (_uiState.value.isOnline && text.length > 60) {
                    aiRepo.extractVocabularyFromChunk(parsed.title, text, preferGeoscience).onSuccess { extracted ->
                        val (w, g) = offlineDb.insertExtractedVocabulary(extracted.words, "book:${parsed.title.take(30)}")
                        totalAdded += (w + g)
                    }
                }
            }

            offlineDb.saveImportedBook(
                ImportedBookRow(
                    id = bookId,
                    title = parsed.title,
                    fileType = parsed.fileType,
                    contentJson = contentJson,
                    totalChapters = parsed.chapters.size,
                    extractedWordsCount = totalAdded,
                    status = "Ready",
                    importedAt = System.currentTimeMillis()
                )
            )
            val refreshedBooks = offlineDb.getImportedBooks()
            val refreshedStats = offlineDb.getStats()
            val refreshedTerms = offlineDb.searchGeoTerms()
            _uiState.update {
                it.copy(
                    importedBooks = refreshedBooks,
                    offlineStats = refreshedStats,
                    geoTerms = refreshedTerms,
                    bookImportProgress = BookImportProgress(),
                    toastMessage = "📚 تم استيراد «${parsed.title}» وإضافة $totalAdded مفردة جديدة للقاموس!"
                )
            }
            notifyTelegramIfEnabled("📚 تم استيراد كتاب «${parsed.title}» وإضافة $totalAdded كلمة ومصطلح جديد إلى قاعدة بيانات FluentPath!")
        }
    }

    fun deleteImportedBook(bookId: String) {
        viewModelScope.launch {
            offlineDb.deleteImportedBook(bookId)
            _uiState.update { it.copy(importedBooks = offlineDb.getImportedBooks()) }
        }
    }

    // --- GeoPath Filters & Multimodal Geo-AI Analyzer ---
    fun filterGeoMinerals(query: String, category: String?, maxHardness: Double, luster: String?) {
        viewModelScope.launch {
            val rows = offlineDb.searchGeoMinerals(query, category, maxHardness, luster)
            _uiState.update { it.copy(geoMinerals = rows) }
        }
    }

    fun filterGeoTerms(query: String, domain: String?, onlyAutoLearned: Boolean) {
        viewModelScope.launch {
            val rows = offlineDb.searchGeoTerms(query, domain, onlyAutoLearned)
            _uiState.update { it.copy(geoTerms = rows) }
        }
    }

    fun filterGeoRocks(query: String, rockType: String?) {
        viewModelScope.launch {
            val rows = offlineDb.searchGeoRocks(query, rockType)
            _uiState.update { it.copy(geoRocks = rows) }
        }
    }

    fun searchGeoAnalyticalKb(query: String) {
        viewModelScope.launch {
            val rows = offlineDb.searchAnalyticalKb(query)
            _uiState.update { it.copy(geoAnalyticalKb = rows) }
        }
    }

    fun analyzeGeoscience(
        sourceTitle: String,
        sourceType: String,
        questionOrText: String,
        bitmap: Bitmap?
    ) {
        _uiState.update { it.copy(geoAiLoading = true, geoAiError = null, geoFollowUpAnswer = null, geoAiAddedTermsCount = 0) }
        viewModelScope.launch {
            val res = aiRepo.analyzeGeoscienceContent(sourceTitle, questionOrText, bitmap)
            res.onSuccess { analysis ->
                val (_, addedTerms) = offlineDb.insertExtractedVocabulary(analysis.extractedTerms, "geo_ai")
                offlineDb.saveAnalyticalKbEntry(
                    sourceTitle = sourceTitle,
                    sourceType = sourceType,
                    summaryAr = analysis.summaryAr,
                    summaryEn = analysis.summaryEn,
                    keyFormulas = analysis.keyFormulas,
                    fullAnalysis = analysis.fullAnalysis
                )
                val updatedKb = offlineDb.searchAnalyticalKb()
                val updatedTerms = offlineDb.searchGeoTerms()
                val updatedStats = offlineDb.getStats()
                _uiState.update {
                    it.copy(
                        geoAiLoading = false,
                        geoAiResult = analysis,
                        geoAiAddedTermsCount = addedTerms,
                        geoAnalyticalKb = updatedKb,
                        geoTerms = updatedTerms,
                        offlineStats = updatedStats
                    )
                }
                awardPracticeXp(30L, 3)
                if (addedTerms > 0) {
                    notifyTelegramIfEnabled("🪨 GeoPath AI: تم تحليل «$sourceTitle» وإضافة $addedTerms مصطلح جيولوجي/جيوفيزيائي جديد تلقائياً إلى قاموسك!")
                }
            }.onFailure { err ->
                _uiState.update { it.copy(geoAiLoading = false, geoAiError = err.localizedMessage) }
            }
        }
    }

    fun askGeoFollowUp(question: String) {
        val current = _uiState.value.geoAiResult ?: return
        if (question.isBlank()) return
        _uiState.update { it.copy(geoAiLoading = true) }
        viewModelScope.launch {
            val res = aiRepo.answerGeoDocumentFollowUp("GeoPath Analysis", current.fullAnalysis, question)
            res.onSuccess { ans ->
                _uiState.update { it.copy(geoAiLoading = false, geoFollowUpAnswer = ans) }
            }.onFailure { err ->
                _uiState.update { it.copy(geoAiLoading = false, geoAiError = err.localizedMessage) }
            }
        }
    }

    // --- Live AI Feature Builder Studio ---
    fun generateOrRefineCustomFeature(
        prompt: String,
        existingFeature: CustomAiFeatureRow? = null,
        isDark: Boolean = false,
        primaryHex: String = "#0284C7",
        backgroundHex: String = "#F0F9FF",
        isArabicUi: Boolean = true,
        onReady: (CustomAiFeatureRow) -> Unit = {}
    ) {
        if (prompt.isBlank()) return
        _uiState.update { it.copy(featureGenerating = true, featureError = null) }
        viewModelScope.launch {
            val res = aiRepo.generateOrRefineCustomFeature(
                userRequest = prompt,
                existingHtml = existingFeature?.htmlBundle,
                isDarkTheme = isDark,
                primaryHex = primaryHex,
                backgroundHex = backgroundHex,
                isArabicUi = isArabicUi
            )
            res.onSuccess { spec ->
                val now = System.currentTimeMillis()
                val row = CustomAiFeatureRow(
                    id = existingFeature?.id ?: "feat_$now",
                    titleAr = spec.titleAr,
                    titleEn = spec.titleEn,
                    descriptionAr = spec.descriptionAr,
                    iconEmoji = spec.iconEmoji,
                    category = spec.category,
                    htmlBundle = spec.htmlBundle,
                    moduleStateJson = existingFeature?.moduleStateJson ?: "{}",
                    isPinned = existingFeature?.isPinned ?: true,
                    createdAt = existingFeature?.createdAt ?: now,
                    updatedAt = now
                )
                offlineDb.upsertCustomFeature(row)
                val updated = offlineDb.getCustomFeatures()
                _uiState.update { it.copy(featureGenerating = false, customFeatures = updated) }
                awardPracticeXp(25L, 2)
                onReady(row)
            }.onFailure { err ->
                _uiState.update { it.copy(featureGenerating = false, featureError = err.localizedMessage) }
            }
        }
    }

    fun togglePinCustomFeature(feature: CustomAiFeatureRow) {
        viewModelScope.launch {
            offlineDb.togglePinCustomFeature(feature.id, !feature.isPinned)
            _uiState.update { it.copy(customFeatures = offlineDb.getCustomFeatures()) }
        }
    }

    fun duplicateCustomFeature(feature: CustomAiFeatureRow) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            offlineDb.upsertCustomFeature(
                feature.copy(
                    id = "feat_$now",
                    titleEn = "${feature.titleEn} (Copy)",
                    titleAr = "${feature.titleAr} (نسخة)",
                    createdAt = now,
                    updatedAt = now
                )
            )
            _uiState.update { it.copy(customFeatures = offlineDb.getCustomFeatures()) }
        }
    }

    fun deleteCustomFeature(id: String) {
        viewModelScope.launch {
            offlineDb.deleteCustomFeature(id)
            _uiState.update { it.copy(customFeatures = offlineDb.getCustomFeatures()) }
        }
    }

    // --- YouTube Playlists Auto-Updater ---
    fun addYouTubePlaylist(rawUrlOrId: String, category: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(youtubeSyncing = true, youtubeStatusMessage = "جاري جلب قائمة التشغيل من يوتيوب…") }
            val feedRes = YouTubeFeedParser.fetchPlaylistFeed(rawUrlOrId)
            feedRes.onSuccess { feed ->
                offlineDb.upsertYouTubePlaylist(
                    playlistId = feed.playlistId,
                    title = feed.title,
                    channelName = feed.channelName,
                    category = category,
                    autoSyncEnabled = true,
                    lastSyncedAt = System.currentTimeMillis(),
                    videoCount = feed.videos.size
                )
                feed.videos.forEach { v -> offlineDb.upsertPlaylistVideo(v) }
                val playlists = offlineDb.getYouTubePlaylists()
                val vids = offlineDb.getPlaylistVideos(feed.playlistId)
                _uiState.update {
                    it.copy(
                        youtubeSyncing = false,
                        youtubePlaylists = playlists,
                        selectedPlaylistVideos = vids,
                        youtubeStatusMessage = "✅ تمت إضافة «${feed.title}» (${feed.videos.size} فيديو)"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        youtubeSyncing = false,
                        youtubeStatusMessage = "❌ تعذر جلب القائمة: ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    fun loadPlaylistVideos(playlistId: String) {
        viewModelScope.launch {
            val vids = offlineDb.getPlaylistVideos(playlistId)
            _uiState.update { it.copy(selectedPlaylistVideos = vids) }
        }
    }

    fun syncYouTubePlaylistNow(playlist: YouTubePlaylistRow) {
        viewModelScope.launch {
            _uiState.update { it.copy(youtubeSyncing = true, youtubeStatusMessage = "جاري فحص الفيديوهات الجديدة واستخراج المفردات…") }
            val feedRes = YouTubeFeedParser.fetchPlaylistFeed(playlist.playlistId)
            val feed = feedRes.getOrNull()
            if (feed == null) {
                _uiState.update { it.copy(youtubeSyncing = false, youtubeStatusMessage = "تعذر الاتصال بخدمة YouTube Feed") }
                return@launch
            }
            val existing = offlineDb.getPlaylistVideos(playlist.playlistId).associateBy { it.videoId }
            val isGeo = playlist.category.contains("Geo", ignoreCase = true)
            var totalAdded = 0
            var processedCount = 0

            feed.videos.take(5).forEach { v ->
                val prev = existing[v.videoId]
                if (prev?.isProcessed == true) return@forEach
                val captions = YouTubeFeedParser.fetchPublicTimedTextCaptions(v.videoId)
                val sourceText = buildString {
                    appendLine("Video Title: ${v.title}")
                    if (v.description.isNotBlank()) appendLine("Description: ${v.description}")
                    if (captions.isNotBlank()) appendLine("Transcript: $captions")
                }
                val extracted = aiRepo.extractVocabularyFromChunk(v.title, sourceText, isGeo).getOrNull()
                if (extracted != null) {
                    val (w, g) = offlineDb.insertExtractedVocabulary(extracted.words, "yt:${v.videoId}")
                    totalAdded += (w + g)
                    processedCount++
                    offlineDb.upsertPlaylistVideo(
                        v.copy(
                            summaryAr = extracted.summaryAr,
                            summaryEn = extracted.summaryEn,
                            extractedWordsCount = w + g,
                            isProcessed = true
                        )
                    )
                } else {
                    offlineDb.upsertPlaylistVideo(v)
                }
            }
            offlineDb.upsertYouTubePlaylist(
                playlistId = playlist.playlistId,
                title = feed.title,
                channelName = feed.channelName,
                category = playlist.category,
                autoSyncEnabled = playlist.autoSyncEnabled,
                lastSyncedAt = System.currentTimeMillis(),
                videoCount = feed.videos.size
            )
            _uiState.update {
                it.copy(
                    youtubeSyncing = false,
                    youtubePlaylists = offlineDb.getYouTubePlaylists(),
                    selectedPlaylistVideos = offlineDb.getPlaylistVideos(playlist.playlistId),
                    offlineStats = offlineDb.getStats(),
                    geoTerms = offlineDb.searchGeoTerms(),
                    youtubeStatusMessage = "✅ تمت مزامنة $processedCount فيديو جديد وإضافة $totalAdded مفردة لقاموسك!"
                )
            }
            if (totalAdded > 0) {
                notifyTelegramIfEnabled("▶️ يوتيوب (${feed.title}): تم تحليل $processedCount فيديو جديد وإضافة $totalAdded مفردة ومصطلح لقاعدة البيانات!")
            }
        }
    }

    fun deleteYouTubePlaylist(playlistId: String) {
        viewModelScope.launch {
            offlineDb.deleteYouTubePlaylist(playlistId)
            _uiState.update {
                it.copy(
                    youtubePlaylists = offlineDb.getYouTubePlaylists(),
                    selectedPlaylistVideos = emptyList()
                )
            }
        }
    }

    // --- Dual Translation, Gemini Reader, Pronunciation Coach, Smart Studio & Dynamic Icon ---
    suspend fun translateSentenceContextual(sentence: String): String {
        return translationEngine.translateEnToAr(sentence, preferContextualAi = true)
    }

    suspend fun summarizeChapterArabic(title: String, body: String): Result<String> {
        return geminiRepo.summarizeChapterArabic(title, body)
    }

    suspend fun generateChapterQuiz(title: String, body: String): Result<ChapterQuizBundle> {
        return geminiRepo.generateChapterQuiz(title, body)
    }

    suspend fun requestPronunciationTip(
        target: String,
        spoken: String,
        inaccurateWords: List<String>
    ): String {
        return geminiRepo.generatePronunciationFeedback(target, spoken, inaccurateWords)
            .getOrElse { "حاول نطق الكلمات بوضوح وببطء أكبر مع التشديد على المقاطع الصوتية." }
    }

    fun generateErrorBasedMiniLessonNow() {
        viewModelScope.launch(vmExceptionHandler) {
            val topMistake = settings.value.mistakeCounts.maxByOrNull { it.value }?.key ?: "Grammar & Tenses"
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            showToast("جاري إعداد درس علاجي مخصص لنقطة ضعفك: $topMistake ...")
            val res = geminiRepo.generateErrorBasedMiniLesson(topMistake, emptyList(), level)
            res.onSuccess { entity ->
                roomDb.aiCreationsDao().insertMiniLesson(entity)
                showToast("✅ تم إنشاء درس علاجي جديد: ${entity.titleAr}")
            }.onFailure {
                showToast("تعذر توليد الدرس العلاجي: ${it.localizedMessage}")
            }
        }
    }

    fun resolveEffectiveGeminiApiKey(userSavedKey: String = settings.value.geminiApiKey): String {
        val userKey = userSavedKey.trim()
        if (userKey.isNotBlank() && !userKey.equals("your_api_key_here", ignoreCase = true)) {
            return userKey
        }
        return runCatching { BuildConfig.GEMINI_API_KEY.trim() }
            .getOrDefault("")
            .takeUnless { it.isBlank() || it.equals("your_api_key_here", ignoreCase = true) }
            .orEmpty()
    }

    suspend fun saveUserGeminiApiKey(rawKey: String) {
        val clean = rawKey.trim()
        settingsStore.update { it.copy(geminiApiKey = clean) }
        showToast(
            if (clean.isNotBlank()) "✅ تم حفظ مفتاح Gemini API في الإعدادات بنجاح"
            else "تم مسح مفتاح Gemini API المحفوظ"
        )
    }

    suspend fun executeSmartStudioPrompt(prompt: String): Result<SmartAiResult> {
        val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
        val effectiveKey = resolveEffectiveGeminiApiKey()
        val res = geminiRepo.executeSmartRequest(prompt, level, effectiveKey)
        res.onSuccess { smart ->
            when (smart) {
                is SmartAiResult.AppAction -> applyAppAction(smart.actionKey, smart.actionValue, smart.summaryAr)
                is SmartAiResult.CustomFlashcards -> saveSmartCreation("CUSTOM_FLASHCARDS", prompt, smart.titleEn, smart.titleAr, smart.rawJson)
                is SmartAiResult.InteractiveQuiz -> saveSmartCreation("INTERACTIVE_QUIZ", prompt, smart.titleEn, smart.titleAr, smart.rawJson)
                is SmartAiResult.AudioStory -> saveSmartCreation("AUDIO_STORY", prompt, smart.titleEn, smart.titleAr, smart.rawJson)
                is SmartAiResult.StudyPlan -> saveSmartCreation("STUDY_PLAN", prompt, smart.titleEn, smart.titleAr, smart.rawJson)
                is SmartAiResult.RoleplayScenario -> saveSmartCreation("ROLEPLAY_SCENARIO", prompt, smart.titleEn, smart.titleAr, smart.rawJson)
            }
            awardPracticeXp(20L, 2)
        }
        return res
    }

    private suspend fun saveSmartCreation(
        type: String,
        prompt: String,
        titleEn: String,
        titleAr: String,
        rawJson: String
    ) {
        roomDb.aiCreationsDao().insertAiCreation(
            SavedAiCreationEntity(
                id = "ai_${UUID.randomUUID().toString().take(10)}",
                actionType = type,
                prompt = prompt,
                titleAr = titleAr,
                titleEn = titleEn,
                payloadJson = rawJson
            )
        )
    }

    private suspend fun applyAppAction(key: String, value: String, summaryAr: String) {
        settingsStore.update { s ->
            when (key.lowercase()) {
                "set_dark_mode" -> s.copy(themeMode = ThemeMode.DARK)
                "set_light_mode" -> s.copy(themeMode = ThemeMode.LIGHT)
                "set_font_size" -> s.copy(readerFontSizeSp = (value.toIntOrNull() ?: 19).coerceIn(14, 24))
                "set_speech_speed" -> s.copy(speechSpeed = (value.toFloatOrNull() ?: 1.0f).coerceIn(0.70f, 1.30f))
                "toggle_silent_mode" -> s.copy(silentMode = value.equals("true", true))
                "set_shape_theme" -> s.copy(shapeTheme = AppShapeTheme.fromId(value), fluentThemeStyleId = "")
                "set_fluent_theme" -> {
                    val style = FluentThemeStyle.fromKey(value)
                    if (style != null) {
                        val mappedIcon = LiveIconManager.syncIconWithTheme(getApplication(), style)
                        s.copy(
                            fluentThemeStyleId = style.name,
                            themeMode = if (style.isDark) ThemeMode.DARK else ThemeMode.LIGHT,
                            shapeTheme = AppShapeThemeEngine.mapToShapeTheme(style),
                            launcherIcon = mappedIcon
                        )
                    } else s
                }
                else -> s
            }
        }
        showToast("✅ $summaryAr")
    }

    fun saveSmartFlashcardsToSrs(cards: List<SmartFlashcard>) {
        viewModelScope.launch {
            val entities = cards.map { c ->
                SpacedRepetitionEntity(
                    wordId = "smart_${c.word.lowercase().replace(" ", "_")}",
                    word = c.word,
                    phonetic = c.phonetic,
                    arabicMeaning = c.arabic,
                    exampleEn = c.exampleEn,
                    domain = "Smart Studio"
                )
            }
            roomDb.srsDao().upsertAll(entities)
            showToast("✅ تم حفظ ${entities.size} كلمة في المراجعة السياقية التلقائية")
        }
    }

    fun toggleSavedPlanStep(creationId: String, nextChecklistJson: String) {
        viewModelScope.launch {
            roomDb.aiCreationsDao().updateChecklistProgress(creationId, nextChecklistJson)
        }
    }

    fun deleteSavedAiCreation(creationId: String) {
        viewModelScope.launch {
            roomDb.aiCreationsDao().deleteAiCreation(creationId)
        }
    }

    fun selectFluentThemeStyle(style: FluentThemeStyle, syncLiveIcon: Boolean = true) {
        viewModelScope.launch {
            val targetIcon = if (syncLiveIcon) {
                LiveIconManager.syncIconWithTheme(getApplication(), style)
            } else null
            settingsStore.update { s ->
                s.copy(
                    fluentThemeStyleId = style.name,
                    themeMode = if (style.isDark) ThemeMode.DARK else ThemeMode.LIGHT,
                    shapeTheme = AppShapeThemeEngine.mapToShapeTheme(style),
                    launcherIcon = targetIcon ?: s.launcherIcon
                )
            }
            if (syncLiveIcon) {
                runCatching {
                    Toast.makeText(getApplication(), LiveIconManager.LIVE_ICON_TOAST_AR, Toast.LENGTH_SHORT).show()
                }
                showToast(LiveIconManager.LIVE_ICON_TOAST_AR)
            }
        }
    }

    fun selectLauncherIcon(option: LauncherIconOption) {
        viewModelScope.launch {
            settingsStore.update { it.copy(launcherIcon = option) }
            LiveIconManager.applyLauncherIcon(getApplication(), option)
            runCatching {
                Toast.makeText(getApplication(), LiveIconManager.LIVE_ICON_TOAST_AR, Toast.LENGTH_SHORT).show()
            }
            showToast(LiveIconManager.LIVE_ICON_TOAST_AR)
        }
    }

    fun reviewLocalVocabulary(vocabId: String, quality: Int) {
        viewModelScope.launch(vmExceptionHandler) {
            localCurriculumRepo.recordSm2Review(vocabId, quality)
            awardPracticeXp(if (quality >= 3) 12L else 5L, activityUnits = 1)
            if (quality >= 4) {
                recordStudyStatDelta(wordsDelta = 1)
            }
        }
    }

    fun toggleLocalVocabBookmark(vocabId: String, bookmarked: Boolean) {
        viewModelScope.launch(vmExceptionHandler) {
            localCurriculumRepo.toggleBookmark(vocabId, bookmarked)
        }
    }

    fun completeLocalGrammarLesson(lessonId: String) {
        viewModelScope.launch(vmExceptionHandler) {
            localCurriculumRepo.setLessonCompleted(lessonId, true)
            awardPracticeXp(25L)
        }
    }

    fun syncLocalCurriculumDelta() {
        viewModelScope.launch(vmExceptionHandler) {
            val res = localCurriculumRepo.syncDeltaFromFirestore()
            res.onSuccess { report ->
                if (report.totalInserted > 0) {
                    showToast("✅ تمت إضافة ${report.totalInserted} عنصر جديد دون مسح تقدمك")
                } else {
                    showToast("المنهج المحلي محدّث بالفعل (v${report.appliedVersion})")
                }
            }.onFailure {
                showToast("تعذر التحقق من التحديثات السحابية حالياً")
            }
        }
    }

    private fun notifyTelegramIfEnabled(message: String) {
        val s = settings.value
        if (s.notifyDbUpdates && s.telegramBotToken.isNotBlank() && s.telegramChatId.isNotBlank()) {
            viewModelScope.launch {
                ExternalLinksHelper.sendTelegramMessage(s.telegramBotToken, s.telegramChatId, message)
            }
        }
    }

    override fun onCleared() {
        ttsController.shutdown()
        translationEngine.close()
        userDataJobs.forEach { it.cancel() }
        connectivityCallback?.let { cb ->
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            runCatching { cm?.unregisterNetworkCallback(cb) }
        }
        super.onCleared()
    }
}
