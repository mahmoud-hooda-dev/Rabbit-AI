package com.example.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class BokehParticleSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val isTop: Boolean,
    val isLeft: Boolean,
    val phaseOffset: Float,
    val speedMult: Float
)

/**
 * Continuous ambient frosted-glass organic corner & edge waves for the chat background:
 * - Always visible in the chat background on pure #000000 OLED black with zero opaque fill.
 * - Gently undulates in a calm, slow ambient motion while idle.
 * - Smoothly ramps speed, amplitude, rim luminosity, and cyan/violet corner glow while AI is thinking/streaming.
 * - Uses continuous frame-delta phase integration so speed transitions never jump or stutter.
 */
@Composable
fun CornerStreamingWavesOverlay(
    isActive: Boolean,
    isDark: Boolean = true,
    modifier: Modifier = Modifier
) {
    // 0f = calm ambient idle state, 1f = energized thinking/streaming state
    val energy by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isActive) 560 else 820,
            easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        ),
        label = "AmbientWaveEnergy"
    )

    // Smooth continuous phase accumulator — speed smoothly speeds up when thinking/streaming
    var wavePhase by remember { mutableFloatStateOf(0f) }
    val latestEnergy by androidx.compose.runtime.rememberUpdatedState(energy)

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        val twoPi = (2.0 * PI).toFloat()
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    // Idle: slow calm ~0.48 rad/s (~13s cycle). Active: energized ~1.65 rad/s (~3.8s cycle).
                    val angularSpeed = 0.48f + (1.17f * latestEnergy)
                    wavePhase = (wavePhase + dtSec * angularSpeed) % (twoPi * 64f)
                }
                lastNanos = frameNanos
            }
        }
    }

    val bokehParticles = remember {
        listOf(
            BokehParticleSpec(0.11f, 0.08f, 4.5f, isTop = true, isLeft = true, phaseOffset = 0.0f, speedMult = 1.0f),
            BokehParticleSpec(0.24f, 0.04f, 3.0f, isTop = true, isLeft = true, phaseOffset = 1.1f, speedMult = 1.2f),
            BokehParticleSpec(0.38f, 0.07f, 2.4f, isTop = true, isLeft = true, phaseOffset = 2.4f, speedMult = 0.9f),
            BokehParticleSpec(0.76f, 0.06f, 3.8f, isTop = true, isLeft = false, phaseOffset = 0.8f, speedMult = 1.1f),
            BokehParticleSpec(0.89f, 0.11f, 5.2f, isTop = true, isLeft = false, phaseOffset = 3.2f, speedMult = 0.85f),
            BokehParticleSpec(0.64f, 0.04f, 2.6f, isTop = true, isLeft = false, phaseOffset = 4.1f, speedMult = 1.3f),
            BokehParticleSpec(0.09f, 0.90f, 5.0f, isTop = false, isLeft = true, phaseOffset = 1.7f, speedMult = 0.95f),
            BokehParticleSpec(0.21f, 0.95f, 3.4f, isTop = false, isLeft = true, phaseOffset = 2.9f, speedMult = 1.15f),
            BokehParticleSpec(0.33f, 0.88f, 2.5f, isTop = false, isLeft = true, phaseOffset = 4.6f, speedMult = 0.8f),
            BokehParticleSpec(0.73f, 0.92f, 4.2f, isTop = false, isLeft = false, phaseOffset = 0.4f, speedMult = 1.25f),
            BokehParticleSpec(0.86f, 0.87f, 3.2f, isTop = false, isLeft = false, phaseOffset = 2.1f, speedMult = 1.0f),
            BokehParticleSpec(0.93f, 0.95f, 4.8f, isTop = false, isLeft = false, phaseOffset = 3.8f, speedMult = 0.9f)
        )
    }

    val cyanGlow = Color(0xFF00E5FF)
    val violetGlow = Color(0xFFA855F7)
    val glassDarkA = if (isDark) Color(0xFF141416) else Color(0xFFE0E5EC)
    val glassDarkB = if (isDark) Color(0xFF1C1C1F) else Color(0xFFD5DCE6)
    val centerGlass = if (isDark) Color(0xFF0E0E10) else Color(0xFFE8ECF2)

    val topOuterPath = remember { Path() }
    val topInnerPath = remember { Path() }
    val bottomOuterPath = remember { Path() }
    val bottomInnerPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rimStroke = 1f // Crisp 1px subtle frosted-glass rim

        // Idle gently present (0.58 intensity), active surges cleanly to full 1.0 intensity
        val intensity = 0.58f + (0.42f * energy)
        val glowStrength = (if (isDark) 0.13f else 0.10f) + ((if (isDark) 0.15f else 0.08f) * energy)
        val reachBoost = energy * (h * 0.032f)
        val ampMult = 0.65f + (0.65f * energy)

        val undA = sin(wavePhase) * 14f * ampMult
        val undB = cos(wavePhase * 1.15f + 0.9f) * 18f * ampMult
        val undC = sin(wavePhase * 0.85f + 2.1f) * 12f * ampMult

        // Soft corner glows: Cyan on left, Violet on right
        val glowRadius = w * (0.56f + 0.10f * energy)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to cyanGlow.copy(alpha = glowStrength),
                    0.50f to cyanGlow.copy(alpha = glowStrength * 0.36f),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.03f, h * 0.02f),
                radius = glowRadius
            ),
            radius = glowRadius,
            center = Offset(w * 0.03f, h * 0.02f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to violetGlow.copy(alpha = glowStrength),
                    0.50f to violetGlow.copy(alpha = glowStrength * 0.36f),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.97f, h * 0.02f),
                radius = glowRadius
            ),
            radius = glowRadius,
            center = Offset(w * 0.97f, h * 0.02f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to cyanGlow.copy(alpha = glowStrength * 0.92f),
                    0.50f to cyanGlow.copy(alpha = glowStrength * 0.34f),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.03f, h * 0.98f),
                radius = glowRadius
            ),
            radius = glowRadius,
            center = Offset(w * 0.03f, h * 0.98f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to violetGlow.copy(alpha = glowStrength * 0.92f),
                    0.50f to violetGlow.copy(alpha = glowStrength * 0.34f),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.97f, h * 0.98f),
                radius = glowRadius
            ),
            radius = glowRadius,
            center = Offset(w * 0.97f, h * 0.98f)
        )

        // --- TOP OVERLAPPING FROSTED GLASS ORGANIC WAVES ---
        val topH1 = h * 0.118f + reachBoost
        topOuterPath.reset()
        topOuterPath.moveTo(-20f, -20f)
        topOuterPath.lineTo(w + 20f, -20f)
        topOuterPath.lineTo(w + 20f, topH1 + undB * 0.6f)
        topOuterPath.cubicTo(
            w * 0.72f, topH1 + 34f + undA,
            w * 0.56f, topH1 - 22f - undC,
            w * 0.34f, topH1 + 14f + undB
        )
        topOuterPath.cubicTo(
            w * 0.16f, topH1 + 40f - undA,
            w * 0.05f, topH1 - 8f + undC,
            -20f, topH1 + 18f + undA * 0.5f
        )
        topOuterPath.close()

        drawPath(
            path = topOuterPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to glassDarkA.copy(alpha = 0.64f * intensity),
                    0.48f to centerGlass.copy(alpha = 0.28f * intensity),
                    1.00f to glassDarkA.copy(alpha = 0.64f * intensity)
                ),
                startX = 0f,
                endX = w
            )
        )
        drawPath(
            path = topOuterPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to cyanGlow.copy(alpha = (0.24f + 0.28f * energy)),
                    0.50f to Color.White.copy(alpha = (0.09f + 0.10f * energy)),
                    1.00f to violetGlow.copy(alpha = (0.24f + 0.28f * energy))
                ),
                startX = 0f,
                endX = w
            ),
            style = Stroke(width = rimStroke)
        )

        val topH2 = h * 0.078f + reachBoost * 0.85f
        topInnerPath.reset()
        topInnerPath.moveTo(-20f, -20f)
        topInnerPath.lineTo(w + 20f, -20f)
        topInnerPath.lineTo(w + 20f, topH2 - undA * 0.7f)
        topInnerPath.cubicTo(
            w * 0.68f, topH2 - 12f + undC,
            w * 0.48f, topH2 + 30f + undA,
            w * 0.24f, topH2 - 10f - undB
        )
        topInnerPath.cubicTo(
            w * 0.11f, topH2 + 12f + undA,
            w * 0.03f, topH2 + 22f - undC,
            -20f, topH2 + 6f
        )
        topInnerPath.close()

        drawPath(
            path = topInnerPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to glassDarkB.copy(alpha = 0.52f * intensity),
                    0.50f to centerGlass.copy(alpha = 0.22f * intensity),
                    1.00f to glassDarkB.copy(alpha = 0.52f * intensity)
                ),
                startX = 0f,
                endX = w
            )
        )
        drawPath(
            path = topInnerPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = 0.14f + 0.12f * energy),
                    0.32f to cyanGlow.copy(alpha = 0.16f + 0.18f * energy),
                    0.68f to violetGlow.copy(alpha = 0.16f + 0.18f * energy),
                    1.00f to Color.White.copy(alpha = 0.14f + 0.12f * energy)
                ),
                startX = 0f,
                endX = w
            ),
            style = Stroke(width = rimStroke)
        )

        // --- BOTTOM OVERLAPPING FROSTED GLASS ORGANIC WAVES ---
        val botY1 = h * 0.882f - reachBoost
        bottomOuterPath.reset()
        bottomOuterPath.moveTo(-20f, h + 20f)
        bottomOuterPath.lineTo(w + 20f, h + 20f)
        bottomOuterPath.lineTo(w + 20f, botY1 - undA * 0.6f)
        bottomOuterPath.cubicTo(
            w * 0.74f, botY1 - 34f - undB,
            w * 0.52f, botY1 + 24f + undC,
            w * 0.30f, botY1 - 16f + undA
        )
        bottomOuterPath.cubicTo(
            w * 0.14f, botY1 - 38f + undB,
            w * 0.04f, botY1 + 8f - undC,
            -20f, botY1 - 14f
        )
        bottomOuterPath.close()

        drawPath(
            path = bottomOuterPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to glassDarkA.copy(alpha = 0.66f * intensity),
                    0.50f to centerGlass.copy(alpha = 0.30f * intensity),
                    1.00f to glassDarkA.copy(alpha = 0.66f * intensity)
                ),
                startX = 0f,
                endX = w
            )
        )
        drawPath(
            path = bottomOuterPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to cyanGlow.copy(alpha = (0.24f + 0.28f * energy)),
                    0.50f to Color.White.copy(alpha = (0.09f + 0.10f * energy)),
                    1.00f to violetGlow.copy(alpha = (0.24f + 0.28f * energy))
                ),
                startX = 0f,
                endX = w
            ),
            style = Stroke(width = rimStroke)
        )

        val botY2 = h * 0.922f - reachBoost * 0.85f
        bottomInnerPath.reset()
        bottomInnerPath.moveTo(-20f, h + 20f)
        bottomInnerPath.lineTo(w + 20f, h + 20f)
        bottomInnerPath.lineTo(w + 20f, botY2 + undC * 0.7f)
        bottomInnerPath.cubicTo(
            w * 0.66f, botY2 + 12f - undA,
            w * 0.46f, botY2 - 30f + undB,
            w * 0.22f, botY2 + 10f - undC
        )
        bottomInnerPath.cubicTo(
            w * 0.10f, botY2 - 16f - undB,
            w * 0.03f, botY2 - 20f + undA,
            -20f, botY2 - 6f
        )
        bottomInnerPath.close()

        drawPath(
            path = bottomInnerPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to glassDarkB.copy(alpha = 0.54f * intensity),
                    0.50f to centerGlass.copy(alpha = 0.24f * intensity),
                    1.00f to glassDarkB.copy(alpha = 0.54f * intensity)
                ),
                startX = 0f,
                endX = w
            )
        )
        drawPath(
            path = bottomInnerPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = 0.14f + 0.12f * energy),
                    0.35f to cyanGlow.copy(alpha = 0.16f + 0.18f * energy),
                    0.65f to violetGlow.copy(alpha = 0.16f + 0.18f * energy),
                    1.00f to Color.White.copy(alpha = 0.14f + 0.12f * energy)
                ),
                startX = 0f,
                endX = w
            ),
            style = Stroke(width = rimStroke)
        )

        // --- FAINT FLOATING BOKEH PARTICLES ---
        bokehParticles.forEach { p ->
            val driftX = sin(wavePhase * p.speedMult + p.phaseOffset) * (10.dp.toPx() + 6.dp.toPx() * energy)
            val driftY = cos(wavePhase * p.speedMult * 0.9f + p.phaseOffset) * (7.dp.toPx() + 4.dp.toPx() * energy)
            val center = Offset(w * p.xFraction + driftX, h * p.yFraction + driftY)
            val radius = p.radiusDp.dp.toPx()
            val pulse = 0.55f + 0.45f * sin(wavePhase * 1.3f + p.phaseOffset)
            val tint = if (p.isLeft) cyanGlow else violetGlow
            val pAlpha = (0.48f + 0.52f * energy) * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = 0.22f * pAlpha),
                        0.45f to tint.copy(alpha = 0.20f * pAlpha),
                        1.00f to Color.Transparent
                    ),
                    center = center,
                    radius = radius * 2.4f
                ),
                radius = radius * 2.4f,
                center = center
            )
        }
    }
}
