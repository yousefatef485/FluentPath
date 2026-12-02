package com.example.util

import android.content.Context
import com.example.data.LauncherIconOption
import com.englishmastery.fluentpath.LiveIconManager

/**
 * Compatibility facade delegating to [com.englishmastery.fluentpath.LiveIconManager].
 */
object DynamicIconManager {

    fun applyLauncherIcon(context: Context, option: LauncherIconOption): Boolean {
        return LiveIconManager.applyLauncherIcon(context, option)
    }
}
