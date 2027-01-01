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

// Pure OLED Black (#000000) & Neutral Frosted Charcoal (#131314 @ 82%) / Calmer Pewter-Mist (#C6CBD4 @ 82%)
val SurfaceDark = Color(0xFF000000)
val SurfaceElevated = Color(0xFF131314)
val SurfaceHighlight = Color(0xFF1E1F20)
val FrostedDarkFill = Color(0xD1131314)   // #131314 at ~82% opacity, zero blue tint
val FrostedLightFill = Color(0xD1C7CCD5)  // Calm pewter-mist at ~82% opacity (no bright white box)
val BorderSubtle = Color(0x1FFFFFFF)      // subtle 1dp neutral hairline (dark mode)
val BorderHighlight = Color(0x2EFFFFFF)   // subtle highlighted hairline (dark mode)
val BorderLightSubtle = Color(0x1812151A) // quiet 1dp neutral hairline (light mode)

/**
 * Clean 1dp frosted hairline border — subdued in Light Mode so nested cards don't look boxy.
 */
fun liquidGlassSpecularBorder(isDark: Boolean): Brush =
    Brush.verticalGradient(
        colors = if (isDark) {
            listOf(Color(0x29FFFFFF), Color(0x1AFFFFFF), Color(0x12FFFFFF))
        } else {
            listOf(Color(0x24FFFFFF), Color(0x1412151A), Color(0x1012151A))
        }
    )

/**
 * Neutral translucent frosted surface fill (zero blue tint):
 * - Dark Mode: #131314 at ~82% opacity
 * - Light Mode: calm pewter-mist (#C7CCD5 / #C0C6D0) at ~82% opacity
 */
fun liquidGlassFillBrush(
    isDark: Boolean,
    isHighlighted: Boolean = false
): Brush {
    val top = if (isDark) {
        if (isHighlighted) Color(0xDB1A1A1C) else FrostedDarkFill
    } else {
        if (isHighlighted) Color(0xDEC2C8D2) else FrostedLightFill
    }
    val bottom = if (isDark) {
        if (isHighlighted) FrostedDarkFill else Color(0xCC111112)
    } else {
        if (isHighlighted) Color(0xD6BBC2CD) else Color(0xCCBDC3CE)
    }
    return Brush.verticalGradient(colors = listOf(top, bottom))
}

/**
 * Applies hardware-accelerated blur via RenderEffect on Android 12+ (API 31+)
 * safely without blurring foreground text or icons.
 */
fun Modifier.frostedBackingBlur(radiusPx: Float = 42f): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radiusPx > 0.5f) {
        this.graphicsLayer {
            renderEffect = AndroidRenderEffect.createBlurEffect(
                radiusPx,
                radiusPx,
                Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
    } else {
        this
    }

/**
 * Crisp frosted blur backing layer — applies subtle sheen without white glare in Light Mode.
 */
@Composable
fun LiquidGlassFrostedBacking(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    blurRadiusPx: Float = 44f,
    blurRadiusDp: Dp = 20.dp
) {
    val fillBrush = liquidGlassFillBrush(isDark = isDark, isHighlighted = isHighlighted)
    val density = LocalDensity.current
    val resolvedBlurPx = if (blurRadiusPx > 0f) blurRadiusPx else with(density) { blurRadiusDp.toPx() }
    val sheenColor = if (isDark) {
        if (isHighlighted) Color(0x16FFFFFF) else Color(0x0EFFFFFF)
    } else {
        if (isHighlighted) Color(0x1FFFFFFF) else Color(0x12FFFFFF)
    }
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(fillBrush)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            sheenColor,
                            Color.Transparent,
                            if (isDark) Color(0x12000000) else Color(0x0A12151A)
                        )
                    )
                )
        )
    }
}

/**
 * Borderless frosted header/footer fade mask so scrolling content dissolves softly
 * behind top and bottom chrome with crisp text contrast (zero rectangular edge).
 */
@Composable
fun EdgelessGradientFade(
    isDark: Boolean,
    fromTop: Boolean,
    modifier: Modifier = Modifier,
    blurRadiusPx: Float = 28f
) {
    val colors = if (isDark) {
        listOf(
            Color(0xF5000000),
            Color(0xD9050507),
            Color(0xA608080A),
            Color(0x5208080A),
            Color(0x1C08080A),
            Color.Transparent
        )
    } else {
        listOf(
            Color(0xECBCC2CD),
            Color(0xCCC1C7D2),
            Color(0x96C5CBD6),
            Color(0x47C9CFD9),
            Color(0x18CCD2DC),
            Color.Transparent
        )
    }
    val ordered = if (fromTop) colors else colors.reversed()
    Box(modifier = modifier) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadiusPx > 0.5f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .frostedBackingBlur(radiusPx = blurRadiusPx)
                    .background(Brush.verticalGradient(ordered))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(ordered))
        )
    }
}

/**
 * Soft vertical gradient darkening & subtle blur scrim for floating top headers.
 * Has zero rectangular border or hard horizontal cutoff — dissolves smoothly downward.
 */
@Composable
fun SmoothTopHeaderScrim(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    EdgelessGradientFade(
        isDark = isDark,
        fromTop = true,
        blurRadiusPx = 22f,
        modifier = modifier
    )
}

/**
 * Frosted System Surface:
 * - Zero blue tint in Dark Mode (#131314 @ ~82%) and Light Mode (#E4E7EC @ ~85%)
 * - Real RenderEffect blur backing on Android 12+ (API 31+) with clean translucent fallback
 * - Subtle 1dp hairline border and soft ambient elevation
 */
@Composable
fun RealLiquidGlassSurface(
    modifier: Modifier = Modifier,
    isDark: Boolean = LocalIsDarkTheme.current,
    shape: Shape = RoundedCornerShape(24.dp),
    isHighlighted: Boolean = false,
    customBorderBrush: Brush? = null,
    blurRadiusPx: Float = 44f,
    shadowElevation: Dp = if (isDark) 6.dp else 10.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val ambientTint = if (isDark) Color.Black.copy(alpha = 0.46f) else Color(0x20131314)
    val borderBrush = customBorderBrush ?: liquidGlassSpecularBorder(isDark)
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
                .border(1.dp, borderBrush, shape)
        )
        content()
    }
}

/**
 * Frosted card modifier with subtle 1dp hairline border and neutral dark translucent fill.
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(20.dp),
    borderWidth: Dp = 1.dp,
    borderColor: Color = BorderSubtle,
    backgroundColor: Color = FrostedDarkFill
): Modifier = this
    .clip(shape)
    .background(backgroundColor)
    .border(borderWidth, borderColor, shape)

fun Modifier.liquidGlassPill(
    borderWidth: Dp = 1.dp,
    isMintAccent: Boolean = false
): Modifier = this
    .clip(RoundedCornerShape(28.dp))
    .background(if (isMintAccent) Color(0x3310D876) else FrostedDarkFill)
    .border(
        borderWidth,
        if (isMintAccent) Color(0x5510D876) else BorderSubtle,
        RoundedCornerShape(28.dp)
    )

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

    val bgTop = if (isDark) Color(0xFF000000) else Color(0xFFD2D6DE)
    val bgMid = if (isDark) Color(0xFF0A0A0B) else Color(0xFFC8CDD6)
    val bgBot = if (isDark) Color(0xFF131314) else Color(0xFFBEC4CF)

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
