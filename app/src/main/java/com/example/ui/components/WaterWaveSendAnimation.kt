package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Water Wave Send Animation:
 * - Replaces edge lighting with an app-native multi-ring water wave ripple effect
 *   emanating smoothly from the Ask Bar when a message is sent.
 */
@Composable
fun WaterWaveSendAnimation(
    triggerNonce: Int,
    modifier: Modifier = Modifier,
    onAnimationEnd: () -> Unit = {}
) {
    if (triggerNonce <= 0) return

    val waveProgress = remember(triggerNonce) { Animatable(0f) }
    val waveAlpha = remember(triggerNonce) { Animatable(1f) }

    LaunchedEffect(triggerNonce) {
        waveProgress.snapTo(0f)
        waveAlpha.snapTo(1f)
        val waterEase = CubicBezierEasing(0.18f, 0.88f, 0.32f, 1.0f)
        coroutineScope {
            launch {
                waveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 760, easing = waterEase)
                )
            }
            launch {
                delay(180)
                waveAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 580)
                )
            }
        }
        onAnimationEnd()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val progress = waveProgress.value
        val alpha = waveAlpha.value
        if (alpha <= 0.01f || progress <= 0f) return@Canvas

        val origin = Offset(size.width * 0.5f, size.height * 0.90f)
        val maxRadius = size.height.coerceAtLeast(size.width) * 1.15f
        val primaryRadius = (maxRadius * progress).coerceAtLeast(1f)

        // Upward rising translucent pearl/mint water-ripple wave band
        val crestY = size.height * (0.94f - progress * 1.08f)
        val bandH = size.height * 0.24f
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.42f to Color(0xFF10D876).copy(alpha = 0.08f * alpha),
                    0.68f to Color(0xFF00F0FF).copy(alpha = 0.14f * alpha),
                    0.86f to Color.White.copy(alpha = 0.18f * alpha),
                    1.00f to Color.Transparent
                ),
                startY = crestY - bandH * 0.5f,
                endY = crestY + bandH * 0.5f
            ),
            size = size
        )

        // Outer soft aqueous bloom
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.55f to Color(0xFF10D876).copy(alpha = 0.14f * alpha),
                    0.78f to Color(0xFF00F0FF).copy(alpha = 0.24f * alpha),
                    0.94f to Color.White.copy(alpha = 0.20f * alpha),
                    1.00f to Color.Transparent
                ),
                center = origin,
                radius = primaryRadius
            ),
            radius = primaryRadius,
            center = origin
        )

        // Crest 1 (Primary White-Cyan Water Crest)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.82f to Color.Transparent,
                    0.95f to Color.White.copy(alpha = 0.55f * alpha),
                    1.00f to Color(0xFF00F0FF).copy(alpha = 0.35f * alpha)
                ),
                center = origin,
                radius = primaryRadius
            ),
            radius = primaryRadius * 0.92f,
            center = origin,
            style = Stroke(width = (3.5.dp.toPx() * (1f - progress * 0.45f)).coerceAtLeast(1f))
        )

        // Crest 2 (Secondary Emerald-Aqua Trailing Wave)
        val secondRadius = primaryRadius * 0.68f
        if (secondRadius > 6f) {
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.48f * alpha),
                radius = secondRadius,
                center = origin,
                style = Stroke(width = 2.2.dp.toPx())
            )
        }

        // Crest 3 (Inner Mint Ripple)
        val thirdRadius = primaryRadius * 0.44f
        if (thirdRadius > 4f) {
            drawCircle(
                color = Color(0xFF10D876).copy(alpha = 0.40f * alpha),
                radius = thirdRadius,
                center = origin,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
    }
}

/**
 * Clear, refractive pearl/silver liquid-glass water-ripple wave that sweeps smoothly across
 * the screen when scanning routes, live location, voice input, or launching an AI request.
 */
@Composable
fun WaterRippleScanWaveCanvas(
    triggerKey: Any?,
    isActiveContinuous: Boolean = false,
    primaryWaveColor: Color = Color(0xFFF8FAFC),
    secondaryWaveColor: Color = Color(0xFFE2E8F0),
    tertiaryWaveColor: Color = Color(0xFFCBD5E1),
    modifier: Modifier = Modifier
) {
    val waveProgress = remember { Animatable(0f) }

    LaunchedEffect(triggerKey, isActiveContinuous) {
        val shouldRun = (triggerKey is Number && triggerKey.toLong() > 0L) || isActiveContinuous
        if (!shouldRun) return@LaunchedEffect
        waveProgress.snapTo(0f)
        waveProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing)
        )
    }

    val p = waveProgress.value
    val pulseInfinite = rememberInfiniteTransition(label = "WaterRippleContinuous")
    val continuousPhase by pulseInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ContinuousRipplePhase"
    )
    val continuousAlpha by animateFloatAsState(
        targetValue = if (isActiveContinuous) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "ContinuousRippleAlpha"
    )

    val showBurst = p in 0.005f..0.995f
    if (!showBurst && continuousAlpha <= 0.01f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val origin = Offset(w * 0.5f, h * 0.86f)
        val maxR = hypot(w, h) * 1.15f

        if (showBurst) {
            val fade = sin(p * PI.toFloat()).coerceIn(0f, 1f)
            val waveY = h * (1.06f - p * 1.28f)
            val bandHeight = h * 0.30f
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.32f to tertiaryWaveColor.copy(alpha = 0.05f * fade),
                        0.54f to secondaryWaveColor.copy(alpha = 0.09f * fade),
                        0.72f to primaryWaveColor.copy(alpha = 0.13f * fade),
                        1.00f to Color.Transparent
                    ),
                    startY = waveY - bandHeight * 0.5f,
                    endY = waveY + bandHeight * 0.5f
                ),
                size = size
            )

            // Twin concentric clear refractive liquid-glass ripple fronts
            val radius1 = maxR * p
            val radius2 = maxR * (p - 0.14f).coerceAtLeast(0f)
            if (radius1 > 4f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.74f to Color.Transparent,
                            0.88f to secondaryWaveColor.copy(alpha = 0.11f * fade),
                            0.95f to primaryWaveColor.copy(alpha = 0.20f * fade),
                            1.00f to Color.Transparent
                        ),
                        center = origin,
                        radius = radius1
                    ),
                    radius = radius1,
                    center = origin
                )
                drawCircle(
                    color = primaryWaveColor.copy(alpha = 0.34f * fade),
                    radius = radius1 * 0.94f,
                    center = origin,
                    style = Stroke(width = (2.6f - 1.4f * p).dp.toPx())
                )
            }
            if (radius2 > 4f) {
                drawCircle(
                    color = tertiaryWaveColor.copy(alpha = 0.22f * fade),
                    radius = radius2 * 0.94f,
                    center = origin,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
        }

        if (continuousAlpha > 0.01f) {
            val rCont = maxR * (0.20f + 0.72f * continuousPhase)
            val fadeCont = (1f - continuousPhase) * continuousAlpha
            drawCircle(
                color = secondaryWaveColor.copy(alpha = 0.24f * fadeCont),
                radius = rCont,
                center = origin,
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawCircle(
                color = primaryWaveColor.copy(alpha = 0.20f * fadeCont),
                radius = (rCont * 0.72f).coerceAtLeast(12f),
                center = origin,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}
