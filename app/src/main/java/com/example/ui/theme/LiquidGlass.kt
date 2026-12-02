package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Clean, High-Performance ColorOS 17 / ZynxOS 3 Palette (API 26–36 Safe)
val SurfaceDark = Color(0xFF060B18)
val SurfaceElevated = Color(0xFF0E172E)
val SurfaceHighlight = Color(0xFF172444)
val BorderSubtle = Color(0x2838BDF8)
val BorderHighlight = Color(0x5500F0FF)

/**
 * Ultra-smooth, lightweight liquid-glass card modifier without expensive GPU blur layers.
 * Renders cleanly across Android 8.0 (API 26) through Android 16 (API 36).
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(18.dp),
    borderWidth: Dp = 1.dp,
    borderColor: Color = BorderSubtle,
    backgroundColor: Color = SurfaceElevated
): Modifier = this
    .clip(shape)
    .background(backgroundColor)
    .border(width = borderWidth, color = borderColor, shape = shape)

fun Modifier.liquidGlassPill(
    borderWidth: Dp = 1.dp,
    isMintAccent: Boolean = false
): Modifier = this
    .clip(RoundedCornerShape(28.dp))
    .background(if (isMintAccent) Color(0x2600F0FF) else SurfaceElevated)
    .border(
        width = borderWidth,
        color = if (isMintAccent) BorderHighlight else BorderSubtle,
        shape = RoundedCornerShape(28.dp)
    )

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    isHighlighted: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val highlightBrush = Brush.linearGradient(
        colors = if (isHighlighted) {
            listOf(Color(0xFF00F0FF).copy(alpha = 0.65f), Color(0xFF8B5CF6).copy(alpha = 0.45f))
        } else {
            listOf(BorderSubtle, Color(0x228B5CF6))
        }
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isHighlighted) Color(0xFF0F1B36) else SurfaceElevated)
            .border(
                width = 1.1.dp,
                brush = highlightBrush,
                shape = shape
            ),
        content = content
    )
}

/**
 * Reusable ColorOS 17 Liquid-Glass Wave Ribbon backdrop for ZynxOS 3 splash, onboarding,
 * headers, Pro subscription showcase, and Update Center cards.
 */
@Composable
fun ColorOs17LiquidWaveBackground(
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
    intensity: Float = 1.0f
) {
    val infinite = rememberInfiniteTransition(label = "ColorOs17Waves")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WavePhase"
    )

    val bgTop = if (isDark) ZynxDeepNavy else Color(0xFFF3F8FF)
    val bgMid = if (isDark) ZynxMidnightNavy else Color(0xFFE6F0FF)
    val bgBot = if (isDark) Color(0xFF030712) else Color(0xFFDAE7FC)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBot)))
    ) {
        val w = size.width
        val h = size.height
        val amp = intensity.coerceIn(0.3f, 1.4f)

        // Atmospheric radial cyan/violet luminescence
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ZynxCyanGlow.copy(alpha = 0.16f * amp), Color.Transparent),
                center = Offset(w * 0.18f, h * 0.22f),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(w * 0.18f, h * 0.22f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ZynxVioletGlow.copy(alpha = 0.18f * amp), Color.Transparent),
                center = Offset(w * 0.84f, h * 0.72f),
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = Offset(w * 0.84f, h * 0.72f)
        )

        // Ribbon 1: Sweeping Cyan -> Electric Blue -> Violet glass wave
        val wave1 = Path().apply {
            moveTo(-w * 0.12f, h * 0.26f + sin(phase) * h * 0.04f)
            cubicTo(
                w * 0.30f, h * 0.10f + cos(phase) * h * 0.05f,
                w * 0.68f, h * 0.42f - sin(phase * 1.15f) * h * 0.05f,
                w * 1.12f, h * 0.24f + cos(phase * 0.8f) * h * 0.03f
            )
        }
        drawPath(
            path = wave1,
            brush = Brush.horizontalGradient(
                listOf(
                    ZynxCyanGlow.copy(alpha = 0.08f * amp),
                    ZynxCyanGlow.copy(alpha = 0.28f * amp),
                    ZynxElectricBlue.copy(alpha = 0.32f * amp),
                    ZynxVioletGlow.copy(alpha = 0.24f * amp),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 58.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = wave1,
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    ZynxCyanGlow.copy(alpha = 0.75f * amp),
                    ZynxVioletGlow.copy(alpha = 0.60f * amp),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Ribbon 2: Lower Violet -> Electric Blue translucent silk ribbon
        val wave2 = Path().apply {
            moveTo(-w * 0.12f, h * 0.74f + cos(phase * 0.9f) * h * 0.04f)
            cubicTo(
                w * 0.34f, h * 0.88f - sin(phase) * h * 0.05f,
                w * 0.72f, h * 0.60f + cos(phase * 1.2f) * h * 0.04f,
                w * 1.12f, h * 0.78f - sin(phase * 0.7f) * h * 0.03f
            )
        }
        drawPath(
            path = wave2,
            brush = Brush.horizontalGradient(
                listOf(
                    ZynxVioletGlow.copy(alpha = 0.10f * amp),
                    ZynxElectricBlue.copy(alpha = 0.26f * amp),
                    ZynxCyanGlow.copy(alpha = 0.22f * amp),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 46.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = wave2,
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    ZynxElectricBlue.copy(alpha = 0.65f * amp),
                    ZynxCyanGlow.copy(alpha = 0.55f * amp),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
