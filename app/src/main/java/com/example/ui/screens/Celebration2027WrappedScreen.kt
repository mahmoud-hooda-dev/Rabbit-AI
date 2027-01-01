package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ChatSession
import com.example.ui.RabbitViewModel
import com.example.ui.components.RabbitBrandLogo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RabbitMint
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.rememberLiquidHaptics
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

private val CelebrationGold = Color(0xFFFFD54F)

data class Wrapped2026Stats(
    val totalChats: Int,
    val totalMessages: Int,
    val userMessages: Int,
    val imagesGenerated: Int,
    val activeDays: Int,
    val longestStreakDays: Int,
    val peakHourLabel: String,
    val topMonthLabel: String,
    val totalReports: Int
)

fun computeWrapped2026Stats(
    sessions: List<ChatSession>,
    persistedImagesCount: Int,
    totalReports: Int,
    isArabic: Boolean
): Wrapped2026Stats {
    val allMessages = sessions.flatMap { it.messages }
    val totalChats = sessions.size
    val totalMessages = allMessages.size
    val userMessages = allMessages.count { it.isUser }
    val sessionImages = allMessages.sumOf { it.generatedBitmaps.size }
    val imagesGenerated = maxOf(persistedImagesCount, sessionImages)

    val cal = Calendar.getInstance()
    val dayKeys = mutableSetOf<Int>()
    val hourCounts = IntArray(24)
    val monthCounts = IntArray(12)

    val timestamps = buildList {
        sessions.forEach { add(it.timestamp) }
        allMessages.forEach { add(it.timestamp) }
    }
    timestamps.forEach { ts ->
        if (ts > 0L) {
            cal.timeInMillis = ts
            val year = cal.get(Calendar.YEAR)
            val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
            dayKeys.add(year * 1000 + dayOfYear)
            hourCounts[cal.get(Calendar.HOUR_OF_DAY)]++
            monthCounts[cal.get(Calendar.MONTH)]++
        }
    }

    val sortedDays = dayKeys.sorted()
    var longestStreak = if (sortedDays.isEmpty()) 0 else 1
    var currentStreak = if (sortedDays.isEmpty()) 0 else 1
    for (i in 1 until sortedDays.size) {
        val prev = sortedDays[i - 1]
        val cur = sortedDays[i]
        val isConsecutive = (cur - prev == 1) ||
            ((cur / 1000) == (prev / 1000) + 1 && (cur % 1000 == 1) && (prev % 1000 >= 365))
        if (isConsecutive) {
            currentStreak++
            if (currentStreak > longestStreak) longestStreak = currentStreak
        } else if (cur != prev) {
            currentStreak = 1
        }
    }

    val peakHourIndex = hourCounts.indices.maxByOrNull { hourCounts[it] }?.takeIf { hourCounts[it] > 0 }
    val peakHourLabel = if (peakHourIndex == null) {
        "—"
    } else {
        val h12 = when (val m = peakHourIndex % 12) {
            0 -> 12
            else -> m
        }
        if (isArabic) {
            val period = if (peakHourIndex < 12) "ص" else "م"
            "$h12 $period"
        } else {
            val period = if (peakHourIndex < 12) "AM" else "PM"
            "$h12 $period"
        }
    }

    val monthsEn = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val monthsAr = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    val topMonthIdx = monthCounts.indices.maxByOrNull { monthCounts[it] }?.takeIf { monthCounts[it] > 0 }
    val topMonthLabel = if (topMonthIdx == null) {
        "—"
    } else {
        if (isArabic) monthsAr[topMonthIdx] else monthsEn[topMonthIdx]
    }

    return Wrapped2026Stats(
        totalChats = totalChats,
        totalMessages = totalMessages,
        userMessages = userMessages,
        imagesGenerated = imagesGenerated,
        activeDays = dayKeys.size,
        longestStreakDays = longestStreak,
        peakHourLabel = peakHourLabel,
        topMonthLabel = topMonthLabel,
        totalReports = totalReports
    )
}

/**
 * One-time 2027 New Year celebration launch animation transitioning smoothly into
 * a real-stats 2026 Wrapped story card deck. Zero fabricated numbers — every figure
 * comes directly from persisted local Room chats, messages, images, and reports.
 */
@Composable
fun Celebration2027WrappedScreen(
    viewModel: RabbitViewModel,
    isDarkTheme: Boolean,
    onRevealProgressChange: (Float) -> Unit = {},
    onFinish: () -> Unit
) {
    val haptics = rememberLiquidHaptics()
    val isArabic by viewModel.isArabic.collectAsState()
    val pastSessions by viewModel.pastSessions.collectAsState()
    val allReports by viewModel.allReports.collectAsState()
    val activeLocalAccount by viewModel.activeLocalAccount.collectAsState()
    val persistedImages by viewModel.persistedGeneratedImagesCount.collectAsState()
    val latestOnFinish by rememberUpdatedState(onFinish)
    val latestOnReveal by rememberUpdatedState(onRevealProgressChange)

    val displayName = remember(activeLocalAccount) {
        activeLocalAccount?.effectiveDisplayName?.trim().orEmpty()
            .takeIf { it.isNotBlank() && !it.equals("User", true) && !it.equals("Guest", true) }
    }

    val stats = remember(pastSessions, persistedImages, allReports.size, isArabic) {
        computeWrapped2026Stats(
            sessions = pastSessions,
            persistedImagesCount = persistedImages,
            totalReports = allReports.size,
            isArabic = isArabic
        )
    }

    // Stage 0: 2027 Celebration Launch; Stages 1..4: 2026 Wrapped Story Cards
    val totalStages = 5
    var stage by remember { mutableIntStateOf(0) }
    var direction by remember { mutableIntStateOf(1) }

    val burstAnim = remember { Animatable(0f) }
    val logoPop = remember { Animatable(0.65f) }

    val infinite = rememberInfiniteTransition(label = "Celebration2027Glow")
    val shimmerShift by infinite.animateFloat(
        initialValue = -220f,
        targetValue = 520f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "GoldShimmer2027"
    )
    val driftPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SparkleDrift"
    )

    LaunchedEffect(Unit) {
        latestOnReveal(0.28f)
        haptics.successRipple()
        logoPop.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow)
        )
        burstAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
        )
        // Auto-advance from the 2027 opening burst into the first 2026 Wrapped card
        delay(2200L)
        if (stage == 0) {
            direction = 1
            stage = 1
        }
    }

    BackHandler {
        if (stage > 0) {
            direction = -1
            stage--
        } else {
            latestOnReveal(1f)
            latestOnFinish()
        }
    }

    val veilBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            listOf(Color(0xEB000000), Color(0xDC08090C), Color(0xEB000000))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xE8B9BFC9), Color(0xDC11141B), Color(0xE8161922))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(veilBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* consume underlying taps */ }
            .testTag("celebration_2027_wrapped_screen")
    ) {
        // Subtle glowing cyan/violet/gold ambient celebration bokeh particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.36f
            val burst = burstAnim.value

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ZynxCyanGlow.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.2f, h * 0.18f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.2f, h * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ZynxVioletGlow.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.72f),
                    radius = w * 0.7f
                ),
                radius = w * 0.7f,
                center = Offset(w * 0.85f, h * 0.72f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CelebrationGold.copy(alpha = if (stage == 0) 0.18f else 0.08f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(cx, cy)
            )

            val particleColors = listOf(CelebrationGold, ZynxCyanGlow, ZynxVioletGlow, RabbitMint, Color.White)
            for (i in 0 until 28) {
                val angle = (i / 28f) * 2f * PI.toFloat() + driftPhase * 0.12f
                val distBase = (0.14f + (i % 5) * 0.095f) * size.minDimension
                val dist = distBase * (0.45f + burst * 0.75f)
                val px = cx + cos(angle) * dist + sin(driftPhase + i) * 14f
                val py = cy + sin(angle) * dist * 1.35f + cos(driftPhase + i * 0.7f) * 18f
                val r = (2.2f + (i % 3) * 1.8f).dp.toPx()
                val alpha = (0.28f + 0.48f * ((sin(driftPhase * 1.8f + i) + 1f) * 0.5f))
                drawCircle(
                    color = particleColors[i % particleColors.size].copy(alpha = alpha),
                    radius = r,
                    center = Offset(px, py)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Progress Segments + Close/Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0 until totalStages) {
                    val filled = i <= stage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (filled) {
                                    Brush.horizontalGradient(listOf(CelebrationGold, ZynxCyanGlow))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0x36FFFFFF), Color(0x36FFFFFF)))
                                }
                            )
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        haptics.lightTick()
                        latestOnReveal(1f)
                        latestOnFinish()
                    },
                    modifier = Modifier.testTag("wrapped_skip_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isArabic) "تخطي" else "Skip",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Main Animated Card Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = stage,
                    transitionSpec = {
                        (fadeIn(tween(340)) + slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                            initialOffsetX = { if (direction >= 0) it / 3 else -it / 3 }
                        )).togetherWith(
                            fadeOut(tween(220)) + slideOutHorizontally(
                                animationSpec = tween(220),
                                targetOffsetX = { if (direction >= 0) -it / 4 else it / 4 }
                            )
                        )
                    },
                    label = "WrappedStageMorph"
                ) { current ->
                    when (current) {
                        0 -> Celebration2027Stage(
                            displayName = displayName,
                            isArabic = isArabic,
                            logoScale = logoPop.value,
                            shimmerShift = shimmerShift
                        )
                        1 -> WrappedConversationsCard(
                            stats = stats,
                            displayName = displayName,
                            isArabic = isArabic,
                            shimmerShift = shimmerShift
                        )
                        2 -> WrappedCreativityCard(
                            stats = stats,
                            isArabic = isArabic
                        )
                        3 -> WrappedRhythmCard(
                            stats = stats,
                            isArabic = isArabic
                        )
                        else -> WrappedFinale2027Card(
                            stats = stats,
                            displayName = displayName,
                            isArabic = isArabic,
                            shimmerShift = shimmerShift
                        )
                    }
                }
            }

            // Bottom Controls (all >= 48.dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (stage > 0) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x20FFFFFF))
                            .border(0.8.dp, Color(0x28FFFFFF), RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.lightTick()
                                direction = -1
                                stage--
                            }
                            .padding(horizontal = 18.dp)
                            .testTag("wrapped_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isArabic) "السابق" else "Back",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                val isLast = stage == totalStages - 1
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (isLast) listOf(CelebrationGold, ZynxCyanGlow, ZynxVioletGlow)
                                else listOf(ZynxCyanGlow, ZynxElectricBlue, ZynxVioletGlow)
                            )
                        )
                        .clickable {
                            haptics.successRipple()
                            if (isLast) {
                                latestOnReveal(1f)
                                latestOnFinish()
                            } else {
                                direction = 1
                                stage++
                            }
                        }
                        .padding(horizontal = 18.dp)
                        .testTag("wrapped_next_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when {
                                stage == 0 -> if (isArabic) "استعرض حصاد 2026" else "See 2026 Wrapped"
                                isLast -> if (isArabic) "ابدأ عام 2027" else "Enter 2027"
                                else -> if (isArabic) "التالي" else "Next"
                            },
                            color = Color(0xFF0A0C10),
                            fontFamily = OrbitronFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF0A0C10),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Celebration2027Stage(
    displayName: String?,
    isArabic: Boolean,
    logoScale: Float,
    shimmerShift: Float
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(horizontal = 12.dp)
    ) {
        RabbitBrandLogo(
            size = 112.dp,
            framed = false,
            animateGlow = false,
            modifier = Modifier.graphicsLayer {
                scaleX = logoScale
                scaleY = logoScale
            }
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(CelebrationGold.copy(alpha = 0.16f))
                .border(0.8.dp, CelebrationGold.copy(alpha = 0.45f), RoundedCornerShape(50.dp))
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (isArabic) "عام سعيد • 2027" else "HAPPY NEW YEAR",
                color = CelebrationGold,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            )
        }

        Text(
            text = "2027",
            style = TextStyle(
                brush = Brush.linearGradient(
                    colors = listOf(CelebrationGold, Color.White, ZynxCyanGlow, ZynxVioletGlow, CelebrationGold),
                    start = Offset(shimmerShift, 0f),
                    end = Offset(shimmerShift + 280f, 40f)
                ),
                fontFamily = OrbitronFontFamily,
                fontSize = 64.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.testTag("celebration_2027_title")
        )

        Text(
            text = if (displayName != null) {
                if (isArabic) "أهلاً بعام جديد مع Rabbit AI يا $displayName"
                else "Cheers to a smarter year ahead, $displayName"
            } else {
                if (isArabic) "عام جديد مليء بالذكاء والانطلاق مع Rabbit AI"
                else "Cheers to a smarter, faster year with Rabbit AI"
            },
            color = Color.White.copy(alpha = 0.85f),
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WrappedConversationsCard(
    stats: Wrapped2026Stats,
    displayName: String?,
    isArabic: Boolean,
    shimmerShift: Float
) {
    val chatsAnim by animateIntAsState(
        targetValue = stats.totalChats,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "WrappedChats"
    )
    val msgsAnim by animateIntAsState(
        targetValue = stats.totalMessages,
        animationSpec = tween(820, easing = FastOutSlowInEasing),
        label = "WrappedMsgs"
    )

    WrappedCardShell(
        badge = if (isArabic) "حصاد 2026 • المحادثات" else "2026 WRAPPED • CHATS",
        accent = ZynxCyanGlow
    ) {
        Text(
            text = if (displayName != null) {
                if (isArabic) "عامك مع Rabbit AI يا $displayName" else "Your 2026 in Rabbit AI, $displayName"
            } else {
                if (isArabic) "حصادك الحقيقي في 2026" else "Your real 2026 recap"
            },
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = "$msgsAnim",
            style = TextStyle(
                brush = Brush.linearGradient(
                    colors = listOf(ZynxCyanGlow, Color.White, RabbitMint),
                    start = Offset(shimmerShift, 0f),
                    end = Offset(shimmerShift + 200f, 30f)
                ),
                fontFamily = OrbitronFontFamily,
                fontSize = 58.sp,
                fontWeight = FontWeight.Black
            )
        )
        Text(
            text = if (isArabic) "رسالة محفوظة محلياً" else "Messages saved on this device",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WrappedStatTile(
                icon = Icons.Default.ChatBubbleOutline,
                value = "$chatsAnim",
                label = if (isArabic) "محادثة" else "Chats",
                accent = ZynxCyanGlow,
                modifier = Modifier.weight(1f)
            )
            WrappedStatTile(
                icon = Icons.Default.AutoAwesome,
                value = "${stats.userMessages}",
                label = if (isArabic) "سؤال منك" else "Prompts",
                accent = RabbitMint,
                modifier = Modifier.weight(1f)
            )
        }
        if (stats.totalMessages == 0) {
            Text(
                text = if (isArabic) "بدايتك الجديدة تبدأ اليوم!" else "Fresh slate — your first 2027 chat awaits!",
                color = CelebrationGold,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WrappedCreativityCard(
    stats: Wrapped2026Stats,
    isArabic: Boolean
) {
    val imagesAnim by animateIntAsState(
        targetValue = stats.imagesGenerated,
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "WrappedImages"
    )
    val streakAnim by animateIntAsState(
        targetValue = stats.longestStreakDays,
        animationSpec = tween(780, easing = FastOutSlowInEasing),
        label = "WrappedStreak"
    )

    WrappedCardShell(
        badge = if (isArabic) "حصاد 2026 • الإبداع والاستمرارية" else "2026 WRAPPED • STREAKS & ART",
        accent = ZynxVioletGlow
    ) {
        Text(
            text = if (isArabic) "خيالك وتفاعلك المستمر" else "Creativity & Consistency",
            color = Color.White,
            fontFamily = OrbitronFontFamily,
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WrappedStatTile(
                icon = Icons.Default.Image,
                value = "$imagesAnim",
                label = if (isArabic) "صورة مولّدة" else "Images",
                accent = ZynxVioletGlow,
                modifier = Modifier.weight(1f)
            )
            WrappedStatTile(
                icon = Icons.Default.LocalFireDepartment,
                value = if (streakAnim > 0) "${streakAnim}d" else "0d",
                label = if (isArabic) "أطول سلسلة" else "Best Streak",
                accent = CelebrationGold,
                modifier = Modifier.weight(1f)
            )
        }
        WrappedStatTile(
            icon = Icons.Default.AutoAwesome,
            value = "${stats.activeDays}",
            label = if (isArabic) "أيام نشطة على جهازك" else "Active Days Logged",
            accent = ZynxCyanGlow,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun WrappedRhythmCard(
    stats: Wrapped2026Stats,
    isArabic: Boolean
) {
    WrappedCardShell(
        badge = if (isArabic) "حصاد 2026 • إيقاعك" else "2026 WRAPPED • RHYTHM",
        accent = RabbitMint
    ) {
        Text(
            text = if (isArabic) "متى كنت الأكثر نشاطاً؟" else "When you shone brightest",
            color = Color.White,
            fontFamily = OrbitronFontFamily,
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
        WrappedStatTile(
            icon = Icons.Default.Schedule,
            value = stats.peakHourLabel,
            label = if (isArabic) "ساعة الذروة المعتادة" else "Peak Chat Hour",
            accent = ZynxCyanGlow,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WrappedStatTile(
                icon = Icons.Default.AutoAwesome,
                value = stats.topMonthLabel,
                label = if (isArabic) "الشهر الأنشط" else "Top Month",
                accent = RabbitMint,
                modifier = Modifier.weight(1f)
            )
            WrappedStatTile(
                icon = Icons.Default.ChatBubbleOutline,
                value = "${stats.totalReports}",
                label = if (isArabic) "تقارير محفوظة" else "Saved Audits",
                accent = CelebrationGold,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WrappedFinale2027Card(
    stats: Wrapped2026Stats,
    displayName: String?,
    isArabic: Boolean,
    shimmerShift: Float
) {
    WrappedCardShell(
        badge = if (isArabic) "جاهز لـ 2027" else "READY FOR 2027",
        accent = CelebrationGold
    ) {
        RabbitBrandLogo(size = 86.dp, framed = false, animateGlow = false)
        Text(
            text = if (displayName != null) {
                if (isArabic) "إلى عام رائع يا $displayName" else "Here's to 2027, $displayName"
            } else {
                if (isArabic) "عام 2027 بين يديك" else "Here's to 2027"
            },
            style = TextStyle(
                brush = Brush.linearGradient(
                    colors = listOf(CelebrationGold, Color.White, ZynxCyanGlow),
                    start = Offset(shimmerShift, 0f),
                    end = Offset(shimmerShift + 220f, 20f)
                ),
                fontFamily = OrbitronFontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
        )
        Text(
            text = String.format(
                Locale.US,
                if (isArabic) "%d محادثة • %d رسالة • %d صورة • أطول سلسلة %d يوم"
                else "%d chats • %d messages • %d images • %d-day best streak",
                stats.totalChats,
                stats.totalMessages,
                stats.imagesGenerated,
                stats.longestStreakDays
            ),
            color = Color.White.copy(alpha = 0.78f),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (isArabic) {
                "يمكنك إعادة عرض احتفالية 2027 وحصاد 2026 في أي وقت من القائمة."
            } else {
                "Replay 2027 Celebration & 2026 Wrapped anytime from the menu."
            },
            color = Color.White.copy(alpha = 0.56f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WrappedCardShell(
    badge: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xA614161D))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.48f), Color(0x18FFFFFF))),
                shape = RoundedCornerShape(30.dp)
            )
            .padding(horizontal = 22.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(accent.copy(alpha = 0.16f))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = badge,
                color = accent,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        content()
    }
}

@Composable
private fun WrappedStatTile(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x14FFFFFF))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = value,
            color = Color.White,
            fontFamily = OrbitronFontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.70f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
