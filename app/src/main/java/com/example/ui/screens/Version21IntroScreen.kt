package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ElectricScooter
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.RabbitViewModel
import com.example.ui.components.ByMahmoudCompactLiveBadge
import com.example.ui.components.RabbitLineDrawingLogo
import com.example.ui.components.springTouchBounce
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.util.rememberLiquidHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Brand-New Rabbit AI One-Time Launch Experience:
 * - Single-screen Liquid Blurry vertical timeline story with 3 staggered Bento chapters.
 * - Header: Floating Liquid Blurry orb drawing the new monoline spiral Rabbit logo via trimPathEnd animation.
 * - 3 Interactive Visual Mini-Widgets (no text walls):
 *   1) Pulsing "Hey Rabbit" voice-wave pill triggering a glowing water-wave ripple.
 *   2) Compact Liquid Blurry route card showing live battery % & ETA gliding into place.
 *   3) Side-button wake-up gesture phone frame lighting up on long-press.
 * - Footer CTA: Full-width Liquid Blurry "Start Using Rabbit AI" pill with gentle shimmer sweep.
 */
@Composable
fun Version21IntroScreen(
    viewModel: RabbitViewModel,
    isDarkTheme: Boolean = true,
    onFinish: () -> Unit
) {
    val haptics = rememberLiquidHaptics()
    val isArabic by viewModel.isArabic.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Neutral OLED Black/Charcoal vs Eye-Comfortable Mist Canvas (zero blue background tint)
    val canvasBg = if (isDarkTheme) Color(0xFF000000) else Color(0xFFECEEF2)
    val textPrimary = if (isDarkTheme) Color(0xFFF1F3F4) else Color(0xFF1F1F1F)
    val textSecondary = if (isDarkTheme) Color(0xFF9AA0A6) else Color(0xFF5F6368)
    val mintAccent = Color(0xFF2CEAA3)
    val cyanAccent = Color(0xFF18D2D8)
    val electricBlue = Color(0xFF3B82F6)
    val violetAccent = Color(0xFFA855F7)

    // Spring-driven staggered timeline choreography
    val orbScale = remember { Animatable(0.76f) }
    val orbAlpha = remember { Animatable(0f) }
    val logoTrimEnd = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val timelineProgress = remember { Animatable(0f) }

    val chapter1Reveal = remember { Animatable(0f) }
    val chapter2Reveal = remember { Animatable(0f) }
    val chapter3Reveal = remember { Animatable(0f) }
    val routeGlide = remember { Animatable(0f) }
    val ctaReveal = remember { Animatable(0f) }
    val screenExitAlpha = remember { Animatable(1f) }

    var voicePulseNonce by remember { mutableIntStateOf(0) }
    var routeReplayNonce by remember { mutableIntStateOf(0) }
    var sideWakeNonce by remember { mutableIntStateOf(0) }
    var selectedIntroTab by remember { mutableIntStateOf(0) }

    val infiniteTransition = rememberInfiniteTransition(label = "TimelineLiquidLoops")
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "CtaShimmerSweep"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "VoiceWaveLoop"
    )

    LaunchedEffect(Unit) {
        haptics.lightTick()

        // 1. Floating Liquid Glass orb springs in & monoline spiral Rabbit draws via trimPathEnd
        launch { orbAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
        launch {
            orbScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        delay(120)
        logoTrimEnd.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
        )
        haptics.successRipple()
        launch { titleAlpha.animateTo(1f, tween(260)) }

        // 2. Vertical timeline spine + staggered 3 Bento chapters spring in one by one
        launch { timelineProgress.animateTo(1f, tween(1150, easing = FastOutSlowInEasing)) }

        delay(140)
        launch {
            chapter1Reveal.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        delay(220)
        voicePulseNonce++

        delay(160)
        launch {
            chapter2Reveal.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            delay(120)
            routeGlide.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)
            )
        }

        delay(260)
        launch {
            chapter3Reveal.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        delay(180)
        sideWakeNonce++

        delay(180)
        ctaReveal.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        )
    }

    val handleFinish: () -> Unit = {
        haptics.successRipple()
        coroutineScope.launch {
            screenExitAlpha.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
            onFinish()
        }
    }

    BackHandler {
        if (selectedIntroTab > 0) {
            haptics.lightTick()
            selectedIntroTab -= 1
        } else {
            handleFinish()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .alpha(screenExitAlpha.value)
            .testTag("version_21_intro_container")
    ) {
        // Subtle ambient prismatic liquid glow behind frosted glass layers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mintAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.24f, h * 0.16f),
                    radius = w * 0.70f
                ),
                radius = w * 0.70f,
                center = Offset(w * 0.24f, h * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        violetAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.80f, h * 0.74f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.80f, h * 0.74f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- TOP BAR: Compact Brand Lockup + Skip Pill ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "RABBIT AI",
                        color = textPrimary,
                        fontFamily = OrbitronFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    ByMahmoudCompactLiveBadge(
                        text = "| By Mahmoud",
                        isDark = isDarkTheme,
                        fontSize = 10.5.sp,
                        showSparkle = false
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .springTouchBounce()
                        .clip(RoundedCornerShape(100.dp))
                        .background(
                            if (isDarkTheme) Color(0xB3131314)
                            else Color(0xB3ECEEF2)
                        )
                        .clickable { handleFinish() }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isArabic) "تخطي" else "Skip",
                        color = textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // --- SCROLLABLE STORY BODY ---
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 6.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. HEADER ORB: Monoline Spiral Logo draws via trimPathEnd inside Liquid Blurry Orb
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = orbAlpha.value
                            scaleX = orbScale.value
                            scaleY = orbScale.value
                        }
                        .clickable {
                            haptics.lightTick()
                            coroutineScope.launch {
                                logoTrimEnd.snapTo(0f)
                                logoTrimEnd.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(780, easing = FastOutSlowInEasing)
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    RealLiquidGlassSurface(
                        isDark = isDarkTheme,
                        shape = CircleShape,
                        blurRadiusPx = 88f,
                        shadowElevation = if (isDarkTheme) 8.dp else 12.dp,
                        modifier = Modifier.size(112.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            RabbitLineDrawingLogo(
                                drawProgress = logoTrimEnd.value,
                                size = 86.dp,
                                strokeWidth = 4.6.dp,
                                showGlowSpark = true
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = titleAlpha.value
                        translationY = (1f - titleAlpha.value) * 14f
                    }
                ) {
                    Text(
                        text = if (isArabic) "تعرّف على Rabbit AI" else "Meet Rabbit AI",
                        color = textPrimary,
                        fontFamily = OrbitronFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isArabic) "صُنع لـ Rabbit Mobility • ضبابية سائلة تفاعلية"
                        else "Liquid Blurry Assistant • Made for Rabbit Mobility",
                        color = textSecondary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. 4-TAB INTERACTIVE FEATURE SUMMARY SWITCHER
                val introTabs = remember(isArabic) {
                    if (isArabic) {
                        listOf("نظرة عامة", "الصوت والاستيقاظ", "المسارات الذكية", "الأسطول والنظام")
                    } else {
                        listOf("Overview", "Voice & Wake", "Smart Routes", "Fleet & ZynxOS")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("intro_tabs_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    introTabs.forEachIndexed { index, title ->
                        val selected = selectedIntroTab == index
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(
                                    if (selected) {
                                        if (isDarkTheme) Color(0xFF282B30) else Color(0xFFFFFFFF)
                                    } else {
                                        if (isDarkTheme) Color(0x8A16181C) else Color(0x99E5E9F0)
                                    }
                                )
                                .clickable {
                                    haptics.lightTick()
                                    selectedIntroTab = index
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("intro_tab_$index"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                color = if (selected) mintAccent else textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. TABBED VISUAL EXPLANATION CONTENT
                AnimatedContent(
                    targetState = selectedIntroTab,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (fadeIn(tween(220)) + slideInHorizontally { w -> if (forward) w / 6 else -w / 6 })
                            .togetherWith(
                                fadeOut(tween(150)) + slideOutHorizontally { w -> if (forward) -w / 8 else w / 8 }
                            )
                            .using(SizeTransform(clip = false))
                    },
                    label = "IntroTabsTransition"
                ) { tabIdx ->
                    when (tabIdx) {
                        0 -> {
                            // TAB 0: VERTICAL TIMELINE STORY WITH 3 STAGGERED INTERACTIVE BENTO MINI-WIDGETS
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val trackX = 16.dp.toPx()
                                    val startY = 24.dp.toPx()
                                    val endY = (size.height - 28.dp.toPx()).coerceAtLeast(startY + 10f)
                                    val currentEndY = startY + (endY - startY) * timelineProgress.value

                                    drawLine(
                                        color = textSecondary.copy(alpha = 0.16f),
                                        start = Offset(trackX, startY),
                                        end = Offset(trackX, endY),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    if (timelineProgress.value > 0.02f) {
                                        drawLine(
                                            brush = Brush.verticalGradient(
                                                listOf(mintAccent, cyanAccent, electricBlue, violetAccent)
                                            ),
                                            start = Offset(trackX, startY),
                                            end = Offset(trackX, currentEndY),
                                            strokeWidth = 2.5.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    TimelineChapterRow(
                                        stepLabel = "01",
                                        nodeAccent = mintAccent,
                                        reveal = chapter1Reveal.value,
                                        density = density,
                                        isDark = isDarkTheme,
                                        staggerEndPadding = 16.dp
                                    ) {
                                        HeyRabbitVoiceChapterCard(
                                            isDark = isDarkTheme,
                                            isArabic = isArabic,
                                            wavePhase = wavePhase,
                                            pulseNonce = voicePulseNonce,
                                            mintAccent = mintAccent,
                                            cyanAccent = cyanAccent,
                                            textPrimary = textPrimary,
                                            textSecondary = textSecondary,
                                            onPulse = {
                                                haptics.lightTick()
                                                voicePulseNonce++
                                            }
                                        )
                                    }

                                    TimelineChapterRow(
                                        stepLabel = "02",
                                        nodeAccent = electricBlue,
                                        reveal = chapter2Reveal.value,
                                        density = density,
                                        isDark = isDarkTheme,
                                        staggerStartPadding = 16.dp
                                    ) {
                                        RouteGliderChapterCard(
                                            isDark = isDarkTheme,
                                            isArabic = isArabic,
                                            glideProgress = routeGlide.value,
                                            replayNonce = routeReplayNonce,
                                            mintAccent = mintAccent,
                                            electricBlue = electricBlue,
                                            textPrimary = textPrimary,
                                            textSecondary = textSecondary,
                                            onReplay = {
                                                haptics.lightTick()
                                                routeReplayNonce++
                                            }
                                        )
                                    }

                                    TimelineChapterRow(
                                        stepLabel = "03",
                                        nodeAccent = violetAccent,
                                        reveal = chapter3Reveal.value,
                                        density = density,
                                        isDark = isDarkTheme,
                                        staggerEndPadding = 12.dp
                                    ) {
                                        SideButtonWakeChapterCard(
                                            isDark = isDarkTheme,
                                            isArabic = isArabic,
                                            triggerNonce = sideWakeNonce,
                                            mintAccent = mintAccent,
                                            cyanAccent = cyanAccent,
                                            violetAccent = violetAccent,
                                            textPrimary = textPrimary,
                                            textSecondary = textSecondary,
                                            onTriggerWake = {
                                                haptics.successRipple()
                                                sideWakeNonce++
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            // TAB 1: VOICE ASSISTANT, FLOATING TRANSPARENT POPUP & DEVICE ACTIONS
                            IntroTabSummaryColumn(
                                isDark = isDarkTheme,
                                cards = listOf(
                                    IntroSummaryItem(
                                        icon = Icons.Default.Mic,
                                        accent = mintAccent,
                                        title = if (isArabic) "نافذة منبثقة شفافة 100%" else "100% Transparent Popup Chat",
                                        summary = if (isArabic) {
                                            "فقاعات المحادثة تطفو مباشرة فوق شاشتك بدون أي خلفية داكنة أو صناديق مزعجة."
                                        } else {
                                            "User and AI bubbles float cleanly over any screen with zero opaque box or dim scrim."
                                        }
                                    ),
                                    IntroSummaryItem(
                                        icon = Icons.Default.TouchApp,
                                        accent = cyanAccent,
                                        title = if (isArabic) "استيقاظ فوري بالزر الجانبي" else "Side-Button Quick Wake",
                                        summary = if (isArabic) {
                                            "عيّن Rabbit AI كمساعد افتراضي واستدعِ البحث الصوتي والكتابي بضغطة مطولة."
                                        } else {
                                            "Set Rabbit AI as your default assistant to wake live dictation and voice TTS anytime."
                                        }
                                    ),
                                    IntroSummaryItem(
                                        icon = Icons.Default.Tune,
                                        accent = violetAccent,
                                        title = if (isArabic) "تقدم المحادثة وتنفيذ المهام" else "Chat Progress & Device Actions",
                                        summary = if (isArabic) {
                                            "تابع تقدم الإجابة لحظياً واطلب فتح التطبيقات أو رسم مسار أو ضبط منبه بأمر واحد."
                                        } else {
                                            "Track live reply progress inside Pop-up Settings and trigger Camera, WhatsApp, or Map routes."
                                        }
                                    )
                                ),
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                        }

                        2 -> {
                            // TAB 2: SMART ROUTE & BATTERY ESTIMATOR + LIVE RADAR MAP
                            IntroTabSummaryColumn(
                                isDark = isDarkTheme,
                                cards = listOf(
                                    IntroSummaryItem(
                                        icon = Icons.Default.Map,
                                        accent = electricBlue,
                                        title = if (isArabic) "خرائط MapLibre ثلاثية الأبعاد وقمر صناعي" else "Live Radar Map & Global GPS",
                                        summary = if (isArabic) {
                                            "تحديد موقعك الحالي مع نبض رادار حي، وبحث دقيق للشوارع، وطبقات عادي وقمر صناعي و3D."
                                        } else {
                                            "Live GPS radar pulse, global & Egypt street search, plus Normal, Satellite, Hybrid, and 3D views."
                                        }
                                    ),
                                    IntroSummaryItem(
                                        icon = Icons.Default.BatteryChargingFull,
                                        accent = mintAccent,
                                        title = if (isArabic) "حساب البطارية والتكلفة والوقت" else "Smart Route, Battery & Fare",
                                        summary = if (isArabic) {
                                            "تقدير فوري لاستهلاك البطارية، ووقت الرحلة حسب الزحام، والتكلفة بالجنيه قبل التحرك."
                                        } else {
                                            "Real-time road distance, congestion ETA, battery % drain, and trip cost estimation before you ride."
                                        }
                                    ),
                                    IntroSummaryItem(
                                        icon = Icons.Default.Route,
                                        accent = cyanAccent,
                                        title = if (isArabic) "توجيه مباشر من المساعد AI" else "Voice-to-Map Routing",
                                        summary = if (isArabic) {
                                            "اطلب من Rabbit AI رسم المسار لأي منطقة وسيفتح الخريطة ويطبق الوجهة تلقائياً."
                                        } else {
                                            "Ask Rabbit AI for any route or landmark and jump straight into live interactive navigation."
                                        }
                                    )
                                ),
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                        }

                        else -> {
                            // TAB 3: FLEET TELEMATICS, SPLIT-CLUSTER LAYOUT & ZYNXOS 3 STUDIO
                            IntroTabSummaryColumn(
                                isDark = isDarkTheme,
                                cards = listOf(
                                    IntroSummaryItem(
                                        icon = Icons.Default.Dashboard,
                                        accent = violetAccent,
                                        title = if (isArabic) "تخطيط منقسم للشاشات الأفقية والتابلت" else "Responsive Split-Cluster View",
                                        summary = if (isArabic) {
                                            "عند تدوير الهاتف أو فتحه على تابلت، يظهر الدردشة يميناً والقائمة مع أزرار سريعة يساراً."
                                        } else {
                                            "Tilt horizontally or open on tablets/foldables for a side-by-side Chat Pane + Menu Bar & Quick Controls."
                                        }
                                    ),
                                    IntroSummaryItem(
                                        icon = Icons.Default.ElectricScooter,
                                        accent = mintAccent,
                                        title = if (isArabic) "تشخيص الأسطول، المواقع، والفحص البيئي" else "Fleet Hubs, Telematics & Eco Audit",
                                        summary = if (isArabic) {
                                            "استعرض مناطق رابيت، وتقارير الصيانة، وأكواد التليماتكس، وحالة التشغيل بدون إنترنت."
                                        } else {
                                            "Explore Rabbit Mobility hubs, scooter diagnostics, telematics commands, and offline service tools."
                                        }
                                    ),
                                    IntroSummaryItem(
                                        icon = Icons.Default.AutoAwesome,
                                        accent = electricBlue,
                                        title = if (isArabic) "نماذج Rabbit 4 وستوديو ZynxOS 3" else "Rabbit AI Models & User Studio",
                                        summary = if (isArabic) {
                                            "تحليل ذكي ثنائي اللغة، دعم الصور والكاميرا، وتخصيص كامل للألوان والخطوط من ستوديو المستخدم."
                                        } else {
                                            "Multimodal photo Q&A, smart model switching, custom ink/accent palettes, and voice profile selection."
                                        }
                                    )
                                ),
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                        }
                    }
                }
            }

            // --- FOOTER CTA: Full-width Liquid Blurry Pill ("Start Using Rabbit AI") with Shimmer Sweep ---
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = ctaReveal.value
                        translationY = (1f - ctaReveal.value) * 32f
                        scaleX = 0.94f + 0.06f * ctaReveal.value
                        scaleY = 0.94f + 0.06f * ctaReveal.value
                    }
            ) {
                RealLiquidGlassSurface(
                    isDark = isDarkTheme,
                    shape = RoundedCornerShape(100.dp),
                    blurRadiusPx = 92f,
                    isHighlighted = true,
                    shadowElevation = if (isDarkTheme) 8.dp else 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    val isFinalTab = selectedIntroTab >= 3
                    Button(
                        onClick = {
                            if (isFinalTab) {
                                handleFinish()
                            } else {
                                haptics.lightTick()
                                selectedIntroTab = (selectedIntroTab + 1).coerceAtMost(3)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("intro_launch_app_button"),
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = textPrimary
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            mintAccent.copy(alpha = if (isDarkTheme) 0.24f else 0.28f),
                                            electricBlue.copy(alpha = if (isDarkTheme) 0.22f else 0.20f),
                                            violetAccent.copy(alpha = if (isDarkTheme) 0.24f else 0.22f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // Gentle shimmer light sweep across the Liquid Glass CTA pill
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sweepX = size.width * shimmerProgress
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = if (isDarkTheme) 0.26f else 0.55f),
                                            Color.Transparent
                                        ),
                                        start = Offset(sweepX - size.width * 0.25f, 0f),
                                        end = Offset(sweepX + size.width * 0.25f, size.height)
                                    )
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isFinalTab) {
                                        if (isArabic) "ابدأ استخدام Rabbit AI" else "Start Using Rabbit AI"
                                    } else {
                                        if (isArabic) "التالي" else "Next"
                                    },
                                    color = textPrimary,
                                    fontFamily = OrbitronFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.4.sp
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = mintAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineChapterRow(
    stepLabel: String,
    nodeAccent: Color,
    reveal: Float,
    density: androidx.compose.ui.unit.Density,
    isDark: Boolean,
    staggerStartPadding: androidx.compose.ui.unit.Dp = 0.dp,
    staggerEndPadding: androidx.compose.ui.unit.Dp = 0.dp,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = reveal.coerceIn(0f, 1f)
                translationY = (1f - reveal) * with(density) { 26.dp.toPx() }
                scaleX = 0.92f + 0.08f * reveal
                scaleY = 0.92f + 0.08f * reveal
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Timeline dot badge anchored at x = 16dp (borderless neutral translucent dot)
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    if (isDark) Color(0xB3131314) else Color(0xB3ECEEF2)
                )
                .background(nodeAccent.copy(alpha = if (isDark) 0.18f else 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepLabel,
                color = nodeAccent,
                fontFamily = OrbitronFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black
            )
        }

        Spacer(modifier = Modifier.width(10.dp + staggerStartPadding))

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(end = staggerEndPadding)
        ) {
            content()
        }
    }
}

/**
 * Chapter 01 Mini-Widget: Live pulsing "Hey Rabbit" voice-wave pill triggering a glowing water-wave ripple.
 */
@Composable
private fun HeyRabbitVoiceChapterCard(
    isDark: Boolean,
    isArabic: Boolean,
    wavePhase: Float,
    pulseNonce: Int,
    mintAccent: Color,
    cyanAccent: Color,
    textPrimary: Color,
    textSecondary: Color,
    onPulse: () -> Unit
) {
    val rippleProgress = remember { Animatable(1f) }
    LaunchedEffect(pulseNonce) {
        if (pulseNonce > 0) {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
    }

    RealLiquidGlassSurface(
        isDark = isDark,
        shape = RoundedCornerShape(24.dp),
        blurRadiusPx = 88f,
        shadowElevation = if (isDark) 6.dp else 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPulse() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Glowing multi-ring water-wave ripple inside the card
            Canvas(modifier = Modifier.matchParentSize()) {
                val p = rippleProgress.value
                if (p < 0.99f) {
                    val center = Offset(size.width * 0.84f, size.height * 0.50f)
                    val maxR = size.width * 0.85f
                    for (ring in 0..2) {
                        val rp = (p - ring * 0.14f).coerceIn(0f, 1f)
                        if (rp > 0f && rp < 1f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        mintAccent.copy(alpha = (1f - rp) * 0.42f),
                                        cyanAccent.copy(alpha = (1f - rp) * 0.25f)
                                    ),
                                    center = center,
                                    radius = (maxR * rp).coerceAtLeast(4f)
                                ),
                                radius = maxR * rp,
                                center = center,
                                style = Stroke(width = (3.dp.toPx() * (1f - rp)).coerceAtLeast(1f))
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "أمر صوتي فوري" else "Instant Voice",
                        color = mintAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) "اضغط للموجة" else "Tap to ripple",
                        color = textSecondary,
                        fontSize = 10.sp
                    )
                }

                // Floating borderless "Hey Rabbit" voice-wave pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(100.dp))
                        .background(
                            if (isDark) Color(0xB3131314)
                            else Color(0xB3ECEEF2)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isArabic) "\"يا رابيت\"" else "\"Hey Rabbit\"",
                        color = textPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Live pulsing voice waveform bars
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(22.dp)
                    ) {
                        for (i in 0 until 9) {
                            val amp = (0.28f + 0.72f * abs(sin(wavePhase + i * 0.55f))).coerceIn(0.25f, 1f)
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(5.dp + 15.dp * amp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(listOf(mintAccent, cyanAccent))
                                    )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(mintAccent.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Mic",
                            tint = mintAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Chapter 02 Mini-Widget: Compact Liquid Glass route card showing live battery % and ETA gliding into place.
 */
@Composable
private fun RouteGliderChapterCard(
    isDark: Boolean,
    isArabic: Boolean,
    glideProgress: Float,
    replayNonce: Int,
    mintAccent: Color,
    electricBlue: Color,
    textPrimary: Color,
    textSecondary: Color,
    onReplay: () -> Unit
) {
    val interactiveGlide = remember { Animatable(0f) }
    LaunchedEffect(glideProgress, replayNonce) {
        if (replayNonce > 0) {
            interactiveGlide.snapTo(0f)
            interactiveGlide.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }
    val p = if (replayNonce > 0) interactiveGlide.value else glideProgress
    val batteryPct = (p * 84f).roundToInt()
    val etaMin = (11f * (0.4f + 0.6f * p)).roundToInt().coerceAtLeast(1)

    RealLiquidGlassSurface(
        isDark = isDark,
        shape = RoundedCornerShape(24.dp),
        blurRadiusPx = 88f,
        shadowElevation = if (isDark) 6.dp else 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onReplay() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Route,
                        contentDescription = null,
                        tint = electricBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isArabic) "الجامعة الأمريكية ← الزمالك" else "AUC Hub → Zamalek",
                        color = textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Gliding ETA pill (borderless)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = (1f - p) * 44f
                            alpha = p.coerceIn(0f, 1f)
                        }
                        .clip(RoundedCornerShape(100.dp))
                        .background(electricBlue.copy(alpha = 0.18f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isArabic) "$etaMin د • 4.2 كم" else "$etaMin min • 4.2 km",
                        color = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Battery gauge gliding smoothly across
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BatteryChargingFull,
                    contentDescription = "Battery Level",
                    tint = mintAccent,
                    modifier = Modifier.size(16.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(textSecondary.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((0.84f * p).coerceIn(0.03f, 1f))
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(listOf(mintAccent, electricBlue))
                            )
                    )
                }
                Text(
                    text = "${batteryPct}%",
                    color = mintAccent,
                    fontFamily = OrbitronFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

/**
 * Chapter 03 Mini-Widget: Side-button wake-up gesture visual showing a phone frame lighting up on long-press.
 */
@Composable
private fun SideButtonWakeChapterCard(
    isDark: Boolean,
    isArabic: Boolean,
    triggerNonce: Int,
    mintAccent: Color,
    cyanAccent: Color,
    violetAccent: Color,
    textPrimary: Color,
    textSecondary: Color,
    onTriggerWake: () -> Unit
) {
    val pressProgress = remember { Animatable(0f) }
    val wakeGlow = remember { Animatable(0f) }

    LaunchedEffect(triggerNonce) {
        if (triggerNonce > 0) {
            pressProgress.snapTo(0f)
            wakeGlow.snapTo(0f)
            pressProgress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            wakeGlow.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow))
            delay(500)
            pressProgress.animateTo(0.35f, tween(320))
        }
    }

    val liveGlow by animateFloatAsState(
        targetValue = wakeGlow.value,
        label = "PhoneWakeGlow"
    )

    RealLiquidGlassSurface(
        isDark = isDark,
        shape = RoundedCornerShape(24.dp),
        blurRadiusPx = 88f,
        shadowElevation = if (isDark) 6.dp else 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTriggerWake() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Animated Phone Frame lighting up when side button is long-pressed
            Box(
                modifier = Modifier.size(width = 58.dp, height = 74.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bodyW = size.width * 0.72f
                    val bodyH = size.height * 0.90f
                    val left = (size.width - bodyW) * 0.38f
                    val top = (size.height - bodyH) * 0.5f

                    // Phone screen wake glow inside frame
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                if (isDark) Color(0xFF141619) else Color(0xFFEDF2F7),
                                mintAccent.copy(alpha = 0.25f * liveGlow),
                                violetAccent.copy(alpha = 0.28f * liveGlow)
                            )
                        ),
                        topLeft = Offset(left, top),
                        size = Size(bodyW, bodyH),
                        cornerRadius = CornerRadius(10.dp.toPx())
                    )

                    // Phone bezel frame
                    drawRoundRect(
                        color = if (liveGlow > 0.2f) Color.White.copy(alpha = 0.78f) else textSecondary.copy(alpha = 0.45f),
                        topLeft = Offset(left, top),
                        size = Size(bodyW, bodyH),
                        cornerRadius = CornerRadius(10.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )

                    // Side power button on right edge lighting up
                    val btnX = left + bodyW + 1.5.dp.toPx()
                    val btnTop = top + bodyH * 0.28f
                    val btnH = bodyH * 0.26f
                    if (liveGlow > 0.05f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    mintAccent.copy(alpha = 0.65f * liveGlow),
                                    violetAccent.copy(alpha = 0.35f * liveGlow),
                                    Color.Transparent
                                ),
                                center = Offset(btnX, btnTop + btnH * 0.5f),
                                radius = 16.dp.toPx() * (0.6f + 0.5f * liveGlow)
                            ),
                            radius = 16.dp.toPx() * (0.6f + 0.5f * liveGlow),
                            center = Offset(btnX, btnTop + btnH * 0.5f)
                        )
                    }
                    drawLine(
                        color = if (pressProgress.value > 0.4f) mintAccent else textSecondary,
                        start = Offset(btnX, btnTop),
                        end = Offset(btnX, btnTop + btnH),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Mini assistant pill glowing inside phone screen on wake
                    if (liveGlow > 0.1f) {
                        val pillW = bodyW * 0.78f * liveGlow
                        val pillH = 8.dp.toPx()
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(mintAccent, cyanAccent, violetAccent)),
                            topLeft = Offset(left + (bodyW - pillW) * 0.5f, top + bodyH - 13.dp.toPx()),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = violetAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isArabic) "استيقاظ بالزر الجانبي" else "Side-Button Wake",
                        color = textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (isArabic) "اضغط مطولاً لاستدعاء المساعد فوق أي تطبيق"
                    else "Long-press power button anywhere",
                    color = textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class IntroSummaryItem(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: Color,
    val title: String,
    val summary: String
)

@Composable
private fun IntroTabSummaryColumn(
    isDark: Boolean,
    cards: List<IntroSummaryItem>,
    textPrimary: Color,
    textSecondary: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        cards.forEach { item ->
            RealLiquidGlassSurface(
                isDark = isDark,
                shape = RoundedCornerShape(22.dp),
                blurRadiusPx = 72f,
                shadowElevation = if (isDark) 6.dp else 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(item.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = item.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = item.title,
                            color = textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.summary,
                            color = textSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
