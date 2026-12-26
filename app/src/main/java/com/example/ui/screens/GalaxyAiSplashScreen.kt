package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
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
 * Transparent launch logo entrance:
 * - Animates the cyan-to-purple calligraphic Rabbit AI logo on a completely transparent background
 *   (no black box, no fog, no halo).
 * - Smoothly minimizes and glides directly into its top header slot beside "RABBIT AI | By Mahmoud".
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

    val logoScale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    val glideProgress = remember { Animatable(0f) }

    var splashOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(Unit) {
        // Keep underlying home screen crisp and visible with zero opaque box
        latestOnReveal(1f)

        val fadeJob = launch {
            logoAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
        val popJob = launch {
            logoScale.animateTo(
                targetValue = 1.06f,
                animationSpec = tween(
                    durationMillis = 480,
                    easing = CubicBezierEasing(0.18f, 0.95f, 0.28f, 1f)
                )
            )
            logoScale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
        }
        fadeJob.join()
        popJob.join()

        delay(140L)

        // Glide smoothly directly into the top slot beside "RABBIT AI | By Mahmoud"
        glideProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 720,
                easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            )
        )

        latestOnReveal(1f)
        latestOnFinish()
    }

    val startLogoDp = 156.dp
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
        val fallbackSizePx = with(density) { 24.dp.toPx() }

        val p = glideProgress.value
        val hasTarget = targetLogoCenterInRoot != null && targetLogoSizePx > 0f
        val startCenterX = screenW / 2f
        val startCenterY = screenH / 2f

        // Target is the top header slot beside "RABBIT AI | By Mahmoud"
        val targetLocalCenter = if (hasTarget) {
            Offset(
                x = targetLogoCenterInRoot!!.x - splashOriginInRoot.x,
                y = targetLogoCenterInRoot.y - splashOriginInRoot.y
            )
        } else {
            Offset(
                x = with(density) { 24.dp.toPx() },
                y = with(density) { 56.dp.toPx() }
            )
        }
        val effectiveTargetSizePx = if (hasTarget) targetLogoSizePx else fallbackSizePx
        val endScale = if (startSizePx > 0f) (effectiveTargetSizePx / startSizePx) else 0.16f

        val currentTranslateX = (targetLocalCenter.x - startCenterX) * p
        val currentTranslateY = (targetLocalCenter.y - startCenterY) * p
        val currentScale = logoScale.value * (1f + (endScale - 1f) * p)
        val currentLogoAlpha = if (hasTarget) {
            logoAlpha.value
        } else {
            logoAlpha.value * (1f - ((p - 0.72f) / 0.28f).coerceIn(0f, 1f))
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
