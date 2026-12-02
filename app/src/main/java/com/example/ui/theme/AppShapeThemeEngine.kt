package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AppShapeTheme
import com.example.data.AppThemeOption
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ShapeThemeSpec(
    val shapeTheme: AppShapeTheme,
    val shapes: Shapes,
    val borderWidth: Dp,
    val borderColor: Color,
    val glowAccent: Color,
    val surfaceTint: Color
)

val LocalShapeTheme = staticCompositionLocalOf { AppShapeTheme.CLASSIC }

object AppShapeThemeEngine {

    fun shapesFor(theme: AppShapeTheme): Shapes = when (theme) {
        AppShapeTheme.STONE -> Shapes(
            small = CutCornerShape(8.dp),
            medium = CutCornerShape(14.dp),
            large = CutCornerShape(18.dp),
            extraLarge = CutCornerShape(24.dp)
        )
        AppShapeTheme.RIVER -> Shapes(
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(topStart = 24.dp, topEnd = 10.dp, bottomEnd = 24.dp, bottomStart = 10.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(34.dp)
        )
        AppShapeTheme.CRYSTAL -> Shapes(
            small = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
            medium = CutCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomEnd = 18.dp, bottomStart = 6.dp),
            large = CutCornerShape(22.dp),
            extraLarge = CutCornerShape(26.dp)
        )
        AppShapeTheme.NATURE -> Shapes(
            small = RoundedCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp),
            medium = RoundedCornerShape(topStart = 22.dp, bottomEnd = 22.dp, topEnd = 8.dp, bottomStart = 8.dp),
            large = RoundedCornerShape(26.dp),
            extraLarge = RoundedCornerShape(32.dp)
        )
        AppShapeTheme.OBSIDIAN_GOLD -> Shapes(
            small = CutCornerShape(4.dp),
            medium = CutCornerShape(8.dp),
            large = CutCornerShape(12.dp),
            extraLarge = CutCornerShape(16.dp)
        )
        AppShapeTheme.CLASSIC -> Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )
    }

    fun resolveCombinedColorScheme(
        appTheme: AppThemeOption,
        shapeTheme: AppShapeTheme,
        darkModeActive: Boolean
    ): Pair<ColorScheme, Boolean> {
        return when (shapeTheme) {
            AppShapeTheme.STONE -> if (darkModeActive) {
                darkColorScheme(
                    primary = Color(0xFFD6A87C),
                    onPrimary = Color(0xFF281A0D),
                    primaryContainer = Color(0xFF473A2C),
                    onPrimaryContainer = Color(0xFFF6E7D7),
                    secondary = Color(0xFFB59E84),
                    onSecondary = Color(0xFF251D15),
                    background = Color(0xFF1A1714),
                    onBackground = Color(0xFFF5EFE6),
                    surface = Color(0xFF25211C),
                    onSurface = Color(0xFFF5EFE6),
                    surfaceVariant = Color(0xFF332D26),
                    onSurfaceVariant = Color(0xFFD0C3B4),
                    outline = Color(0xFF7D6B57),
                    outlineVariant = Color(0xFF4B4136)
                ) to true
            } else {
                lightColorScheme(
                    primary = Color(0xFF7C5836),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFEADBC8),
                    onPrimaryContainer = Color(0xFF3E2914),
                    secondary = Color(0xFF5D6658),
                    onSecondary = Color.White,
                    background = Color(0xFFF5F0E8),
                    onBackground = Color(0xFF2C241B),
                    surface = Color(0xFFFAF6EE),
                    onSurface = Color(0xFF2C241B),
                    surfaceVariant = Color(0xFFE8DFD1),
                    onSurfaceVariant = Color(0xFF5C4F40),
                    outline = Color(0xFFA39079),
                    outlineVariant = Color(0xFFD8CCB9)
                ) to false
            }
            AppShapeTheme.RIVER -> if (darkModeActive) {
                darkColorScheme(
                    primary = Color(0xFF22D3EE),
                    onPrimary = Color(0xFF002730),
                    primaryContainer = Color(0xFF0B4958),
                    onPrimaryContainer = Color(0xFFCFFAFE),
                    secondary = Color(0xFF38BDF8),
                    onSecondary = Color(0xFF042438),
                    background = Color(0xFF041C24),
                    onBackground = Color(0xFFE6FAFE),
                    surface = Color(0xFF082935),
                    onSurface = Color(0xFFE6FAFE),
                    surfaceVariant = Color(0xFF0E3949),
                    onSurfaceVariant = Color(0xFF99E2EE),
                    outline = Color(0xFF165F73),
                    outlineVariant = Color(0xFF124656)
                ) to true
            } else {
                lightColorScheme(
                    primary = Color(0xFF0E7490),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFCFFAFE),
                    onPrimaryContainer = Color(0xFF083344),
                    secondary = Color(0xFF0284C7),
                    onSecondary = Color.White,
                    background = Color(0xFFECFDFD),
                    onBackground = Color(0xFF062C38),
                    surface = Color(0xFFFFFFFF),
                    onSurface = Color(0xFF062C38),
                    surfaceVariant = Color(0xFFD8F6FA),
                    onSurfaceVariant = Color(0xFF155E75),
                    outline = Color(0xFF5BC5D9),
                    outlineVariant = Color(0xFFA5E8F2)
                ) to false
            }
            AppShapeTheme.CRYSTAL -> if (darkModeActive) {
                darkColorScheme(
                    primary = Color(0xFF818CF8),
                    onPrimary = Color(0xFF121542),
                    primaryContainer = Color(0xFF262B70),
                    onPrimaryContainer = Color(0xFFE0E7FF),
                    secondary = Color(0xFF38BDF8),
                    onSecondary = Color(0xFF05243A),
                    background = Color(0xFF090E1E),
                    onBackground = Color(0xFFEEF2FF),
                    surface = Color(0xFF121932),
                    onSurface = Color(0xFFEEF2FF),
                    surfaceVariant = Color(0xFF1D274C),
                    onSurfaceVariant = Color(0xFFA5B4FC),
                    outline = Color(0xFF4F46E5),
                    outlineVariant = Color(0xFF2E3A6B)
                ) to true
            } else {
                lightColorScheme(
                    primary = Color(0xFF4338CA),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFE0E7FF),
                    onPrimaryContainer = Color(0xFF1E1B4B),
                    secondary = Color(0xFF0284C7),
                    onSecondary = Color.White,
                    background = Color(0xFFF3F6FF),
                    onBackground = Color(0xFF131936),
                    surface = Color(0xFFFFFFFF),
                    onSurface = Color(0xFF131936),
                    surfaceVariant = Color(0xFFE6ECFF),
                    onSurfaceVariant = Color(0xFF3B4372),
                    outline = Color(0xFF818CF8),
                    outlineVariant = Color(0xFFC7D2FE)
                ) to false
            }
            AppShapeTheme.NATURE -> if (darkModeActive) {
                darkColorScheme(
                    primary = Color(0xFF4ADE80),
                    onPrimary = Color(0xFF052E14),
                    primaryContainer = Color(0xFF1B4328),
                    onPrimaryContainer = Color(0xFFD9F9E3),
                    secondary = Color(0xFFD97706),
                    onSecondary = Color(0xFF2C1600),
                    background = Color(0xFF121811),
                    onBackground = Color(0xFFEDF7EA),
                    surface = Color(0xFF1A2318),
                    onSurface = Color(0xFFEDF7EA),
                    surfaceVariant = Color(0xFF253222),
                    onSurfaceVariant = Color(0xFFA7D7AD),
                    outline = Color(0xFF4B7C55),
                    outlineVariant = Color(0xFF314D35)
                ) to true
            } else {
                lightColorScheme(
                    primary = Color(0xFF15803D),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFDCFCE7),
                    onPrimaryContainer = Color(0xFF14532D),
                    secondary = Color(0xFFA16207),
                    onSecondary = Color.White,
                    background = Color(0xFFF4F7EE),
                    onBackground = Color(0xFF1E2B1A),
                    surface = Color(0xFFFDFCF7),
                    onSurface = Color(0xFF1E2B1A),
                    surfaceVariant = Color(0xFFE4EDDB),
                    onSurfaceVariant = Color(0xFF3E5636),
                    outline = Color(0xFF84A978),
                    outlineVariant = Color(0xFFC5D8B9)
                ) to false
            }
            AppShapeTheme.OBSIDIAN_GOLD -> darkColorScheme(
                primary = Color(0xFFD4AF37),
                onPrimary = Color(0xFF1B1400),
                primaryContainer = Color(0xFF3B2E0D),
                onPrimaryContainer = Color(0xFFFFEBA8),
                secondary = Color(0xFFF5D061),
                onSecondary = Color(0xFF221800),
                tertiary = Color(0xFFE2E8F0),
                onTertiary = Color(0xFF0F172A),
                background = Color(0xFF09090B),
                onBackground = Color(0xFFFAF6EC),
                surface = Color(0xFF141417),
                onSurface = Color(0xFFFAF6EC),
                surfaceVariant = Color(0xFF211F1A),
                onSurfaceVariant = Color(0xFFE5C878),
                outline = Color(0xFFD4AF37),
                outlineVariant = Color(0xFF4D3F16)
            ) to true
            AppShapeTheme.CLASSIC -> resolveColorScheme(appTheme, darkModeActive)
        }
    }

    fun specFor(theme: AppShapeTheme, colorScheme: ColorScheme): ShapeThemeSpec {
        val (width, borderColor, glow) = when (theme) {
            AppShapeTheme.STONE -> Triple(2.dp, colorScheme.outline, Color(0xFFD4A373))
            AppShapeTheme.RIVER -> Triple(1.2.dp, colorScheme.primary.copy(alpha = 0.40f), Color(0xFF22D3EE))
            AppShapeTheme.CRYSTAL -> Triple(1.5.dp, Color(0xFF818CF8).copy(alpha = 0.65f), Color(0xFF38BDF8))
            AppShapeTheme.NATURE -> Triple(1.2.dp, Color(0xFF6B8E23).copy(alpha = 0.50f), Color(0xFF4ADE80))
            AppShapeTheme.OBSIDIAN_GOLD -> Triple(1.5.dp, Color(0xFFD4AF37).copy(alpha = 0.80f), Color(0xFFF5D061))
            AppShapeTheme.CLASSIC -> Triple(1.dp, colorScheme.outlineVariant, colorScheme.primary)
        }
        return ShapeThemeSpec(
            shapeTheme = theme,
            shapes = shapesFor(theme),
            borderWidth = width,
            borderColor = borderColor,
            glowAccent = glow,
            surfaceTint = colorScheme.surface
        )
    }
}

/**
 * Procedural 0MB Compose Canvas ambient background aligned with the selected AppShapeTheme.
 */
@Composable
fun AppThemedBackground(
    shapeTheme: AppShapeTheme,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val transition = rememberInfiniteTransition(label = "theme_bg_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_phase"
    )
    val sweep by transition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_sweep"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (shapeTheme) {
                AppShapeTheme.RIVER -> {
                    // Flowing animated river waves at top & bottom
                    for (layer in 0..2) {
                        val path = Path()
                        val baseY = h * (0.76f + layer * 0.08f)
                        val amp = 18f + layer * 8f
                        path.moveTo(0f, h)
                        path.lineTo(0f, baseY)
                        var x = 0f
                        while (x <= w + 24f) {
                            val y = baseY + sin((x / w) * 2 * PI + phase + layer * 1.1).toFloat() * amp
                            path.lineTo(x, y)
                            x += 24f
                        }
                        path.lineTo(w, h)
                        path.close()
                        drawPath(
                            path = path,
                            color = primary.copy(alpha = 0.05f + layer * 0.03f)
                        )
                    }
                }
                AppShapeTheme.CRYSTAL -> {
                    // Polygonal refracting light beams
                    val facet1 = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w * 0.65f, 0f)
                        lineTo(w * 0.25f, h * 0.42f)
                        close()
                    }
                    drawPath(facet1, color = primary.copy(alpha = 0.06f))
                    val beamX = w * sweep
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(Color.Transparent, Color(0xFF38BDF8).copy(alpha = 0.14f), Color.Transparent),
                            start = Offset(beamX - 180f, 0f),
                            end = Offset(beamX + 180f, h)
                        ),
                        start = Offset(beamX - 140f, 0f),
                        end = Offset(beamX + 140f, h),
                        strokeWidth = 110f
                    )
                }
                AppShapeTheme.STONE -> {
                    // Subtle carved mineral strata lines
                    val rockColor = primary.copy(alpha = 0.06f)
                    for (i in 1..4) {
                        val y = h * (0.18f * i)
                        val path = Path().apply {
                            moveTo(0f, y)
                            lineTo(w * 0.35f, y - 14f)
                            lineTo(w * 0.68f, y + 10f)
                            lineTo(w, y - 6f)
                        }
                        drawPath(path, color = rockColor, style = Stroke(width = 2.5f))
                    }
                }
                AppShapeTheme.NATURE -> {
                    // Soft organic botanical circles
                    drawCircle(
                        color = primary.copy(alpha = 0.07f),
                        radius = w * 0.36f,
                        center = Offset(w * 0.88f, h * (0.12f + 0.015f * sin(phase)))
                    )
                    drawCircle(
                        color = Color(0xFFA16207).copy(alpha = 0.05f),
                        radius = w * 0.42f,
                        center = Offset(w * 0.10f, h * (0.88f + 0.015f * cos(phase)))
                    )
                }
                AppShapeTheme.OBSIDIAN_GOLD -> {
                    // Subtle diagonal metallic gold sheen & dust points
                    val gold = Color(0xFFD4AF37)
                    val shineX = w * sweep
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(Color.Transparent, gold.copy(alpha = 0.10f), Color.Transparent),
                            start = Offset(shineX - 160f, 0f),
                            end = Offset(shineX + 160f, h)
                        ),
                        start = Offset(shineX - 120f, 0f),
                        end = Offset(shineX + 120f, h),
                        strokeWidth = 90f
                    )
                    drawCircle(
                        color = gold.copy(alpha = 0.16f + 0.08f * sin(phase)),
                        radius = 4f,
                        center = Offset(w * 0.82f, h * 0.16f)
                    )
                    drawCircle(
                        color = gold.copy(alpha = 0.14f + 0.08f * cos(phase)),
                        radius = 3f,
                        center = Offset(w * 0.22f, h * 0.72f)
                    )
                }
                AppShapeTheme.CLASSIC -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(primary.copy(alpha = 0.07f), Color.Transparent),
                            center = Offset(w * 0.85f, h * 0.08f),
                            radius = w * 0.55f
                        ),
                        radius = w * 0.55f,
                        center = Offset(w * 0.85f, h * 0.08f)
                    )
                }
            }
        }
        content()
    }
}

@Composable
fun AppThemedCard(
    shapeTheme: AppShapeTheme = LocalShapeTheme.current,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    tonalElevation: Dp = if (shapeTheme == AppShapeTheme.STONE || shapeTheme == AppShapeTheme.OBSIDIAN_GOLD) 4.dp else 1.dp,
    content: @Composable () -> Unit
) {
    val spec = AppShapeThemeEngine.specFor(shapeTheme, MaterialTheme.colorScheme)
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (shapeTheme == AppShapeTheme.CRYSTAL) containerColor.copy(alpha = 0.88f) else containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
        shadowElevation = if (shapeTheme == AppShapeTheme.STONE) 4.dp else 1.dp,
        border = BorderStroke(spec.borderWidth, spec.borderColor),
        content = content
    )
}
