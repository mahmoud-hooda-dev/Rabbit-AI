package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.RabbitViewModel
import com.example.ui.components.RabbitBrandLogo
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.rememberLiquidHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * ColorOS 17-inspired self-playing "Update Complete · ZynxOS 3.1" fluid launch sequence:
 * - Pure #000000 OLED black backdrop in Dark Mode (zero blue tint).
 * - Transparent cyan-to-purple Rabbit AI logo reveals with an elastic liquid-glass spring animation.
 * - Sleek self-playing typography announces "Update Complete · ZynxOS 3.1", then smoothly morphs into
 *   "Welcome, [Display Name]" (or "Welcome" before sign-up).
 * - Automatically glides and docks the logo into the top header slot and opens home with zero clicks.
 */
@Composable
fun Version21IntroScreen(
    viewModel: RabbitViewModel,
    isDarkTheme: Boolean = true,
    targetLogoCenterInRoot: Offset? = null,
    targetLogoSizePx: Float = 0f,
    onRevealProgressChange: (Float) -> Unit = {},
    onFinish: () -> Unit
) {
    val haptics = rememberLiquidHaptics()
    val isArabic by viewModel.isArabic.collectAsState()
    val activeLocalAccount by viewModel.activeLocalAccount.collectAsState()
    val latestOnFinish by rememberUpdatedState(onFinish)
    val latestOnReveal by rememberUpdatedState(onRevealProgressChange)

    val welcomeText = remember(activeLocalAccount, isArabic) {
        val name = activeLocalAccount?.effectiveDisplayName?.trim().orEmpty()
        if (name.isNotBlank() &&
            !name.equals("User", ignoreCase = true) &&
            !name.equals("Guest", ignoreCase = true)
        ) {
            if (isArabic) "أهلاً، $name" else "Welcome, $name"
        } else {
            if (isArabic) "أهلاً بك" else "Welcome"
        }
    }

    val canvasBg = if (isDarkTheme) Color(0xFF000000) else Color(0xFFECEEF2)
    val textPrimary = if (isDarkTheme) Color(0xFFF5F7FA) else Color(0xFF141518)
    val textSecondary = if (isDarkTheme) Color(0xFFA0A5AC) else Color(0xFF5F6368)

    // Phase 0 = Hidden, Phase 1 = "Update Complete · ZynxOS 3.1", Phase 2 = "Welcome, [Display Name]"
    var textPhase by remember { mutableIntStateOf(0) }
    var splashOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.54f) }
    val ringRipple = remember { Animatable(0f) }
    val backdropAlpha = remember { Animatable(1f) }
    val textContainerAlpha = remember { Animatable(1f) }
    val dockProgress = remember { Animatable(0f) }
    val shimmerLineProgress = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "ColorOsIntroShimmer")
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -160f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ColorOsShimmerShift"
    )

    LaunchedEffect(Unit) {
        latestOnReveal(0f)
        haptics.lightTick()

        // 1. Elastic liquid-glass spring reveal of the transparent Rabbit AI logo + soft glass ring wave
        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = 0.56f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            ringRipple.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 980, easing = CubicBezierEasing(0.18f, 0.9f, 0.3f, 1f))
            )
        }

        delay(420L)
        // 2. "Update Complete · ZynxOS 3.1" glides in with sleek shimmer line
        textPhase = 1
        haptics.successRipple()
        launch {
            shimmerLineProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            )
        }

        delay(1280L)
        // 3. Smooth fluid transition into "Welcome, [Display Name]"
        textPhase = 2

        delay(1180L)
        // 4. Fade text & pure black veil smoothly while docking the transparent logo into the top header
        val revealJob = launch {
            textContainerAlpha.animateTo(0f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
        }
        val bgFadeJob = launch {
            backdropAlpha.animateTo(0f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
        }
        val revealCallbackJob = launch {
            val revealAnim = Animatable(0f)
            revealAnim.animateTo(1f, tween(durationMillis = 540, easing = FastOutSlowInEasing)) {
                latestOnReveal(value)
            }
        }
        val dockJob = launch {
            dockProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 760,
                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                )
            )
        }
        revealJob.join()
        bgFadeJob.join()
        revealCallbackJob.join()
        dockJob.join()

        latestOnReveal(1f)
        latestOnFinish()
    }

    BackHandler {
        latestOnReveal(1f)
        latestOnFinish()
    }

    val startLogoDp = 132.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                splashOriginInRoot = coords.positionInRoot()
            }
            .testTag("version_21_intro_container"),
        contentAlignment = Alignment.Center
    ) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val startSizePx = with(density) { startLogoDp.toPx() }
        val fallbackSizePx = with(density) { 24.dp.toPx() }

        // Pure #000000 OLED backdrop that smoothly reveals the home screen during docking
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha.value }
                .background(canvasBg)
        )

        // Subtle ColorOS 17 elastic liquid-glass ring ripple expanding from logo center
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha.value }
        ) {
            val p = ringRipple.value
            if (p > 0.01f && p < 0.99f) {
                val c = Offset(size.width / 2f, size.height / 2f - 32.dp.toPx())
                val maxR = size.minDimension * 0.44f
                for (ring in 0..1) {
                    val rp = (p - ring * 0.16f).coerceIn(0f, 1f)
                    if (rp > 0f && rp < 1f) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    ZynxCyanGlow.copy(alpha = (1f - rp) * 0.40f),
                                    ZynxElectricBlue.copy(alpha = (1f - rp) * 0.25f),
                                    ZynxVioletGlow.copy(alpha = (1f - rp) * 0.40f),
                                    ZynxCyanGlow.copy(alpha = (1f - rp) * 0.40f)
                                ),
                                center = c
                            ),
                            radius = (maxR * rp).coerceAtLeast(8f),
                            center = c,
                            style = Stroke(width = (2.4.dp.toPx() * (1f - rp)).coerceAtLeast(1f))
                        )
                    }
                }
            }
        }

        // Docking math: smoothly glide transparent logo from center into top header slot
        val pDock = dockProgress.value
        val hasTarget = targetLogoCenterInRoot != null && targetLogoSizePx > 0f
        val startCenterX = screenW / 2f
        val startCenterY = screenH / 2f - with(density) { 32.dp.toPx() }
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
        val endScale = if (startSizePx > 0f) (effectiveTargetSizePx / startSizePx) else 0.18f

        val logoTranslateX = (targetLocalCenter.x - startCenterX) * pDock
        val logoTranslateY = -with(density) { 32.dp.toPx() } +
            (targetLocalCenter.y - startCenterY) * pDock
        val logoCurrentScale = logoScale.value * (1f + (endScale - 1f) * pDock)
        val logoCurrentAlpha = if (hasTarget) {
            logoAlpha.value
        } else {
            logoAlpha.value * (1f - ((pDock - 0.72f) / 0.28f).coerceIn(0f, 1f))
        }

        RabbitBrandLogo(
            size = startLogoDp,
            framed = false,
            animateGlow = false,
            modifier = Modifier
                .graphicsLayer {
                    translationX = logoTranslateX
                    translationY = logoTranslateY
                    scaleX = logoCurrentScale
                    scaleY = logoCurrentScale
                    alpha = logoCurrentAlpha
                }
                .testTag("intro_flying_rabbit_logo")
        )

        // Self-playing ColorOS 17 fluid typography below the logo
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 148.dp, start = 28.dp, end = 28.dp)
                .graphicsLayer {
                    alpha = textContainerAlpha.value
                    translationY = (1f - textContainerAlpha.value) * 18f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedContent(
                targetState = textPhase,
                transitionSpec = {
                    (fadeIn(tween(380, easing = FastOutSlowInEasing)) +
                        slideInVertically(
                            animationSpec = spring(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            initialOffsetY = { it / 2 }
                        ))
                        .togetherWith(
                            fadeOut(tween(240, easing = FastOutSlowInEasing)) +
                                slideOutVertically(
                                    animationSpec = tween(240),
                                    targetOffsetY = { -it / 2 }
                                )
                        )
                },
                label = "UpdateCompleteWelcomeMorph"
            ) { phase ->
                when (phase) {
                    1 -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isArabic) "اكتمل التحديث · ZynxOS 3.1" else "Update Complete · ZynxOS 3.1",
                                style = TextStyle(
                                    brush = Brush.linearGradient(
                                        colors = listOf(ZynxCyanGlow, Color.White, ZynxVioletGlow, ZynxCyanGlow),
                                        start = Offset(shimmerShift, 0f),
                                        end = Offset(shimmerShift + 260f, 16f)
                                    ),
                                    fontFamily = OrbitronFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp,
                                    textAlign = TextAlign.Center
                                ),
                                modifier = Modifier.testTag("intro_update_complete_text")
                            )
                            Text(
                                text = if (isArabic) "تم الترقية إلى Rabbit AI V3.1.0" else "Upgraded to Rabbit AI V3.1.0",
                                color = textSecondary,
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    2 -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = welcomeText,
                                color = textPrimary,
                                fontFamily = OrbitronFontFamily,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.4.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("intro_welcome_user_text")
                            )
                            Text(
                                text = if (isArabic) "جاهز لمساعدتك الآن" else "Ready when you are",
                                color = textSecondary,
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    else -> {
                        Spacer(modifier = Modifier.height(48.dp))
                    }
                }
            }

            // Sleek hairline shimmer accent bar
            Canvas(
                modifier = Modifier
                    .width(120.dp)
                    .height(3.dp)
                    .graphicsLayer { alpha = if (textPhase >= 1) 1f else 0f }
            ) {
                val drawW = size.width * shimmerLineProgress.value.coerceIn(0f, 1f)
                if (drawW > 1f) {
                    val y = size.height / 2f
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(ZynxCyanGlow, ZynxElectricBlue, ZynxVioletGlow),
                            startX = (size.width - drawW) / 2f,
                            endX = (size.width + drawW) / 2f
                        ),
                        start = Offset((size.width - drawW) / 2f, y),
                        end = Offset((size.width + drawW) / 2f, y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
