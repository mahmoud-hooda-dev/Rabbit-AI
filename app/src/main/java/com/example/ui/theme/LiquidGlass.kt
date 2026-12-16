package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Pure OLED Black (#000000) & Neutral Dark Charcoal (#131314) Canvas (Zero blue background tint)
val SurfaceDark = Color(0xFF000000)
val SurfaceElevated = Color(0xFF131314)
val SurfaceHighlight = Color(0xFF1E1F20)
val BorderSubtle = Color(0x14FFFFFF)      // rgba(255, 255, 255, 0.08)
val BorderHighlight = Color(0x1FFFFFFF)   // subtle highlighted hairline

/**
 * Hairline Liquid Glass highlight (rgba(255, 255, 255, 0.08) in dark mode, subtle mist highlight in light mode).
 */
fun liquidGlassSpecularBorder(isDark: Boolean): Brush =
    Brush.verticalGradient(
        colors = if (isDark) {
            listOf(Color(0x1FFFFFFF), Color(0x14FFFFFF), Color(0x0AFFFFFF))
        } else {
            listOf(Color(0xCCFFFFFF), Color(0x4DFFFFFF), Color(0x14131314))
        }
    )

/**
 * Pure Web App Liquid Glass frosted fill:
 * - Dark Mode: rgba(19, 19, 20, 0.72) neutral charcoal glass
 * - Light Mode: rgba(255, 255, 255, 0.75) soft mist glass with zero blue tint
 */
fun liquidGlassFillBrush(
    isDark: Boolean,
    isHighlighted: Boolean = false
): Brush {
    val top = if (isDark) {
        if (isHighlighted) Color(0xCC1C1D1F) else Color(0xB8131314)
    } else {
        if (isHighlighted) Color(0xDEFFFFFF) else Color(0xBFFFFFFF)
    }
    val bottom = if (isDark) {
        if (isHighlighted) Color(0xBF131314) else Color(0xB0101011)
    } else {
        if (isHighlighted) Color(0xCCF2F4F7) else Color(0xBFECEEF2)
    }
    return Brush.verticalGradient(colors = listOf(top, bottom))
}

/**
 * Crisp Liquid Glass frosted backing layer with Web App subtle top hairline sheen.
 */
@Composable
fun LiquidGlassFrostedBacking(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    @Suppress("UNUSED_PARAMETER") blurRadiusPx: Float = 88f,
    @Suppress("UNUSED_PARAMETER") blurRadiusDp: Dp = 24.dp
) {
    val fillBrush = liquidGlassFillBrush(isDark = isDark, isHighlighted = isHighlighted)
    val sheenColor = if (isDark) {
        if (isHighlighted) Color(0x18FFFFFF) else Color(0x14FFFFFF)
    } else {
        if (isHighlighted) Color(0x88FFFFFF) else Color(0x55FFFFFF)
    }
    Box(
        modifier = modifier
            .background(fillBrush)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        sheenColor,
                        Color.Transparent,
                        if (isDark) Color(0x14000000) else Color(0x0A131314)
                    )
                )
            )
    )
}

/**
 * Borderless frosted header/footer fade mask so scrolling content dissolves softly
 * behind top and bottom chrome with crisp text contrast.
 */
@Composable
fun EdgelessGradientFade(
    isDark: Boolean,
    fromTop: Boolean,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") blurRadiusPx: Float = 32f
) {
    val strong = if (isDark) Color(0xFA000000) else Color(0xFAECEEF2)
    val mid = if (isDark) Color(0xD8131314) else Color(0xD8ECEEF2)
    val edge = if (isDark) Color(0x66000000) else Color(0x66ECEEF2)
    val colors = if (fromTop) {
        listOf(strong, mid, edge, Color.Transparent)
    } else {
        listOf(Color.Transparent, edge, mid, strong)
    }
    Box(
        modifier = modifier.background(Brush.verticalGradient(colors))
    )
}

/**
 * Web App Liquid Glass Surface:
 * - Zero blue tint in both Dark (#131314 @ 0.72) and Light (#FFFFFF @ 0.75 / #ECEEF2)
 * - Subtle hairline highlight (rgba(255, 255, 255, 0.08)) and smooth ambient elevation
 */
@Composable
fun RealLiquidGlassSurface(
    modifier: Modifier = Modifier,
    isDark: Boolean = LocalIsDarkTheme.current,
    shape: Shape = RoundedCornerShape(24.dp),
    isHighlighted: Boolean = false,
    @Suppress("UNUSED_PARAMETER") customBorderBrush: Brush? = null,
    blurRadiusPx: Float = 88f,
    shadowElevation: Dp = if (isDark) 6.dp else 10.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val ambientTint = if (isDark) Color.Black.copy(alpha = 0.44f) else Color(0x1E131314)
    val hairlineColor = if (isDark) Color(0x14FFFFFF) else Color(0x52FFFFFF)
    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = ambientTint,
                spotColor = ambientTint,
                clip = false
            )
            .clip(shape)
    ) {
        LiquidGlassFrostedBacking(
            isDark = isDark,
            isHighlighted = isHighlighted,
            blurRadiusPx = blurRadiusPx,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(0.6.dp, hairlineColor, shape)
        )
        content()
    }
}

/**
 * Ultra-smooth Liquid Glass card modifier.
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    @Suppress("UNUSED_PARAMETER") borderWidth: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") borderColor: Color = BorderSubtle,
    backgroundColor: Color = Color(0xB8131314)
): Modifier = this
    .clip(shape)
    .background(backgroundColor)

fun Modifier.liquidGlassPill(
    @Suppress("UNUSED_PARAMETER") borderWidth: Dp = 0.dp,
    isMintAccent: Boolean = false
): Modifier = this
    .clip(RoundedCornerShape(28.dp))
    .background(if (isMintAccent) Color(0x2810D876) else Color(0xB8131314))

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    isHighlighted: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    RealLiquidGlassSurface(
        modifier = modifier,
        isDark = isDark,
        shape = shape,
        isHighlighted = isHighlighted,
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

    val bgTop = if (isDark) Color(0xFF000000) else Color(0xFFECEEF2)
    val bgMid = if (isDark) Color(0xFF0A0A0B) else Color(0xFFE4E7EC)
    val bgBot = if (isDark) Color(0xFF131314) else Color(0xFFDCE0E6)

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
