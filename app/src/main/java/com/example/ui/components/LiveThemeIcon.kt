package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class LiveIconKind {
    STREAK_FLAME,
    AUDIO_EQUALIZER,
    BOOK_FLIP,
    AI_COMPASS_STAR,
    CRYSTAL_PRISM,
    RIVER_DROP
}

/**
 * 0MB procedural Compose Canvas animated icon system.
 */
@Composable
fun LiveThemeIcon(
    kind: LiveIconKind,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    active: Boolean = true,
    contentDescription: String = kind.name
) {
    val transition = rememberInfiniteTransition(label = "live_icon_${kind.name}")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val w = this.size.width
        val h = this.size.height
        val t = if (active) pulse else 0.35f

        when (kind) {
            LiveIconKind.STREAK_FLAME -> {
                val scaleTop = h * (0.08f + (1f - t) * 0.08f)
                val outer = Path().apply {
                    moveTo(w * 0.50f, scaleTop)
                    cubicTo(w * 0.85f, h * 0.38f, w * 0.86f, h * 0.86f, w * 0.50f, h * 0.94f)
                    cubicTo(w * 0.14f, h * 0.86f, w * 0.15f, h * 0.38f, w * 0.50f, scaleTop)
                    close()
                }
                drawPath(outer, color = Color(0xFFF97316))
                val inner = Path().apply {
                    moveTo(w * 0.50f, h * (0.38f + (1f - t) * 0.06f))
                    cubicTo(w * 0.68f, h * 0.56f, w * 0.68f, h * 0.82f, w * 0.50f, h * 0.88f)
                    cubicTo(w * 0.32f, h * 0.82f, w * 0.32f, h * 0.56f, w * 0.50f, h * (0.38f + (1f - t) * 0.06f))
                    close()
                }
                drawPath(inner, color = Color(0xFFFDE047))
            }

            LiveIconKind.AUDIO_EQUALIZER -> {
                val barCount = 4
                val barWidth = w / (barCount * 2f)
                for (i in 0 until barCount) {
                    val phase = (t + i * 0.25f) % 1f
                    val amp = if (active) (0.28f + 0.64f * kotlin.math.abs(sin(phase * PI)).toFloat()) else 0.3f
                    val barH = h * amp
                    val left = w * (0.14f + i * 0.21f)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(left, (h - barH) / 2f),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }

            LiveIconKind.BOOK_FLIP -> {
                val stroke = w * 0.08f
                // Left cover
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.18f),
                    size = Size(w * 0.38f, h * 0.66f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = stroke)
                )
                // Right cover
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.52f, h * 0.18f),
                    size = Size(w * 0.38f, h * 0.66f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = stroke)
                )
                // Turning center page
                val swing = (t - 0.5f) * w * 0.34f
                drawLine(
                    color = tint.copy(alpha = 0.85f),
                    start = Offset(w * 0.50f, h * 0.84f),
                    end = Offset(w * 0.50f + swing, h * 0.14f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }

            LiveIconKind.AI_COMPASS_STAR -> {
                rotate(if (active) spin else 0f) {
                    val p = Path().apply {
                        moveTo(w * 0.50f, h * 0.06f)
                        lineTo(w * 0.60f, h * 0.40f)
                        lineTo(w * 0.94f, h * 0.50f)
                        lineTo(w * 0.60f, h * 0.60f)
                        lineTo(w * 0.50f, h * 0.94f)
                        lineTo(w * 0.40f, h * 0.60f)
                        lineTo(w * 0.06f, h * 0.50f)
                        lineTo(w * 0.40f, h * 0.40f)
                        close()
                    }
                    drawPath(p, color = tint)
                }
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f * t),
                    radius = w * 0.10f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
            }

            LiveIconKind.CRYSTAL_PRISM -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.08f)
                    lineTo(w * 0.88f, h * 0.36f)
                    lineTo(w * 0.74f, h * 0.90f)
                    lineTo(w * 0.26f, h * 0.90f)
                    lineTo(w * 0.12f, h * 0.36f)
                    close()
                }
                drawPath(p, color = tint.copy(alpha = 0.22f + 0.18f * t))
                drawPath(p, color = tint, style = Stroke(width = w * 0.07f))
                drawLine(tint, Offset(w * 0.5f, h * 0.08f), Offset(w * 0.5f, h * 0.54f), strokeWidth = w * 0.05f)
                drawLine(tint, Offset(w * 0.12f, h * 0.36f), Offset(w * 0.5f, h * 0.54f), strokeWidth = w * 0.05f)
                drawLine(tint, Offset(w * 0.88f, h * 0.36f), Offset(w * 0.5f, h * 0.54f), strokeWidth = w * 0.05f)
            }

            LiveIconKind.RIVER_DROP -> {
                val rippleR = w * (0.18f + t * 0.28f)
                drawCircle(
                    color = tint.copy(alpha = (1f - t) * 0.6f),
                    radius = rippleR,
                    center = Offset(w * 0.5f, h * 0.72f),
                    style = Stroke(width = w * 0.06f)
                )
                val drop = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    cubicTo(w * 0.74f, h * 0.44f, w * 0.72f, h * 0.78f, w * 0.50f, h * 0.78f)
                    cubicTo(w * 0.28f, h * 0.78f, w * 0.26f, h * 0.44f, w * 0.50f, h * 0.12f)
                    close()
                }
                drawPath(drop, color = tint)
            }
        }
    }
}
