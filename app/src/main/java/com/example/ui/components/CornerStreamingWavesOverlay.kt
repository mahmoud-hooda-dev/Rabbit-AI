package com.example.ui.components

import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
 * Pure OLED #000000-safe corner frosted-glass organic waves overlay:
 * - Completely invisible when idle so the home screen remains pure #000000 black with zero blue tint.
 * - When a message is sent / streaming, smoothly glides overlapping translucent dark frosted-glass
 *   organic waves (with 1px glass rims, soft cyan glow on the left, violet glow on the right,
 *   and faint floating bokeh particles) in from the top and bottom corners, then retracts them gently.
 */
@Composable
fun CornerStreamingWavesOverlay(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val glide by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isActive) 560 else 720,
            easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        ),
        label = "CornerWavesGlide"
    )

    if (glide <= 0.004f) return

    val infiniteTransition = rememberInfiniteTransition(label = "CornerWavesMotion")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "CornerWavePhase"
    )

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
    val glassDarkA = Color(0xFF141416)
    val glassDarkB = Color(0xFF1C1C1F)

    val topOuterPath = remember { Path() }
    val topInnerPath = remember { Path() }
    val bottomOuterPath = remember { Path() }
    val bottomInnerPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rimStroke = 1f // Crisp 1px subtle frosted-glass rim
        val slideOff = (1f - glide) * (h * 0.22f)

        val undA = sin(wavePhase) * 14f
        val undB = cos(wavePhase * 1.15f + 0.9f) * 18f
        val undC = sin(wavePhase * 0.85f + 2.1f) * 12f

        // Soft corner glows: Cyan on left, Violet on right
        val glowRadius = w * 0.62f
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to cyanGlow.copy(alpha = 0.22f * glide),
                    0.52f to cyanGlow.copy(alpha = 0.08f * glide),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.04f, -slideOff * 0.6f),
                radius = glowRadius
            ),
            radius = glowRadius,
            center = Offset(w * 0.04f, -slideOff * 0.6f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to violetGlow.copy(alpha = 0.22f * glide),
                    0.52f to violetGlow.copy(alpha = 0.08f * glide),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.96f, -slideOff * 0.6f),
                radius = glowRadius
            ),
            radius = glowRadius,
            center = Offset(w * 0.96f, -slideOff * 0.6f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to cyanGlow.copy(alpha = 0.20f * glide),
                    0.52f to cyanGlow.copy(alpha = 0.07f * glide),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.04f, h + slideOff * 0.6f),
                radius = glowRadius
            ),
            radius = glowRadius,
            center = Offset(w * 0.04f, h + slideOff * 0.6f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to violetGlow.copy(alpha = 0.20f * glide),
                    0.52f to violetGlow.copy(alpha = 0.07f * glide),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.96f, h + slideOff * 0.6f),
                radius = glowRadius
            ),
            radius = glowRadius,
            center = Offset(w * 0.96f, h + slideOff * 0.6f)
        )

        // --- TOP OVERLAPPING FROSTED GLASS ORGANIC WAVES ---
        val topH1 = h * 0.145f - slideOff
        topOuterPath.reset()
        topOuterPath.moveTo(-20f, -slideOff - 20f)
        topOuterPath.lineTo(w + 20f, -slideOff - 20f)
        topOuterPath.lineTo(w + 20f, topH1 + undB * 0.6f)
        topOuterPath.cubicTo(
            w * 0.72f, topH1 + 36f + undA,
            w * 0.56f, topH1 - 24f - undC,
            w * 0.34f, topH1 + 14f + undB
        )
        topOuterPath.cubicTo(
            w * 0.16f, topH1 + 42f - undA,
            w * 0.05f, topH1 - 8f + undC,
            -20f, topH1 + 18f + undA * 0.5f
        )
        topOuterPath.close()

        drawPath(
            path = topOuterPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to glassDarkA.copy(alpha = 0.68f * glide),
                    0.48f to Color(0xFF0E0E10).copy(alpha = 0.32f * glide),
                    1.00f to glassDarkA.copy(alpha = 0.68f * glide)
                ),
                startX = 0f,
                endX = w
            )
        )
        drawPath(
            path = topOuterPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to cyanGlow.copy(alpha = 0.42f * glide),
                    0.50f to Color.White.copy(alpha = 0.14f * glide),
                    1.00f to violetGlow.copy(alpha = 0.42f * glide)
                ),
                startX = 0f,
                endX = w
            ),
            style = Stroke(width = rimStroke)
        )

        val topH2 = h * 0.10f - slideOff * 1.15f
        topInnerPath.reset()
        topInnerPath.moveTo(-20f, -slideOff - 20f)
        topInnerPath.lineTo(w + 20f, -slideOff - 20f)
        topInnerPath.lineTo(w + 20f, topH2 - undA * 0.7f)
        topInnerPath.cubicTo(
            w * 0.68f, topH2 - 14f + undC,
            w * 0.48f, topH2 + 34f + undA,
            w * 0.24f, topH2 - 12f - undB
        )
        topInnerPath.cubicTo(
            w * 0.11f, topH2 + 12f + undA,
            w * 0.03f, topH2 + 24f - undC,
            -20f, topH2 + 6f
        )
        topInnerPath.close()

        drawPath(
            path = topInnerPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to glassDarkB.copy(alpha = 0.56f * glide),
                    0.50f to Color(0xFF101012).copy(alpha = 0.26f * glide),
                    1.00f to glassDarkB.copy(alpha = 0.56f * glide)
                ),
                startX = 0f,
                endX = w
            )
        )
        drawPath(
            path = topInnerPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = 0.22f * glide),
                    0.32f to cyanGlow.copy(alpha = 0.26f * glide),
                    0.68f to violetGlow.copy(alpha = 0.26f * glide),
                    1.00f to Color.White.copy(alpha = 0.22f * glide)
                ),
                startX = 0f,
                endX = w
            ),
            style = Stroke(width = rimStroke)
        )

        // --- BOTTOM OVERLAPPING FROSTED GLASS ORGANIC WAVES ---
        val botY1 = h * 0.855f + slideOff
        bottomOuterPath.reset()
        bottomOuterPath.moveTo(-20f, h + slideOff + 20f)
        bottomOuterPath.lineTo(w + 20f, h + slideOff + 20f)
        bottomOuterPath.lineTo(w + 20f, botY1 - undA * 0.6f)
        bottomOuterPath.cubicTo(
            w * 0.74f, botY1 - 38f - undB,
            w * 0.52f, botY1 + 26f + undC,
            w * 0.30f, botY1 - 18f + undA
        )
        bottomOuterPath.cubicTo(
            w * 0.14f, botY1 - 40f + undB,
            w * 0.04f, botY1 + 8f - undC,
            -20f, botY1 - 14f
        )
        bottomOuterPath.close()

        drawPath(
            path = bottomOuterPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to glassDarkA.copy(alpha = 0.70f * glide),
                    0.50f to Color(0xFF0E0E10).copy(alpha = 0.34f * glide),
                    1.00f to glassDarkA.copy(alpha = 0.70f * glide)
                ),
                startX = 0f,
                endX = w
            )
        )
        drawPath(
            path = bottomOuterPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to cyanGlow.copy(alpha = 0.44f * glide),
                    0.50f to Color.White.copy(alpha = 0.14f * glide),
                    1.00f to violetGlow.copy(alpha = 0.44f * glide)
                ),
                startX = 0f,
                endX = w
            ),
            style = Stroke(width = rimStroke)
        )

        val botY2 = h * 0.90f + slideOff * 1.15f
        bottomInnerPath.reset()
        bottomInnerPath.moveTo(-20f, h + slideOff + 20f)
        bottomInnerPath.lineTo(w + 20f, h + slideOff + 20f)
        bottomInnerPath.lineTo(w + 20f, botY2 + undC * 0.7f)
        bottomInnerPath.cubicTo(
            w * 0.66f, botY2 + 12f - undA,
            w * 0.46f, botY2 - 34f + undB,
            w * 0.22f, botY2 + 10f - undC
        )
        bottomInnerPath.cubicTo(
            w * 0.10f, botY2 - 18f - undB,
            w * 0.03f, botY2 - 22f + undA,
            -20f, botY2 - 6f
        )
        bottomInnerPath.close()

        drawPath(
            path = bottomInnerPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to glassDarkB.copy(alpha = 0.58f * glide),
                    0.50f to Color(0xFF101012).copy(alpha = 0.28f * glide),
                    1.00f to glassDarkB.copy(alpha = 0.58f * glide)
                ),
                startX = 0f,
                endX = w
            )
        )
        drawPath(
            path = bottomInnerPath,
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = 0.22f * glide),
                    0.35f to cyanGlow.copy(alpha = 0.26f * glide),
                    0.65f to violetGlow.copy(alpha = 0.26f * glide),
                    1.00f to Color.White.copy(alpha = 0.22f * glide)
                ),
                startX = 0f,
                endX = w
            ),
            style = Stroke(width = rimStroke)
        )

        // --- FAINT FLOATING BOKEH PARTICLES ---
        bokehParticles.forEach { p ->
            val driftX = sin(wavePhase * p.speedMult + p.phaseOffset) * 14.dp.toPx()
            val driftY = cos(wavePhase * p.speedMult * 0.9f + p.phaseOffset) * 9.dp.toPx()
            val baseY = if (p.isTop) h * p.yFraction - slideOff * 0.6f else h * p.yFraction + slideOff * 0.6f
            val center = Offset(w * p.xFraction + driftX, baseY + driftY)
            val radius = p.radiusDp.dp.toPx()
            val pulse = 0.55f + 0.45f * sin(wavePhase * 1.4f + p.phaseOffset)
            val tint = if (p.isLeft) cyanGlow else violetGlow
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = 0.24f * pulse * glide),
                        0.45f to tint.copy(alpha = 0.20f * pulse * glide),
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
