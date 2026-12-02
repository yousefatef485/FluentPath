package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.example.data.LauncherIconOption

private const val ICON_TAG = "DynamicIconManager"

/**
 * Switches Android launcher icon dynamically via <activity-alias> PackageManager states.
 */
object DynamicIconManager {

    fun applyLauncherIcon(context: Context, option: LauncherIconOption): Boolean {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            LauncherIconOption.entries.forEach { entry ->
                val state = if (entry == option) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, entry.aliasClass),
                    state,
                    PackageManager.DONT_KILL_APP
                )
            }
            true
        } catch (e: Exception) {
            Log.e(ICON_TAG, "Failed switching launcher icon: ${e.message}", e)
            false
        }
    }
}
