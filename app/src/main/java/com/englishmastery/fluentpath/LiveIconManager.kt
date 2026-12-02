package com.englishmastery.fluentpath

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.example.data.LauncherIconOption
import com.example.ui.theme.FluentThemeStyle

private const val LIVE_ICON_TAG = "LiveIconManager"

/**
 * Manages the 8 dynamic adaptive launcher icons (<activity-alias>) safely using
 * context.packageName (com.englishmastery.fluentpath) + aliasSuffix and DONT_KILL_APP.
 */
object LiveIconManager {

    const val LIVE_ICON_TOAST_AR = "تم تفعيل الأيقونة الحية — ستتحدث على الشاشة الرئيسية خلال ثوانٍ"

    val ALL_ALIAS_SUFFIXES: List<String> = listOf(
        ".MainActivityDefault",
        ".MainActivitySky",
        ".MainActivityEmerald",
        ".MainActivityCyan",
        ".MainActivityPurple",
        ".MainActivityCopper",
        ".MainActivitySand",
        ".MainActivityMinimal"
    )

    fun iconOptionForTheme(style: FluentThemeStyle): LauncherIconOption = when (style) {
        FluentThemeStyle.MIDNIGHT_OBSIDIAN_GOLD,
        FluentThemeStyle.MONOCHROME_SLATE_AMBER -> LauncherIconOption.DEFAULT

        FluentThemeStyle.SKY_STONE_RIVER,
        FluentThemeStyle.OCEANIC_COBALT_CORAL,
        FluentThemeStyle.GAMIFIED_3D_PLAYFUL,
        FluentThemeStyle.MATERIAL_YOU_DYNAMIC,
        FluentThemeStyle.ARCTIC_FROST_INDIGO -> LauncherIconOption.SKY

        FluentThemeStyle.NORDIC_EARTH_SAGE,
        FluentThemeStyle.JAPANESE_ZEN_WABI_SABI,
        FluentThemeStyle.ROYAL_EMERALD_IVORY -> LauncherIconOption.EMERALD

        FluentThemeStyle.SCIFI_TECH_HUD -> LauncherIconOption.CYAN

        FluentThemeStyle.SPATIAL_GLASSMORPHISM,
        FluentThemeStyle.AURORA_COSMIC_DARK,
        FluentThemeStyle.CYBERPUNK_NEON_NIGHTS,
        FluentThemeStyle.SOFT_CLAYMORPHISM_3D -> LauncherIconOption.PURPLE

        FluentThemeStyle.GEOLOGICAL_OBSIDIAN_COPPER,
        FluentThemeStyle.TERRACOTTA_OLIVE_CLAY -> LauncherIconOption.COPPER

        FluentThemeStyle.EDITORIAL_WARM_PAPER,
        FluentThemeStyle.MODERN_NEO_BRUTALISM,
        FluentThemeStyle.VINTAGE_FIELD_GUIDE,
        FluentThemeStyle.DESERT_SANDSTONE_TURQUOISE -> LauncherIconOption.SAND

        FluentThemeStyle.APPLE_BENTO_GRID,
        FluentThemeStyle.BAUHAUS_GEOMETRIC,
        FluentThemeStyle.SWISS_GRID_TYPOGRAPHY -> LauncherIconOption.MINIMAL
    }

    fun applyIconAlias(context: Context, aliasSuffix: String): Boolean {
        val normalizedSuffix = if (aliasSuffix.startsWith(".")) aliasSuffix else ".$aliasSuffix"
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            // Enable target alias first, then disable others with DONT_KILL_APP so launcher stays responsive
            val targetName = ComponentName(pkg, "$pkg$normalizedSuffix")
            pm.setComponentEnabledSetting(
                targetName,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            ALL_ALIAS_SUFFIXES.forEach { suffix ->
                if (suffix != normalizedSuffix) {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, "$pkg$suffix"),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            true
        } catch (e: Exception) {
            Log.e(LIVE_ICON_TAG, "Failed switching launcher icon alias $normalizedSuffix: ${e.message}", e)
            false
        }
    }

    fun applyLauncherIcon(context: Context, option: LauncherIconOption): Boolean {
        return applyIconAlias(context, option.aliasSuffix)
    }

    fun syncIconWithTheme(context: Context, style: FluentThemeStyle): LauncherIconOption {
        val targetOption = iconOptionForTheme(style)
        applyLauncherIcon(context, targetOption)
        return targetOption
    }
}
