package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.RabbitViewModel
import com.example.ui.components.RabbitBrandLogo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Minimalist seamless launch intro:
 * - Solid OLED black (#000000) in Dark Mode or #ECEEF2 in Light Mode, zero fog or halo.
 * - Traces a sleek cyan-to-purple stepped-angle geometric line across center while scaling up
 *   the exact existing RabbitBrandLogo.
 * - Retracts the line, then smoothly minimizes and glides the logo into the exact position and
 *   size of the home screen hero logo while simultaneously revealing and sharpening the home UI.
 */
@Composable
fun GalaxyAiSplashScreen(
    viewModel: RabbitViewModel,
    isDarkTheme: Boolean,
    targetLogoCenterInRoot: Offset? = null,
    targetLogoSizePx: Float = 0f,
    onRevealProgressChange: (Float) -> Unit = {},
    onFinish: () -> Unit
) {
    val latestOnReveal by rememberUpdatedState(onRevealProgressChange)
    val latestOnFinish by rememberUpdatedState(onFinish)

    val lineHead = remember { Animatable(0f) }
    val lineTail = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    val glideProgress = remember { Animatable(0f) }

    var splashOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    val lineMeasure = remember { PathMeasure() }
    val steppedPath = remember { Path() }
    val lineSegment = remember { Path() }

    LaunchedEffect(Unit) {
        latestOnReveal(0f)

        // Phase 1: Trace stepped-angle line & scale up exact existing Rabbit AI logo
        val lineJob = launch {
            lineHead.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 880,
                    easing = CubicBezierEasing(0.22f, 0.90f, 0.25f, 1f)
                )
            )
        }
        val logoFadeJob = launch {
            delay(160L)
            logoAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
        }
        val logoScaleJob = launch {
            delay(160L)
            logoScale.animateTo(
                targetValue = 1.06f,
                animationSpec = tween(
                    durationMillis = 520,
                    easing = CubicBezierEasing(0.18f, 0.95f, 0.28f, 1f)
                )
            )
            logoScale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
        }
        lineJob.join()
        logoFadeJob.join()
        logoScaleJob.join()

        // Smoothly retract the stepped-angle line so only the pure centered logo remains
        lineTail.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 320,
                easing = CubicBezierEasing(0.40f, 0f, 0.20f, 1f)
            )
        )

        delay(120L)

        // Phase 2: Minimize & glide the logo into the exact home screen hero logo slot
        glideProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 780,
                easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            )
        ) {
            latestOnReveal(value)
        }

        latestOnReveal(1f)
        latestOnFinish()
    }

    val solidBgColor = if (isDarkTheme) Color(0xFF000000) else Color(0xFFECEEF2)
    val startLogoDp = 190.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                splashOriginInRoot = coords.positionInRoot()
            }
            .testTag("galaxy_ai_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val startSizePx = with(density) { startLogoDp.toPx() }
        val fallbackSizePx = with(density) { 92.dp.toPx() }

        val p = glideProgress.value
        val solidBackdropAlpha = (1f - p * 1.15f).coerceIn(0f, 1f)

        // Pure solid backdrop layer (zero fog, zero halo)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = solidBackdropAlpha }
                .background(solidBgColor)
                .then(
                    if (solidBackdropAlpha > 0.15f) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent()
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        )

        // Stepped-angle cyan-to-purple line across the center
        val head = lineHead.value
        val tail = lineTail.value
        if (tail < 0.999f && head > 0.001f) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = (1f - p * 2.5f).coerceIn(0f, 1f) }
            ) {
                val w = size.width
                val h = size.height
                val stepAmp = (h * 0.055f).coerceIn(28f, 68f)

                steppedPath.reset()
                steppedPath.moveTo(-w * 0.06f, h * 0.5f + stepAmp)
                steppedPath.lineTo(w * 0.22f, h * 0.5f + stepAmp)
                steppedPath.lineTo(w * 0.34f, h * 0.5f)
                steppedPath.lineTo(w * 0.66f, h * 0.5f)
                steppedPath.lineTo(w * 0.78f, h * 0.5f - stepAmp)
                steppedPath.lineTo(w * 1.06f, h * 0.5f - stepAmp)

                lineMeasure.setPath(steppedPath, false)
                val totalLen = lineMeasure.length
                val startDist = (totalLen * tail).coerceIn(0f, totalLen)
                val endDist = (totalLen * head).coerceIn(startDist, totalLen)

                if (endDist > startDist) {
                    lineSegment.reset()
                    lineMeasure.getSegment(startDist, endDist, lineSegment, true)

                    val gradient = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF2CEAA3),
                            0.30f to Color(0xFF00E5FF),
                            0.62f to Color(0xFF3B82F6),
                            1.00f to Color(0xFFA855F7)
                        ),
                        startX = 0f,
                        endX = w
                    )

                    drawPath(
                        path = lineSegment,
                        brush = gradient,
                        style = Stroke(
                            width = 3.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Crisp small leading dot only while actively tracing
                    if (head in 0.01f..0.99f && tail < 0.05f) {
                        val tip = lineMeasure.getPosition(endDist)
                        drawCircle(
                            color = if (isDarkTheme) Color.White else Color(0xFF00C2E0),
                            radius = 3.2.dp.toPx(),
                            center = tip
                        )
                    }
                }
            }
        }

        // Exact existing Rabbit AI logo — scales up centered, then minimizes & glides into home slot
        val hasTarget = targetLogoCenterInRoot != null && targetLogoSizePx > 0f
        val startCenterX = screenW / 2f
        val startCenterY = screenH / 2f

        val targetLocalCenter = if (hasTarget) {
            Offset(
                x = targetLogoCenterInRoot!!.x - splashOriginInRoot.x,
                y = targetLogoCenterInRoot.y - splashOriginInRoot.y
            )
        } else {
            Offset(screenW * 0.5f, screenH * 0.28f)
        }
        val effectiveTargetSizePx = if (hasTarget) targetLogoSizePx else fallbackSizePx
        val endScale = if (startSizePx > 0f) (effectiveTargetSizePx / startSizePx) else 0.48f

        val currentTranslateX = (targetLocalCenter.x - startCenterX) * p
        val currentTranslateY = (targetLocalCenter.y - startCenterY) * p
        val currentScale = logoScale.value * (1f + (endScale - 1f) * p)
        val currentLogoAlpha = if (hasTarget) {
            logoAlpha.value
        } else {
            logoAlpha.value * (1f - ((p - 0.65f) / 0.35f).coerceIn(0f, 1f))
        }

        RabbitBrandLogo(
            size = startLogoDp,
            framed = false,
            animateGlow = false,
            modifier = Modifier
                .graphicsLayer {
                    translationX = currentTranslateX
                    translationY = currentTranslateY
                    scaleX = currentScale
                    scaleY = currentScale
                    alpha = currentLogoAlpha
                }
                .testTag("splash_flying_rabbit_logo")
        )
    }
}
