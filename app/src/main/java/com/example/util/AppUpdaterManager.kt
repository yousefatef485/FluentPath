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
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

private const val UPDATER_TAG = "AppUpdaterManager"

/**
 * Handles in-app APK updates downloaded via Android DownloadManager and installed
 * cleanly via FileProvider + REQUEST_INSTALL_PACKAGES.
 */
object AppUpdaterManager {

    fun downloadAndInstallApk(
        context: Context,
        downloadUrl: String,
        versionName: String
    ) {
        val cleanUrl = downloadUrl.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            Toast.makeText(context, "رابط التحديث غير صالح", Toast.LENGTH_SHORT).show()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            Toast.makeText(
                context,
                "يرجى السماح بتثبيت التطبيقات من هذا المصدر ثم أعد المحاولة",
                Toast.LENGTH_LONG
            ).show()
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(settingsIntent) }
            return
        }

        try {
            val fileName = "FluentPath-v${versionName.replace(Regex("[^0-9A-Za-z._-]"), "_")}.apk"
            val destDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.cacheDir
            val destFile = File(destDir, fileName)
            if (destFile.exists()) destFile.delete()

            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            if (dm == null) {
                ExternalLinksHelper.openUrl(context, cleanUrl)
                return
            }

            val req = DownloadManager.Request(Uri.parse(cleanUrl))
                .setTitle("FluentPath v$versionName")
                .setDescription("جاري تحميل تحديث FluentPath…")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationUri(Uri.fromFile(destFile))
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val downloadId = dm.enqueue(req)
            Toast.makeText(context, "بدأ تحميل التحديث v$versionName في الخلفية…", Toast.LENGTH_LONG).show()

            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    val finishedId = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                    if (finishedId == downloadId) {
                        runCatching { context.applicationContext.unregisterReceiver(this) }
                        if (destFile.exists() && destFile.length() > 1024L) {
                            launchApkInstaller(context.applicationContext, destFile)
                        } else {
                            ExternalLinksHelper.openUrl(context, cleanUrl)
                        }
                    }
                }
            }
            ContextCompat.registerReceiver(
                context.applicationContext,
                receiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_EXPORTED
            )
        } catch (e: Exception) {
            Log.e(UPDATER_TAG, "Download/Install failed: ${e.message}", e)
            ExternalLinksHelper.openUrl(context, cleanUrl)
        }
    }

    private fun launchApkInstaller(context: Context, apkFile: File) {
        try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
        } catch (e: Exception) {
            Log.e(UPDATER_TAG, "Failed launching APK installer: ${e.message}", e)
        }
    }
}
