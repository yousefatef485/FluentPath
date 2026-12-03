package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AppSettings
import com.example.data.ArabicFontOption
import com.example.data.EnglishFontOption
import com.example.data.ThemeMode

val FluentPathShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FluentPathTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val activeFluentStyle = remember(settings.fluentThemeStyleId) {
        FluentThemeStyle.fromKey(settings.fluentThemeStyleId)
    }

    val (colorScheme, isSchemeDark) = if (activeFluentStyle != null) {
        AppShapeThemeEngine.colorSchemeForStyle(activeFluentStyle)
    } else {
        AppShapeThemeEngine.resolveCombinedColorScheme(
            appTheme = settings.appTheme,
            shapeTheme = settings.shapeTheme,
            darkModeActive = useDark
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isSchemeDark
                controller.isAppearanceLightNavigationBars = !isSchemeDark
            }
        }
    }

    val config = LocalConfiguration.current
    val currentLocale = config.locales[0]
    val isArabicUi = currentLocale?.language?.startsWith("ar", ignoreCase = true) == true
    val context = LocalContext.current

    val fontChoice = remember(settings.fluentFontChoiceId) {
        FluentFontChoice.fromKey(settings.fluentFontChoiceId)
    }
    val arabicFamily = when (fontChoice) {
        FluentFontChoice.KUFIC_AND_TIMES, FluentFontChoice.ARABIC_KUFIC -> NotoKufiFamily
        FluentFontChoice.TIMES_NEW_ROMAN -> CairoFamily
        FluentFontChoice.SYSTEM_MODERN -> FontFamily.Default
        null -> arabicFontFamilyFor(settings.arabicFont)
    }
    val englishFamily = when (fontChoice) {
        FluentFontChoice.KUFIC_AND_TIMES, FluentFontChoice.TIMES_NEW_ROMAN -> TinosFamily
        FluentFontChoice.ARABIC_KUFIC -> PlusJakartaFamily
        FluentFontChoice.SYSTEM_MODERN -> FontFamily.Default
        null -> englishFontFamilyFor(settings.englishFont)
    }

    val isKuficAndTimesActive = fontChoice == FluentFontChoice.KUFIC_AND_TIMES ||
        (fontChoice == null && settings.arabicFont == ArabicFontOption.NOTO_KUFI && settings.englishFont == EnglishFontOption.TINOS)

    val primaryUiFamily = remember(fontChoice, arabicFamily, englishFamily, isArabicUi, isKuficAndTimesActive) {
        when {
            isKuficAndTimesActive -> resolveKuficAndTimesFontFamily(context, isArabicUi)
            fontChoice == FluentFontChoice.SYSTEM_MODERN -> FontFamily.Default
            isArabicUi -> arabicFamily
            else -> englishFamily
        }
    }

    val typoConfig = FluentTypographyConfig(
        arabicFontFamily = arabicFamily,
        englishFontFamily = englishFamily,
        fontScale = settings.fontSizePreset.scale,
        readerFontSizeSp = settings.readerFontSizeSp,
        lineHeightMultiplier = settings.lineSpacingPreset.multiplier,
        showIpa = settings.showIpa,
        challengeMode = settings.challengeMode,
        isArabicUi = isArabicUi
    )

    val typography = buildFluentTypography(
        uiFamily = primaryUiFamily,
        scale = settings.fontSizePreset.scale,
        lineMult = settings.lineSpacingPreset.multiplier
    )

    val activeShapes = if (activeFluentStyle != null) {
        AppShapeThemeEngine.shapesForStyle(activeFluentStyle)
    } else {
        AppShapeThemeEngine.shapesFor(settings.shapeTheme)
    }

    // Force RTL when the app locale is Arabic instead of relying on the platform default.
    val layoutDirection = if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalFluentTypographyConfig provides typoConfig,
        LocalShapeTheme provides settings.shapeTheme,
        LocalFluentThemeStyle provides activeFluentStyle
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = activeShapes,
            content = content
        )
    }
}
