package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.RabbitViewModel
import com.example.ui.components.RabbitBrandLogo
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxVioletGlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Blurry center-landing opening animation:
 * - Reveals the cyan-to-purple Rabbit AI logo over a softly blurred translucent backdrop.
 * - Smoothly glides and lands directly onto the center hero logo (92.dp) in the middle of
 *   the home screen — never flying to the top corner — while the blur clears away seamlessly.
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

    val logoScale = remember { Animatable(0.68f) }
    val logoAlpha = remember { Animatable(0f) }
    val glideProgress = remember { Animatable(0f) }
    val veilAlpha = remember { Animatable(1f) }

    var splashOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(Unit) {
        // Begin with underlying home screen visible softly behind blur (0.28f keeps it rendered for RenderEffect blur)
        latestOnReveal(0.28f)

        val fadeJob = launch {
            logoAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
        val popJob = launch {
            logoScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        fadeJob.join()
        popJob.join()

        delay(180L)

        // Glide smoothly into the middle hero logo while lifting the frosted blur veil
        val veilJob = launch {
            veilAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing)
            )
        }
        val revealJob = launch {
            val rev = Animatable(0.28f)
            rev.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            ) {
                latestOnReveal(value)
            }
        }
        val glideJob = launch {
            glideProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 720,
                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                )
            )
        }
        veilJob.join()
        revealJob.join()
        glideJob.join()

        latestOnReveal(1f)
        latestOnFinish()
    }

    val startLogoDp = 164.dp
    val density = LocalDensity.current
    val veilColors = if (isDarkTheme) {
        listOf(Color(0xB8000000), Color(0x9E0A0B0E), Color(0xB8000000))
    } else {
        listOf(Color(0xB8C5CAD3), Color(0x9ED0D5DE), Color(0xB8C5CAD3))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                splashOriginInRoot = coords.positionInRoot()
            }
            .testTag("galaxy_ai_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Soft frosted blur-tinted scrim (real RenderEffect blur runs on underlying viewport in MainActivity)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = veilAlpha.value }
                .background(Brush.verticalGradient(veilColors))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = veilAlpha.value * 0.42f }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ZynxCyanGlow.copy(alpha = 0.22f),
                            ZynxVioletGlow.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
        )

        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val startSizePx = with(density) { startLogoDp.toPx() }
        val fallbackSizePx = with(density) { 92.dp.toPx() }

        val p = glideProgress.value
        val hasTarget = targetLogoCenterInRoot != null && targetLogoSizePx > 0f
        val startCenterX = screenW / 2f
        val startCenterY = screenH / 2f

        // Always land in the middle hero logo (fallback to screen center, never top corner!)
        val targetLocalCenter = if (hasTarget) {
            Offset(
                x = targetLogoCenterInRoot!!.x - splashOriginInRoot.x,
                y = targetLogoCenterInRoot.y - splashOriginInRoot.y
            )
        } else {
            Offset(x = startCenterX, y = startCenterY)
        }
        val effectiveTargetSizePx = if (hasTarget) targetLogoSizePx else fallbackSizePx
        val endScale = if (startSizePx > 0f) (effectiveTargetSizePx / startSizePx) else 0.56f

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
