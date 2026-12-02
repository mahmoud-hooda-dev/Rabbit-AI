package com.example.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.util.ScreenEdge
import com.example.util.SideButtonPlacement
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Volumetric, voice-reactive Google-AI / Gemini style chromatic edge-light eruption originating
 * directly from the recognized physical Side/Power Button sensor ([SideButtonPlacement]).
 *
 * Pure seamless light ribbons + inward aurora wash + harmonic equalizer waves with zero dots:
 * - Idle Listening: Gentle, slow-breathing aurora glow around the perimeter & button edge.
 * - Active Speech (`rmsLevel` from `onRmsChanged`): Real-time attack/decay envelope modulates
 *   inward aurora bloom width, color saturation, fluid perimeter wave equalizer displacement,
 *   and ripple speed—settling smoothly back to idle when silent.
 */
@Composable
fun SideButtonEdgeWakeOverlay(
    placement: SideButtonPlacement,
    isActive: Boolean,
    isListening: Boolean,
    isThinking: Boolean = false,
    rmsLevel: Float = 0f,
    modifier: Modifier = Modifier
) {
    var launchTrigger by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isActive) {
        launchTrigger = if (isActive) 1f else 0f
    }

    val googleEase = remember { CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f) }
    val sweepProgress by animateFloatAsState(
        targetValue = launchTrigger,
        animationSpec = tween(durationMillis = 760, easing = googleEase),
        label = "googleAiSensorEdgeSweep"
    )

    val masterAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = googleEase),
        label = "googleAiEdgeAlpha"
    )

    if (masterAlpha <= 0.01f) return

    // Asymmetric fast-attack, smooth-release audio envelope so speech peaks punch vividly
    // and settle smoothly back to gentle breathing on pauses.
    val clampedRms = rmsLevel.coerceIn(0f, 1f)
    val voiceActivityTarget = when {
        isListening -> ((clampedRms - 0.06f) / 0.94f).coerceIn(0f, 1f)
        isThinking -> 0.42f
        else -> 0.05f
    }
    val smoothVoiceEnergy by animateFloatAsState(
        targetValue = voiceActivityTarget,
        animationSpec = tween(
            durationMillis = if (voiceActivityTarget > 0.25f) 85 else 260
        ),
        label = "voiceEnvelopeRms"
    )

    // Continuous velocity-modulated phase accumulators so ripple speed speeds up smoothly while
    // speaking without jarring phase jumps.
    var flowPhaseDeg by remember { mutableFloatStateOf(0f) }
    var wavePhaseRad by remember { mutableFloatStateOf(0f) }
    var breathPhaseRad by remember { mutableFloatStateOf(0f) }

    val latestEnergy by rememberUpdatedState(smoothVoiceEnergy)
    val latestThinking by rememberUpdatedState(isThinking)

    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val energy = latestEnergy
                    val speedMultiplier = 1.0f + energy * 2.9f + if (latestThinking) 0.9f else 0f

                    flowPhaseDeg = (flowPhaseDeg + dt * 68f * speedMultiplier) % 360f
                    wavePhaseRad = (wavePhaseRad + dt * 4.4f * speedMultiplier) % ((2.0 * PI).toFloat() * 100f)
                    breathPhaseRad = (breathPhaseRad + dt * (2.2f + energy * 1.6f)) % (2.0 * PI).toFloat()
                }
                lastNanos = frameNanos
            }
        }
    }

    val auraCanvasModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val haloRadiusPx = 14f + smoothVoiceEnergy * 18f
        modifier
            .fillMaxSize()
            .graphicsLayer {
                renderEffect = AndroidRenderEffect
                    .createBlurEffect(haloRadiusPx, haloRadiusPx, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
    } else {
        modifier.fillMaxSize()
    }

    // Android 12+ soft GPU RenderEffect peripheral aura; Android 8-11 falls back cleanly to
    // wide multi-stop radial/linear gradients drawn at softened alpha.
    Canvas(modifier = auraCanvasModifier) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas
        val legacySoftAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 1f else 0.78f
        val inset = 2.dp.toPx()
        val frac = placement.edgeFraction.coerceIn(0.10f, 0.90f)
        val origin = when (placement.edge) {
            ScreenEdge.RIGHT -> Offset(w - inset, h * frac)
            ScreenEdge.LEFT -> Offset(inset, h * frac)
            ScreenEdge.TOP -> Offset(w * frac, inset)
            ScreenEdge.BOTTOM -> Offset(w * frac, h - inset)
        }
        val satBoost = (smoothVoiceEnergy * 1.15f).coerceIn(0f, 1f)
        val geminiCyan = lerp(Color(0xFF5EEAD4), Color(0xFF00F0FF), satBoost)
        val geminiBlue = lerp(Color(0xFF60A5FA), Color(0xFF2563EB), satBoost)
        val geminiViolet = lerp(Color(0xFFC084FC), Color(0xFF9333EA), satBoost)
        val geminiRose = lerp(Color(0xFFF472B6), Color(0xFFFF2E93), satBoost)
        val fanBaseRadius = minOf(w, h) * (0.40f + 0.28f * smoothVoiceEnergy) * (0.35f + 0.65f * sweepProgress)
        val stretchX = if (placement.edge == ScreenEdge.LEFT || placement.edge == ScreenEdge.RIGHT) 0.90f + 0.30f * smoothVoiceEnergy else 1.60f
        val stretchY = if (placement.edge == ScreenEdge.LEFT || placement.edge == ScreenEdge.RIGHT) 1.75f else 0.90f + 0.30f * smoothVoiceEnergy
        scale(scaleX = stretchX, scaleY = stretchY, pivot = origin) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to geminiCyan.copy(alpha = (0.24f + 0.26f * smoothVoiceEnergy) * masterAlpha * legacySoftAlpha),
                        0.32f to geminiBlue.copy(alpha = (0.18f + 0.24f * smoothVoiceEnergy) * masterAlpha * legacySoftAlpha),
                        0.64f to geminiViolet.copy(alpha = (0.10f + 0.16f * smoothVoiceEnergy) * masterAlpha * legacySoftAlpha),
                        0.86f to geminiRose.copy(alpha = (0.04f + 0.08f * smoothVoiceEnergy) * masterAlpha * legacySoftAlpha),
                        1.00f to Color.Transparent
                    ),
                    center = origin,
                    radius = fanBaseRadius
                ),
                radius = fanBaseRadius,
                center = origin
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        val inset = 2.dp.toPx()
        val cornerPx = 36.dp.toPx().coerceAtMost(minOf(w, h) * 0.14f)
        val frac = placement.edgeFraction.coerceIn(0.10f, 0.90f)

        val origin = when (placement.edge) {
            ScreenEdge.RIGHT -> Offset(w - inset, h * frac)
            ScreenEdge.LEFT -> Offset(inset, h * frac)
            ScreenEdge.TOP -> Offset(w * frac, inset)
            ScreenEdge.BOTTOM -> Offset(w * frac, h - inset)
        }

        // Voice-reactive saturation shift: soft luminous cyan/indigo when idle -> hyper-saturated spectrum during active speech
        val satBoost = (smoothVoiceEnergy * 1.15f).coerceIn(0f, 1f)
        val geminiCyan = lerp(Color(0xFF5EEAD4), Color(0xFF00F0FF), satBoost)
        val geminiBlue = lerp(Color(0xFF60A5FA), Color(0xFF2563EB), satBoost)
        val geminiIndigo = lerp(Color(0xFF818CF8), Color(0xFF4F46E5), satBoost)
        val geminiViolet = lerp(Color(0xFFC084FC), Color(0xFF9333EA), satBoost)
        val geminiRose = lerp(Color(0xFFF472B6), Color(0xFFFF2E93), satBoost)
        val geminiMint = lerp(Color(0xFF6EE7B7), Color(0xFF00FFA3), satBoost)

        val breath = 0.88f + 0.12f * sin(breathPhaseRad)
        val voiceBloomScale = 1f + smoothVoiceEnergy * 1.35f
        val energy = (0.68f + 0.82f * smoothVoiceEnergy) * breath

        // ------------------------------------------------------------------
        // 1. Soft Side-Button Edge Aurora Wash (Wide smooth gradient, no dot)
        // ------------------------------------------------------------------
        val fanBaseRadius = minOf(w, h) * (0.42f + 0.28f * smoothVoiceEnergy) * (0.35f + 0.65f * sweepProgress)
        val stretchX = if (placement.edge == ScreenEdge.LEFT || placement.edge == ScreenEdge.RIGHT) 0.90f + 0.30f * smoothVoiceEnergy else 1.60f
        val stretchY = if (placement.edge == ScreenEdge.LEFT || placement.edge == ScreenEdge.RIGHT) 1.75f else 0.90f + 0.30f * smoothVoiceEnergy

        scale(scaleX = stretchX, scaleY = stretchY, pivot = origin) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to geminiCyan.copy(alpha = (0.28f + 0.30f * smoothVoiceEnergy) * masterAlpha * energy.coerceAtMost(1.2f)),
                        0.28f to geminiBlue.copy(alpha = (0.22f + 0.28f * smoothVoiceEnergy) * masterAlpha),
                        0.58f to geminiViolet.copy(alpha = (0.12f + 0.20f * smoothVoiceEnergy) * masterAlpha),
                        0.82f to geminiRose.copy(alpha = (0.04f + 0.12f * smoothVoiceEnergy) * masterAlpha),
                        1.00f to Color.Transparent
                    ),
                    center = origin,
                    radius = fanBaseRadius
                ),
                radius = fanBaseRadius,
                center = origin
            )
        }

        // ------------------------------------------------------------------
        // 2. Dynamic Inward Perimeter Atmospheric Bleed (Pulses with Speech)
        // ------------------------------------------------------------------
        val edgeBleedDepth = (22.dp.toPx() + 34.dp.toPx() * smoothVoiceEnergy) * breath * sweepProgress
        val bleedAlphaBoost = (0.72f + 0.78f * smoothVoiceEnergy) * masterAlpha * sweepProgress
        if (edgeBleedDepth > 2f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to geminiBlue.copy(alpha = (0.26f * bleedAlphaBoost).coerceAtMost(0.55f)),
                        0.40f to geminiViolet.copy(alpha = (0.11f * bleedAlphaBoost).coerceAtMost(0.26f)),
                        1.00f to Color.Transparent
                    ),
                    startY = 0f,
                    endY = edgeBleedDepth * 1.8f
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.55f to geminiViolet.copy(alpha = (0.13f * bleedAlphaBoost).coerceAtMost(0.30f)),
                        1.00f to geminiCyan.copy(alpha = (0.30f * bleedAlphaBoost).coerceAtMost(0.62f))
                    ),
                    startY = h - edgeBleedDepth * 2.0f,
                    endY = h
                )
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.00f to geminiIndigo.copy(alpha = (0.24f * bleedAlphaBoost).coerceAtMost(0.50f)),
                        0.45f to geminiCyan.copy(alpha = (0.08f * bleedAlphaBoost).coerceAtMost(0.22f)),
                        1.00f to Color.Transparent
                    ),
                    startX = 0f,
                    endX = edgeBleedDepth * 1.55f
                )
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.55f to geminiBlue.copy(alpha = (0.10f * bleedAlphaBoost).coerceAtMost(0.24f)),
                        1.00f to geminiRose.copy(alpha = (0.26f * bleedAlphaBoost).coerceAtMost(0.56f))
                    ),
                    startX = w - edgeBleedDepth * 1.65f,
                    endX = w
                )
            )
        }

        // ------------------------------------------------------------------
        // 3. Closed Perimeter Path + Dual Flowing Ribbons + Equalizer Waves
        // ------------------------------------------------------------------
        val perimeterPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(inset, inset, w - inset, h - inset),
                    cornerRadius = CornerRadius(cornerPx, cornerPx)
                )
            )
        }
        val pathMeasure = PathMeasure().apply { setPath(perimeterPath, forceClosed = true) }
        val totalLen = pathMeasure.length
        if (totalLen <= 1f) return@Canvas

        val sampleSteps = 180
        var originDist = 0f
        var bestDistSq = Float.MAX_VALUE
        for (i in 0 until sampleSteps) {
            val d = (i.toFloat() / sampleSteps) * totalLen
            val pos = pathMeasure.getPosition(d)
            val dx = pos.x - origin.x
            val dy = pos.y - origin.y
            val distSq = dx * dx + dy * dy
            if (distSq < bestDistSq) {
                bestDistSq = distSq
                originDist = d
            }
        }

        val branchReach = totalLen * 0.515f * sweepProgress
        val cwPath = extractWrappedSegment(pathMeasure, originDist, branchReach, totalLen, forward = true)
        val ccwPath = extractWrappedSegment(pathMeasure, originDist, branchReach, totalLen, forward = false)

        val center = Offset(w * 0.5f, h * 0.5f)
        val sweepShader = android.graphics.SweepGradient(
            center.x,
            center.y,
            intArrayOf(
                geminiCyan.toArgb(),
                geminiBlue.toArgb(),
                geminiIndigo.toArgb(),
                geminiViolet.toArgb(),
                geminiRose.toArgb(),
                geminiMint.toArgb(),
                geminiCyan.toArgb()
            ),
            floatArrayOf(0f, 0.16f, 0.34f, 0.52f, 0.70f, 0.86f, 1.0f)
        ).apply {
            val matrix = android.graphics.Matrix()
            matrix.setRotate(flowPhaseDeg, center.x, center.y)
            setLocalMatrix(matrix)
        }
        val rotatingBrush = ShaderBrush(sweepShader)

        // Optical thickness hierarchy modulated continuously by live voice amplitude
        val wideBloomPx = (20.dp.toPx() + 26.dp.toPx() * smoothVoiceEnergy) * breath
        val ribbonMidPx = (7.5.dp.toPx() + 10.dp.toPx() * smoothVoiceEnergy) * breath
        val coreNeonPx = (2.8.dp.toPx() + 3.0.dp.toPx() * smoothVoiceEnergy)
        val filamentPx = 1.2.dp.toPx() + 0.9.dp.toPx() * smoothVoiceEnergy

        for (branch in listOf(cwPath, ccwPath)) {
            drawPath(
                path = branch,
                brush = rotatingBrush,
                alpha = (0.20f + 0.24f * smoothVoiceEnergy) * masterAlpha,
                style = Stroke(width = wideBloomPx, cap = StrokeCap.Round),
                blendMode = BlendMode.SrcOver
            )
            drawPath(
                path = branch,
                brush = rotatingBrush,
                alpha = (0.52f + 0.34f * smoothVoiceEnergy) * masterAlpha,
                style = Stroke(width = ribbonMidPx, cap = StrokeCap.Round)
            )
            drawPath(
                path = branch,
                brush = rotatingBrush,
                alpha = (0.86f + 0.14f * smoothVoiceEnergy) * masterAlpha,
                style = Stroke(width = coreNeonPx, cap = StrokeCap.Round)
            )
        }

        // Living Voice Equalizer Wavefronts along the perimeter (smooth continuous ribbon waves, no dots)
        if (sweepProgress > 0.25f && (smoothVoiceEnergy > 0.04f || isListening)) {
            val waveCount = 108
            val baseAmpPx = (2.5.dp.toPx() + 20.dp.toPx() * smoothVoiceEnergy) * breath
            val wavePathCw = Path()
            val wavePathCcw = Path()
            val reachLimit = branchReach.coerceAtMost(totalLen * 0.51f)

            for (dir in listOf(1f, -1f)) {
                val targetPath = if (dir > 0f) wavePathCw else wavePathCcw
                for (step in 0..waveCount) {
                    val norm = step.toFloat() / waveCount.toFloat()
                    val distFromOrigin = reachLimit * norm
                    val arcDist = ((originDist + dir * distFromOrigin) % totalLen + totalLen) % totalLen
                    val pt = pathMeasure.getPosition(arcDist)

                    val toCenterX = center.x - pt.x
                    val toCenterY = center.y - pt.y
                    val lenToCenter = hypot(toCenterX, toCenterY).coerceAtLeast(1f)
                    val nx = toCenterX / lenToCenter
                    val ny = toCenterY / lenToCenter

                    val envelope = sin(norm * PI.toFloat()).coerceIn(0f, 1f) * 0.85f + 0.15f
                    val harmonic1 = sin(norm * 16f - wavePhaseRad)
                    val harmonic2 = 0.55f * cos(norm * 26f - wavePhaseRad * 1.45f)
                    val waveMagnitude = abs(0.55f + 0.45f * (harmonic1 + harmonic2) * 0.65f)
                    val inwardOffset = (2.dp.toPx() + baseAmpPx * waveMagnitude * envelope) * sweepProgress

                    val wx = pt.x + nx * inwardOffset
                    val wy = pt.y + ny * inwardOffset
                    if (step == 0) {
                        targetPath.moveTo(wx, wy)
                    } else {
                        targetPath.lineTo(wx, wy)
                    }
                }
            }

            val waveAlpha = (0.18f + 0.68f * smoothVoiceEnergy) * masterAlpha
            drawPath(
                path = wavePathCw,
                brush = rotatingBrush,
                alpha = waveAlpha * 0.45f,
                style = Stroke(width = 7.dp.toPx() * voiceBloomScale.coerceAtMost(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = wavePathCcw,
                brush = rotatingBrush,
                alpha = waveAlpha * 0.45f,
                style = Stroke(width = 7.dp.toPx() * voiceBloomScale.coerceAtMost(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = wavePathCw,
                brush = rotatingBrush,
                alpha = waveAlpha,
                style = Stroke(width = 2.2.dp.toPx() + 1.4.dp.toPx() * smoothVoiceEnergy, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = wavePathCcw,
                brush = rotatingBrush,
                alpha = waveAlpha,
                style = Stroke(width = 2.2.dp.toPx() + 1.4.dp.toPx() * smoothVoiceEnergy, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Crisp Flowing White-Cyan Filament directly on the bezel (zero dot nodes)
        val filamentBrush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.80f + 0.18f * smoothVoiceEnergy) * masterAlpha),
                geminiCyan.copy(alpha = (0.62f + 0.28f * smoothVoiceEnergy) * masterAlpha),
                geminiViolet.copy(alpha = (0.38f + 0.32f * smoothVoiceEnergy) * masterAlpha)
            ),
            center = origin,
            radius = maxOf(w, h) * 0.85f
        )
        for (branch in listOf(cwPath, ccwPath)) {
            drawPath(
                path = branch,
                brush = filamentBrush,
                alpha = (0.62f + 0.30f * smoothVoiceEnergy) * masterAlpha,
                style = Stroke(width = filamentPx, cap = StrokeCap.Round)
            )
        }
    }
}

private fun extractWrappedSegment(
    measure: PathMeasure,
    startDist: Float,
    arcLength: Float,
    totalLen: Float,
    forward: Boolean
): Path {
    val result = Path()
    if (arcLength <= 0.5f) return result
    val targetLen = arcLength.coerceAtMost(totalLen * 0.55f)
    if (forward) {
        val endDist = startDist + targetLen
        if (endDist <= totalLen) {
            measure.getSegment(startDist, endDist, result, true)
        } else {
            measure.getSegment(startDist, totalLen, result, true)
            val overflow = endDist - totalLen
            val second = Path()
            measure.getSegment(0f, overflow, second, true)
            result.addPath(second)
        }
    } else {
        val startBack = startDist - targetLen
        if (startBack >= 0f) {
            measure.getSegment(startBack, startDist, result, true)
        } else {
            measure.getSegment(0f, startDist, result, true)
            val wrapStart = (totalLen + startBack).coerceIn(0f, totalLen)
            val second = Path()
            measure.getSegment(wrapStart, totalLen, second, true)
            result.addPath(second)
        }
    }
    return result
}
