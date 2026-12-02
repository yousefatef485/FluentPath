package com.example

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.englishmastery.fluentpath.LiveIconManager
import com.example.data.AppSettings
import com.example.data.EnglishFontOption
import com.example.data.LauncherIconOption
import com.example.ui.screens.ThemeAndIconStudioScreen
import com.example.ui.theme.AppShapeThemeEngine
import com.example.ui.theme.FluentFontChoice
import com.example.ui.theme.FluentPathTheme
import com.example.ui.theme.FluentThemeStyle
import com.example.ui.theme.buildFluentTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ThemeAndTypographyEngineTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `all 24 fluent theme styles produce valid specs and color schemes`() {
        assertEquals(24, FluentThemeStyle.entries.size)
        FluentThemeStyle.entries.forEach { style ->
            val spec = AppShapeThemeEngine.getSpec(style)
            assertTrue(spec.tileTints.isNotEmpty())
            val (scheme, isDark) = AppShapeThemeEngine.colorSchemeForStyle(style)
            assertEquals(style.isDark, isDark)
            assertEquals(spec.primary, scheme.primary)
            val shapes = AppShapeThemeEngine.shapesForStyle(style)
            assertNotNull(shapes.medium)
        }
        assertEquals(FluentThemeStyle.SCIFI_TECH_HUD, FluentThemeStyle.fromKey("7"))
        assertEquals(FluentThemeStyle.ROYAL_EMERALD_IVORY, FluentThemeStyle.fromKey("ROYAL_EMERALD_IVORY"))
    }

    @Test
    fun `offline kufic and times typography presets are wired cleanly`() {
        assertEquals(EnglishFontOption.TINOS, EnglishFontOption.fromId("tinos"))
        FluentFontChoice.entries.forEach { choice ->
            val typo = buildFluentTypography(choice)
            assertNotNull(typo.bodyLarge.fontFamily)
            assertNotNull(typo.displayLarge.fontFamily)
        }
    }

    @Test
    fun `all 8 live adaptive icons map from 24 themes and update component states`() {
        assertEquals(8, LauncherIconOption.entries.size)
        assertEquals(8, LiveIconManager.ALL_ALIAS_SUFFIXES.size)
        assertEquals(LauncherIconOption.EMERALD, LiveIconManager.iconOptionForTheme(FluentThemeStyle.ROYAL_EMERALD_IVORY))
        assertEquals(LauncherIconOption.CYAN, LiveIconManager.iconOptionForTheme(FluentThemeStyle.SCIFI_TECH_HUD))
        assertEquals(LauncherIconOption.MINIMAL, LiveIconManager.iconOptionForTheme(FluentThemeStyle.SWISS_GRID_TYPOGRAPHY))
        assertEquals(LauncherIconOption.DEFAULT, LiveIconManager.iconOptionForTheme(FluentThemeStyle.MIDNIGHT_OBSIDIAN_GOLD))

        val context = ApplicationProvider.getApplicationContext<Application>()
        val switched = LiveIconManager.syncIconWithTheme(context, FluentThemeStyle.ROYAL_EMERALD_IVORY)
        assertEquals(LauncherIconOption.EMERALD, switched)
        val pm = context.packageManager
        val pkg = context.packageName
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            pm.getComponentEnabledSetting(ComponentName(pkg, "$pkg.MainActivityEmerald"))
        )
        assertEquals(
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            pm.getComponentEnabledSetting(ComponentName(pkg, "$pkg.MainActivityDefault"))
        )
    }

    @Test
    fun `theme studio renders 24-theme gallery and updates selection`() {
        var selectedStyle: FluentThemeStyle? = null

        composeTestRule.setContent {
            FluentPathTheme(
                settings = AppSettings(
                    fluentThemeStyleId = FluentThemeStyle.SKY_STONE_RIVER.name,
                    fluentFontChoiceId = FluentFontChoice.KUFIC_AND_TIMES.name
                )
            ) {
                ThemeAndIconStudioScreen(
                    settings = AppSettings(
                        fluentThemeStyleId = FluentThemeStyle.SKY_STONE_RIVER.name,
                        fluentFontChoiceId = FluentFontChoice.KUFIC_AND_TIMES.name
                    ),
                    onSelectShapeTheme = {},
                    onSelectFluentStyle = { selectedStyle = it },
                    onSelectFontChoice = {},
                    onSelectLauncherIcon = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("fluent_theme_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fluent_theme_2").performClick()
        assertEquals(FluentThemeStyle.APPLE_BENTO_GRID, selectedStyle)
        composeTestRule.onNodeWithTag("fluent_theme_filter_dark").performClick()
        composeTestRule.onNodeWithTag("fluent_theme_3").assertIsDisplayed()
    }
}
