package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Shadow
import com.example.ui.GoogleUserAccount
import com.example.ui.theme.OrbitronFontFamily
import com.example.util.LocalUserAccount
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

private val GOOGLE_AI_AD_SPECTRUM = listOf(
    Color(0xFF4285F4), // Electric Google Blue
    Color(0xFF00F0FF), // Gemini Cyan
    Color(0xFF10D876), // Vivid Emerald Mint
    Color(0xFFFBBC05), // Solar Gold
    Color(0xFFFF5E7E), // Neon Coral Rose
    Color(0xFFC084FC), // Vivid Violet
    Color(0xFF00F0FF), // Cyan bridge
    Color(0xFF4285F4)  // Seamless Loop Blue
)

/**
 * Pure frameless colorful light-show showcase for "| By Mahmoud":
 * - Zero rectangular boxes, frames, or spinning rect shapes
 * - Soft floating volumetric radial aurora lights glowing organically behind the text
 * - Ultra-colorful animated rainbow spectrum typography across "| By Mahmoud"
 * - Orbiting 4-point twinkling AI sparkles + live comet laser beam underline
 */
@Composable
fun ByMahmoudHeroSpotlight(
    revealProgress: Float = 1f,
    underlineProgress: Float = 1f,
    isDark: Boolean = true,
    fontSize: TextUnit = 20.sp,
    compactMode: Boolean = false,
    badgeText: String = "ZynxOS | By Mahmoud",
    onFiveTaps: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "ByMahmoudHeroLights")
    val twoPi = (2.0 * PI).toFloat()

    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = twoPi,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "HeroOrbitAngle"
    )
    val starSpinDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "HeroStarSpin"
    )
    val textColorShift by infinite.animateFloat(
        initialValue = -140f,
        targetValue = 420f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "HeroTextColorShift"
    )
    val cometFraction by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "HeroCometTravel"
    )
    val pulseGlow by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "HeroPulseGlow"
    )

    val clampedReveal = revealProgress.coerceIn(0f, 1f)
    val hPad = if (compactMode) 12.dp else 18.dp
    val vPad = if (compactMode) 6.dp else 10.dp

    val interactionSource = remember { MutableInteractionSource() }
    val tapModifier = if (onFiveTaps != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null
        ) {
            val now = System.currentTimeMillis()
            tapCount = if (now - lastTapMs <= 2500L) tapCount + 1 else 1
            lastTapMs = now
            if (tapCount >= 5) {
                tapCount = 0
                onFiveTaps()
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .background(Color.Transparent)
            .then(tapModifier)
            .graphicsLayer {
                alpha = clampedReveal
                val s = 0.75f + (0.25f * clampedReveal)
                scaleX = s
                scaleY = s
                translationY = (1f - clampedReveal) * 14f
            }
            .padding(horizontal = hPad, vertical = vPad),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.background(Color.Transparent),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.background(Color.Transparent),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // Crisp twinkling 4-point AI star on transparent background (no glow blob)
                val emblemSize = if (compactMode) 14.dp else 18.dp
                Canvas(modifier = Modifier.size(emblemSize).background(Color.Transparent)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.48f
                    val scalePulse = 0.88f + 0.16f * sin(orbitAngle * 2f)
                    rotate(degrees = starSpinDeg * 0.45f, pivot = c) {
                        val starPath = createRoundedFourPointStarPath(
                            centerX = c.x,
                            centerY = c.y,
                            outerRadius = r * scalePulse,
                            waistFactor = 0.20f,
                            verticalStretch = 1.15f
                        )
                        drawPath(
                            path = starPath,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF00F0FF),
                                    Color(0xFF4285F4),
                                    Color(0xFFFF4D8D),
                                    Color(0xFFFBBC05)
                                )
                            ),
                            style = Fill
                        )
                        drawCircle(color = Color.White, radius = r * 0.22f, center = c)
                    }
                }

                Spacer(modifier = Modifier.width(if (compactMode) 6.dp else 8.dp))

                Text(
                    text = badgeText,
                    style = TextStyle(
                        brush = Brush.linearGradient(
                            colors = GOOGLE_AI_AD_SPECTRUM,
                            start = Offset(textColorShift, 0f),
                            end = Offset(textColorShift + 260f, 36f)
                        ),
                        fontFamily = OrbitronFontFamily,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.55.sp
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(if (compactMode) 3.dp else 5.dp))

            // Dual-layer Live Laser Underline with traveling photon comet spark
            Canvas(
                modifier = Modifier
                    .width(if (compactMode) 118.dp else 148.dp)
                    .height(6.dp)
            ) {
                val drawW = size.width * underlineProgress.coerceIn(0f, 1f)
                if (drawW > 1f) {
                    val y = size.height / 2f
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = GOOGLE_AI_AD_SPECTRUM,
                            startX = textColorShift * 0.4f - 60f,
                            endX = textColorShift * 0.4f + size.width
                        ),
                        start = Offset(0f, y),
                        end = Offset(drawW, y),
                        strokeWidth = 4.6.dp.toPx(),
                        alpha = 0.38f * pulseGlow,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = GOOGLE_AI_AD_SPECTRUM,
                            startX = textColorShift * 0.4f - 60f,
                            endX = textColorShift * 0.4f + size.width
                        ),
                        start = Offset(0f, y),
                        end = Offset(drawW, y),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    val headX = (drawW * cometFraction).coerceIn(0f, drawW)
                    for (trail in 3 downTo 1) {
                        val tx = (headX - trail * 9f).coerceAtLeast(0f)
                        val trailCol = when (trail) {
                            1 -> Color(0xFF00F0FF)
                            2 -> Color(0xFFFF4D8D)
                            else -> Color(0xFFFBBC05)
                        }
                        drawCircle(
                            color = trailCol.copy(alpha = 0.72f / trail),
                            radius = (3.2f - trail * 0.55f).dp.toPx(),
                            center = Offset(tx, y)
                        )
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color(0xFF00F0FF), Color.Transparent),
                            center = Offset(headX, y),
                            radius = 6.5.dp.toPx()
                        ),
                        radius = 6.5.dp.toPx(),
                        center = Offset(headX, y)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.1.dp.toPx(),
                        center = Offset(headX, y)
                    )
                }
            }
        }
    }
}

private val TOP_BAR_AI_GRADIENT = listOf(
    Color(0xFF00F0FF), // Luminous Cyan
    Color(0xFF3B82F6), // Electric Blue
    Color(0xFF8B5CF6), // Deep Violet Purple
    Color(0xFFEC4899), // Vibrant Neon Pink
    Color(0xFF3B82F6), // Electric Blue bridge
    Color(0xFF00F0FF)  // Seamless Cyan loop
)

private val METALLIC_GOLD_OWNER_GRADIENT = listOf(
    Color(0xFF8C6200), // Deep Antique Gold
    Color(0xFFD4AF37), // Classic Metallic Gold
    Color(0xFFFFD700), // Pure Gold
    Color(0xFFFFF5B7), // Specular Shimmer Gold
    Color(0xFFE5B832), // Warm Royal Gold
    Color(0xFF8C6200)  // Seamless Loop
)

fun buildHeaderSignatureLabels(
    googleAccount: GoogleUserAccount,
    localAccount: LocalUserAccount? = null
): List<String> {
    if (localAccount != null) {
        val cleanLocalName = localAccount.effectiveDisplayName.trim()
        val isOwner = localAccount.isVerifiedOwner
        val labels = mutableListOf("| By Mahmoud")
        if (cleanLocalName.isNotBlank() &&
            !cleanLocalName.equals("User", ignoreCase = true) &&
            !cleanLocalName.equals("Guest", ignoreCase = true)
        ) {
            if (isOwner) {
                labels.add("| $cleanLocalName · Owner")
            } else {
                labels.add("| $cleanLocalName")
            }
        } else if (isOwner) {
            labels.add("| Owner")
        }
        return labels
    }

    val cleanName = googleAccount.displayName.trim()
    val hasRealName = googleAccount.isSignedIn &&
        cleanName.isNotBlank() &&
        !cleanName.equals("Guest", ignoreCase = true) &&
        !cleanName.equals("User", ignoreCase = true)
    return buildList {
        add("| By Mahmoud")
        if (hasRealName) add("| $cleanName")
        if (googleAccount.isOwner) add("| Owner")
    }
}

/**
 * Pure transparent compact signature for top headers & mastheads:
 * - Zero background pill, box, or ambient glow blob behind the text
 * - Vibrant multi-color AI gradient (cyan, blue, purple, pink) applied directly to the text font
 * - Metallic shimmering Gold gradient + subtle golden glow when displaying the Verified Owner state
 */
@Composable
fun ByMahmoudCompactLiveBadge(
    text: String = "By Mahmoud",
    alternateText: String? = null,
    cycleLabels: List<String> = emptyList(),
    cycleIntervalMs: Long = 3200L,
    isDark: Boolean = true,
    fontSize: TextUnit = 11.sp,
    showSparkle: Boolean = false,
    useTestTag: Boolean = false,
    onFiveTaps: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "ByMahmoudCompactLights")

    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val resolvedLabels = remember(text, alternateText, cycleLabels) {
        when {
            cycleLabels.isNotEmpty() -> cycleLabels.filter { it.isNotBlank() }.distinct()
            !alternateText.isNullOrBlank() && alternateText != text -> listOf(text, alternateText)
            else -> listOf(text)
        }.ifEmpty { listOf(text) }
    }

    var activeIndex by remember(resolvedLabels) {
        mutableIntStateOf(0)
    }

    LaunchedEffect(resolvedLabels, cycleIntervalMs) {
        activeIndex = 0
        if (resolvedLabels.size > 1) {
            while (true) {
                delay(cycleIntervalMs.coerceIn(2000L, 5000L))
                activeIndex = (activeIndex + 1) % resolvedLabels.size
            }
        }
    }

    val displayedText = resolvedLabels[activeIndex.coerceIn(0, resolvedLabels.lastIndex)]

    val lightShift by infinite.animateFloat(
        initialValue = -80f,
        targetValue = 220f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "CompactLightShift"
    )
    val starSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "CompactStarSpin"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val tapModifier = if (onFiveTaps != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null
        ) {
            val now = System.currentTimeMillis()
            tapCount = if (now - lastTapMs <= 2500L) tapCount + 1 else 1
            lastTapMs = now
            if (tapCount >= 5) {
                tapCount = 0
                onFiveTaps()
            }
        }
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .background(Color.Transparent)
            .then(tapModifier)
            .springTouchBounce(pressedScale = 0.94f)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (showSparkle) {
            Canvas(modifier = Modifier.size(10.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.48f
                rotate(degrees = starSpin * 0.6f, pivot = c) {
                    val path = createRoundedFourPointStarPath(
                        centerX = c.x,
                        centerY = c.y,
                        outerRadius = r,
                        waistFactor = 0.22f,
                        verticalStretch = 1.15f
                    )
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF00F0FF),
                                Color(0xFF3B82F6),
                                Color(0xFF8B5CF6),
                                Color(0xFFEC4899)
                            )
                        ),
                        style = Fill
                    )
                }
            }
        }

        val textMod = if (useTestTag) Modifier.testTag("by_mahmoud_text") else Modifier
        AnimatedContent(
            targetState = displayedText,
            transitionSpec = {
                ContentTransform(
                    targetContentEnter = fadeIn(tween(340)) +
                        slideInVertically(
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            initialOffsetY = { it / 2 }
                        ) +
                        scaleIn(
                            initialScale = 0.88f,
                            animationSpec = spring(
                                dampingRatio = 0.76f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                    initialContentExit = fadeOut(tween(220)) +
                        slideOutVertically(
                            animationSpec = tween(220),
                            targetOffsetY = { -it / 2 }
                        ) +
                        scaleOut(
                            targetScale = 0.88f,
                            animationSpec = tween(220)
                        )
                )
            },
            label = "TopBarSignatureMorph"
        ) { targetLabel ->
            val isGoldOwnerState = targetLabel.contains("Owner", ignoreCase = true)
            val activeColors = if (isGoldOwnerState) METALLIC_GOLD_OWNER_GRADIENT else TOP_BAR_AI_GRADIENT
            val goldGlow = if (isGoldOwnerState) {
                Shadow(
                    color = Color(0xCCFFD700),
                    offset = Offset.Zero,
                    blurRadius = 10f
                )
            } else {
                null
            }
            Text(
                text = targetLabel,
                style = TextStyle(
                    brush = Brush.linearGradient(
                        colors = activeColors,
                        start = Offset(lightShift, 0f),
                        end = Offset(lightShift + if (isGoldOwnerState) 150f else 135f, 14f)
                    ),
                    shadow = goldGlow,
                    fontSize = fontSize,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = textMod
            )
        }
    }
}
