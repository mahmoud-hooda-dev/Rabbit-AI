package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.RabbitViewModel
import com.example.util.rememberLiquidHaptics
import kotlinx.coroutines.delay
import kotlin.math.hypot

private enum class OfflineTransitionStage {
    BARRIER,
    ANIMATING_REVEAL,
    WORKSPACE
}

/**
 * Coordinates the offline screen experience AND manual Drawer access to Offline Category:
 * - When offline & closed: Shows clean "No Internet Connection" screen with "Open Offline Service"
 *   directly underneath the text
 * - When opened (via "Open Offline Service" or Drawer "Offline Category"):
 *   1. Animates the transparent Rabbit AI line logo smoothly into the center
 *   2. Expands a fluid spring + typewriter horizontal text reveal reading `| Offline Category`
 *      in the signature cyan-blue-purple-pink gradient
 *   3. Circular-reveals directly into [OfflineCategoryWorkspace]
 */
@Composable
fun OfflineBarrierAndCategoryHost(
    viewModel: RabbitViewModel,
    isArabic: Boolean,
    isOfflineServiceOpen: Boolean,
    onOpenOfflineService: () -> Unit,
    onCloseOfflineService: () -> Unit,
    onRetry: () -> Unit
) {
    var stage by remember {
        mutableStateOf(
            if (isOfflineServiceOpen) OfflineTransitionStage.ANIMATING_REVEAL else OfflineTransitionStage.BARRIER
        )
    }

    LaunchedEffect(isOfflineServiceOpen) {
        if (!isOfflineServiceOpen) {
            stage = OfflineTransitionStage.BARRIER
        } else if (stage == OfflineTransitionStage.BARRIER) {
            stage = OfflineTransitionStage.ANIMATING_REVEAL
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (stage) {
            OfflineTransitionStage.BARRIER -> {
                OfflineBarrierScreen(
                    isArabic = isArabic,
                    onRetry = onRetry,
                    onOpenOfflineService = {
                        stage = OfflineTransitionStage.ANIMATING_REVEAL
                        onOpenOfflineService()
                    }
                )
            }

            OfflineTransitionStage.ANIMATING_REVEAL -> {
                OfflineCategoryAnimatedRevealOverlay(
                    viewModel = viewModel,
                    onBackToBarrier = {
                        onCloseOfflineService()
                        stage = OfflineTransitionStage.BARRIER
                    },
                    onRetryConnection = onRetry,
                    onRevealComplete = {
                        stage = OfflineTransitionStage.WORKSPACE
                    }
                )
            }

            OfflineTransitionStage.WORKSPACE -> {
                OfflineCategoryWorkspace(
                    viewModel = viewModel,
                    onBackToBarrier = {
                        onCloseOfflineService()
                        stage = OfflineTransitionStage.BARRIER
                    },
                    onRetryConnection = onRetry
                )
            }
        }
    }
}

@Composable
fun OfflineBarrierScreen(
    isArabic: Boolean,
    onRetry: () -> Unit,
    onOpenOfflineService: () -> Unit = {}
) {
    val haptics = rememberLiquidHaptics()

    // Full-screen obsidian barrier telling user No Internet Connection + Open Offline Service action
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF5050811),
                        Color(0xF0020409),
                        Color(0xF5080D1D)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(enabled = false) {}
            .testTag("offline_barrier_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            // Unified Rabbit AI Transparent Line Brand Emblem
            RabbitBrandLogo(
                size = 88.dp,
                framed = false,
                animateGlow = true
            )

            Spacer(modifier = Modifier.height(20.dp))

            // No Internet Connection header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = "No Internet",
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isArabic) "لا يوجد اتصال بالإنترنت" else "No Internet Connection",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isArabic)
                    "يتطلب رابيت AI اتصالاً بالإنترنت للوصول إلى ذكاء Gemini الفوري. يمكنك فتح الخدمة بدون إنترنت لتصفح محادثاتك المحفوظة أو إعادة المحاولة."
                else
                    "Rabbit AI uses cloud Gemini intelligence for live queries. Check your Wi-Fi or mobile data, or open the Offline Service directly below.",
                color = Color(0xFF94A3B8),
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Open Offline Service Interactive Section placed directly underneath the text
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .springTouchBounce(pressedScale = 0.96f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0x2E00F0FF),
                                Color(0x2E3B82F6),
                                Color(0x2E8B5CF6)
                            )
                        )
                    )
                    .border(
                        width = 1.3.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF00F0FF),
                                Color(0xFF3B82F6),
                                Color(0xFFEC4899)
                            )
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable {
                        haptics.click()
                        onOpenOfflineService()
                    }
                    .padding(horizontal = 22.dp, vertical = 14.dp)
                    .testTag("open_offline_service_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Open Offline Service",
                        tint = Color(0xFF00F0FF),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = if (isArabic) "فتح الخدمة بدون إنترنت" else "Open Offline Service",
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.FolderOff,
                        contentDescription = null,
                        tint = Color(0xFFC084FC),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Retry Connection Pill Button underneath
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .springTouchBounce()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF2563EB))
                    .clickable {
                        haptics.click()
                        onRetry()
                    }
                    .padding(horizontal = 28.dp, vertical = 13.dp)
                    .testTag("offline_retry_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Retry",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isArabic) "إعادة المحاولة" else "Retry Connection",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineCategoryAnimatedRevealOverlay(
    viewModel: RabbitViewModel,
    onBackToBarrier: () -> Unit,
    onRetryConnection: () -> Unit,
    onRevealComplete: () -> Unit
) {
    val fullLabel = "| Offline Category"
    var logoTargetVisible by remember { mutableStateOf(false) }
    var expandTextRow by remember { mutableStateOf(false) }
    var revealedChars by remember { mutableIntStateOf(0) }
    var circularRevealTarget by remember { mutableFloatStateOf(0f) }

    val smoothEase = remember { CubicBezierEasing(0.18f, 1.0f, 0.30f, 1.0f) }

    val logoAlpha by animateFloatAsState(
        targetValue = if (logoTargetVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = smoothEase),
        label = "OfflineLogoAlpha"
    )
    val logoScale by animateFloatAsState(
        targetValue = if (logoTargetVisible) 1f else 0.56f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
        label = "OfflineLogoScale"
    )
    val textSlideAlpha by animateFloatAsState(
        targetValue = if (expandTextRow) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "OfflineTextAlpha"
    )
    val circularRevealProgress by animateFloatAsState(
        targetValue = circularRevealTarget,
        animationSpec = tween(durationMillis = 640, easing = smoothEase),
        label = "OfflineCircularReveal"
    )

    val infinite = rememberInfiniteTransition(label = "OfflineRevealSignature")
    val gradientShift by infinite.animateFloat(
        initialValue = -80f,
        targetValue = 280f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "OfflineRevealShift"
    )

    LaunchedEffect(Unit) {
        // Step 1: Center transparent Rabbit AI line logo smoothly
        logoTargetVisible = true
        delay(340L)

        // Step 2: Horizontal spring + typewriter reveal "| Offline Category"
        expandTextRow = true
        for (i in 1..fullLabel.length) {
            revealedChars = i
            delay(36L)
        }
        delay(220L)

        // Step 3: Circular reveal directly into Offline Category workspace
        circularRevealTarget = 1f
        delay(680L)
        onRevealComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040710))
            .testTag("offline_category_reveal_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient radial glow behind centered logo + expanding text
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x3300F0FF),
                        Color(0x228B5CF6),
                        Color.Transparent
                    ),
                    center = c,
                    radius = size.minDimension * 0.45f
                ),
                radius = size.minDimension * 0.45f,
                center = c
            )
        }

        // Centered Logo + Horizontal Spring/Typewriter "| Offline Category" Signature
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.76f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .padding(horizontal = 24.dp)
        ) {
            RabbitBrandLogo(
                size = 64.dp,
                framed = false,
                animateGlow = true,
                modifier = Modifier.graphicsLayer {
                    alpha = logoAlpha
                    scaleX = logoScale
                    scaleY = logoScale
                }
            )

            if (expandTextRow) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = fullLabel.take(revealedChars),
                    style = TextStyle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF00F0FF),
                                Color(0xFF3B82F6),
                                Color(0xFF8B5CF6),
                                Color(0xFFEC4899),
                                Color(0xFF00F0FF)
                            ),
                            start = Offset(gradientShift, 0f),
                            end = Offset(gradientShift + 200f, 24f)
                        ),
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.4.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.graphicsLayer {
                        alpha = textSlideAlpha
                    }
                )
            }
        }

        // Step 3: Expanding Circular Reveal directly into Offline Category Workspace
        if (circularRevealProgress > 0.005f) {
            val circularRevealShape = remember(circularRevealProgress) {
                GenericShape { size, _ ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxRadius = hypot(cx, cy) * 1.05f
                    val r = maxRadius * circularRevealProgress.coerceIn(0f, 1f)
                    addOval(Rect(cx - r, cy - r, cx + r, cy + r))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(circularRevealShape)
            ) {
                OfflineCategoryWorkspace(
                    viewModel = viewModel,
                    onBackToBarrier = onBackToBarrier,
                    onRetryConnection = onRetryConnection
                )
            }

            // Luminous cyan/violet halo tracing the circular reveal wave
            if (circularRevealProgress < 0.98f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxRadius = hypot(cx, cy) * 1.05f
                    val r = maxRadius * circularRevealProgress
                    val ringAlpha = (1f - circularRevealProgress) * 0.78f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.85f to Color.Transparent,
                                0.94f to Color(0xFF00F0FF).copy(alpha = ringAlpha),
                                0.98f to Color(0xFFEC4899).copy(alpha = ringAlpha * 0.8f),
                                1.00f to Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = (r + 14.dp.toPx()).coerceAtLeast(1f)
                        ),
                        radius = (r + 14.dp.toPx()).coerceAtLeast(1f),
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}
