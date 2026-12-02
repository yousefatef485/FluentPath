package com.example.util

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val GH_UPDATER_TAG = "GitHubAppUpdater"

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val versionCode: Int,
    val releaseNotes: String,
    val downloadUrl: String,
    val apkSizeBytes: Long
) {
    val apkSizeMbFormatted: String
        get() = if (apkSizeBytes > 0L) {
            String.format(Locale.US, "%.1f MB", apkSizeBytes / (1024.0 * 1024.0))
        } else {
            "—"
        }
}

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data object Checking : UpdateDownloadState
    data class PermissionRequired(val release: GitHubReleaseInfo) : UpdateDownloadState
    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateDownloadState
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

/**
 * Self-contained GitHub Releases OTA updater for FluentPath.
 * Checks https://api.github.com/repos/yousefatef485/FluentPath/releases/latest
 * via [HttpURLConnection], downloads the signed `.apk` via [DownloadManager] while streaming
 * 0..100% progress via [StateFlow], and triggers Android package installation via [FileProvider].
 */
class GitHubAppUpdater(private val context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    private val _downloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val downloadState: StateFlow<UpdateDownloadState> = _downloadState.asStateFlow()

    suspend fun checkLatestRelease(): Result<GitHubReleaseInfo?> = withContext(Dispatchers.IO) {
        _downloadState.value = UpdateDownloadState.Checking
        var conn: HttpURLConnection? = null
        try {
            val url = URL(LATEST_RELEASE_API_URL)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "FluentPath-Android/${BuildConfig.VERSION_NAME}")
            }

            val code = conn.responseCode
            if (code == 404) {
                _downloadState.value = UpdateDownloadState.Idle
                return@withContext Result.success(null)
            }
            if (code !in 200..299) {
                val errBody = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
                val msg = "تعذر الاتصال بخادم التحديثات (HTTP $code)"
                Log.w(GH_UPDATER_TAG, "GitHub API error $code: $errBody")
                _downloadState.value = UpdateDownloadState.Error(msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val bodyText = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)
            val tagName = json.optString("tag_name").trim()
            val changelog = json.optString("body").trim()
            val assets = json.optJSONArray("assets")

            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val dl = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) || dl.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = dl
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            if (tagName.isBlank() || apkUrl.isBlank()) {
                _downloadState.value = UpdateDownloadState.Idle
                return@withContext Result.success(null)
            }

            val remoteVersionName = normalizeVersionName(tagName)
            val remoteBuildCode = extractBuildCode(remoteVersionName)
            val release = GitHubReleaseInfo(
                tagName = tagName,
                versionName = remoteVersionName,
                versionCode = remoteBuildCode,
                releaseNotes = changelog.ifBlank { "تحسينات في الأداء وإصلاحات عامة." },
                downloadUrl = apkUrl,
                apkSizeBytes = apkSize
            )

            _downloadState.value = UpdateDownloadState.Idle
            val hasNewerUpdate = isNewerThanCurrent(
                remoteVersionName = remoteVersionName,
                remoteBuildCode = remoteBuildCode,
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE
            )
            Result.success(if (hasNewerUpdate) release else null)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(GH_UPDATER_TAG, "Failed checking GitHub releases: ${e.message}", e)
            val msg = "تعذر التحقق من التحديثات. تحقق من اتصال الإنترنت."
            _downloadState.value = UpdateDownloadState.Error(msg)
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallUnknownAppsSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { appContext.startActivity(intent) }
        }
    }

    fun downloadAndInstall(release: GitHubReleaseInfo) {
        val cleanUrl = release.downloadUrl.trim()
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
            _downloadState.value = UpdateDownloadState.Error("رابط ملف التحديث غير صالح.")
            return
        }

        if (!canRequestPackageInstalls()) {
            _downloadState.value = UpdateDownloadState.PermissionRequired(release)
            openInstallUnknownAppsSettings()
            return
        }

        val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (dm == null) {
            ExternalLinksHelper.openUrl(appContext, cleanUrl)
            _downloadState.value = UpdateDownloadState.Idle
            return
        }

        try {
            monitorJob?.cancel()
            val destDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: appContext.cacheDir
            if (!destDir.exists()) destDir.mkdirs()
            val destFile = File(destDir, APK_FILE_NAME)
            if (destFile.exists()) destFile.delete()

            val request = DownloadManager.Request(Uri.parse(cleanUrl))
                .setTitle("FluentPath v${release.versionName}")
                .setDescription("جاري تحميل تحديث FluentPath…")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationUri(Uri.fromFile(destFile))
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val downloadId = dm.enqueue(request)
            _downloadState.value = UpdateDownloadState.Downloading(
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes
            )

            val installerLaunched = AtomicBoolean(false)
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    val finishedId = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                    if (finishedId == downloadId) {
                        runCatching { appContext.unregisterReceiver(this) }
                        if (destFile.exists() && destFile.length() > 1024L && installerLaunched.compareAndSet(false, true)) {
                            _downloadState.value = UpdateDownloadState.ReadyToInstall(destFile)
                            launchApkInstaller(destFile)
                        }
                    }
                }
            }

            ContextCompat.registerReceiver(
                appContext,
                receiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_EXPORTED
            )

            monitorJob = scope.launch {
                val query = DownloadManager.Query().setFilterById(downloadId)
                while (isActive) {
                    val cursor = runCatching { dm.query(query) }.getOrNull()
                    if (cursor != null) {
                        cursor.use { c ->
                            if (c.moveToFirst()) {
                                val statusIdx = c.getColumnIndex(DownloadManager.COLUMN_STATUS)
                                val downloadedIdx = c.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                                val totalIdx = c.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                                val status = if (statusIdx >= 0) c.getInt(statusIdx) else DownloadManager.STATUS_PENDING
                                val downloaded = if (downloadedIdx >= 0) c.getLong(downloadedIdx) else 0L
                                val totalRaw = if (totalIdx >= 0) c.getLong(totalIdx) else -1L
                                val total = if (totalRaw > 0L) totalRaw else release.apkSizeBytes

                                when (status) {
                                    DownloadManager.STATUS_SUCCESSFUL -> {
                                        if (installerLaunched.compareAndSet(false, true)) {
                                            runCatching { appContext.unregisterReceiver(receiver) }
                                            _downloadState.value = UpdateDownloadState.Downloading(100, total, total)
                                            if (destFile.exists() && destFile.length() > 1024L) {
                                                _downloadState.value = UpdateDownloadState.ReadyToInstall(destFile)
                                                withContext(Dispatchers.Main) {
                                                    launchApkInstaller(destFile)
                                                }
                                            } else {
                                                _downloadState.value = UpdateDownloadState.Error("ملف التحديث غير مكتمل.")
                                            }
                                        }
                                        return@launch
                                    }

                                    DownloadManager.STATUS_FAILED -> {
                                        runCatching { appContext.unregisterReceiver(receiver) }
                                        _downloadState.value = UpdateDownloadState.Error("فشل تحميل ملف التحديث من GitHub.")
                                        return@launch
                                    }

                                    else -> {
                                        val pct = if (total > 0L) {
                                            ((downloaded * 100L) / total).toInt().coerceIn(0, 99)
                                        } else {
                                            0
                                        }
                                        _downloadState.value = UpdateDownloadState.Downloading(
                                            progressPercent = pct,
                                            downloadedBytes = downloaded,
                                            totalBytes = total
                                        )
                                    }
                                }
                            }
                        }
                    }
                    delay(250L)
                }
            }
        } catch (e: Exception) {
            Log.e(GH_UPDATER_TAG, "Download/Install failed: ${e.message}", e)
            _downloadState.value = UpdateDownloadState.Error("تعذر بدء التحميل: ${e.localizedMessage ?: "خطأ غير معروف"}")
        }
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        return try {
            val contentUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            appContext.startActivity(installIntent)
            true
        } catch (e: Exception) {
            Log.e(GH_UPDATER_TAG, "Failed launching APK installer: ${e.message}", e)
            _downloadState.value = UpdateDownloadState.Error("تعذر فتح مثبّت التطبيقات. حاول فتح $APK_FILE_NAME من مجلد التنزيلات.")
            false
        }
    }

    fun resetState() {
        monitorJob?.cancel()
        _downloadState.value = UpdateDownloadState.Idle
    }

    companion object {
        const val LATEST_RELEASE_API_URL =
            "https://api.github.com/repos/yousefatef485/FluentPath/releases/latest"
        const val APK_FILE_NAME = "FluentPath-latest.apk"

        fun normalizeVersionName(tagName: String): String {
            return tagName.trim()
                .removePrefix("v")
                .removePrefix("V")
                .trim()
        }

        fun extractBuildCode(tagOrVersion: String): Int {
            val normalized = normalizeVersionName(tagOrVersion)
            val parts = Regex("\\d+").findAll(normalized).mapNotNull { it.value.toIntOrNull() }.toList()
            return when {
                parts.size >= 3 -> parts.last()
                parts.isNotEmpty() -> parts.last()
                else -> 0
            }
        }

        fun isNewerThanCurrent(
            remoteVersionName: String,
            remoteBuildCode: Int,
            currentVersionName: String,
            currentVersionCode: Int
        ): Boolean {
            if (remoteBuildCode > currentVersionCode) return true
            val remoteParts = Regex("\\d+").findAll(normalizeVersionName(remoteVersionName))
                .mapNotNull { it.value.toIntOrNull() }.toList()
            val currentParts = Regex("\\d+").findAll(normalizeVersionName(currentVersionName))
                .mapNotNull { it.value.toIntOrNull() }.toList()
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }
    }
}
