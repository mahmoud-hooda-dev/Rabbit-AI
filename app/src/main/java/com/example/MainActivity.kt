package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.RabbitNavTab
import com.example.ui.RabbitViewModel
import com.example.ui.components.OwnerStudioContent
import com.example.ui.components.RabbitBrandLogo
import com.example.ui.components.RabbitGeminiDrawer
import com.example.ui.components.springTouchBounce
import com.example.ui.screens.CairoHubsScreen
import com.example.ui.screens.CustomerSupportScreen
import com.example.ui.screens.EcoAuditScreen
import com.example.ui.screens.EnterpriseAdvisorScreen
import com.example.ui.screens.SuggestionsScreen
import com.example.ui.screens.TelematicsTerminalScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextMuted
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.RabbitObsidian
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.liquidGlass
import com.example.util.VoiceRecognizerManager
import com.example.util.configureAppCheck
import com.example.util.rememberLiquidHaptics
import kotlinx.coroutines.launch

import android.content.Intent
import com.example.assistant.AssistantWakeActivity
import com.example.ui.components.DefaultAssistantPromptDialog
import com.example.util.AssistantRoleHelper
import com.example.util.SideButtonLocator

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        com.example.ads.RabbitAdMobConfig.ensureInitialized(this)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val initialExternalQuery = intent?.getStringExtra("extra_initial_query")
        val initialRestoreSessionId = intent?.getStringExtra("extra_restore_session_id")
        setContent {
            val viewModel: RabbitViewModel = viewModel()

            // System-wide streaming lifecycle management for GamingTtsManager
            LaunchedEffect(viewModel) {
                viewModel.ttsManager.bindLifecycle(this@MainActivity)
            }

            val themeMode by viewModel.themeMode.collectAsState()
            val customFontColorHex by viewModel.customFontColorHex.collectAsState()
            val fontSizeScale by viewModel.fontSizeScale.collectAsState()
            val accentColorHex by viewModel.accentColorHex.collectAsState()
            val isSystemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemDark
            }

            MyApplicationTheme(
                darkTheme = isDarkTheme,
                customFontColorHex = customFontColorHex,
                fontSizeScale = fontSizeScale,
                accentColorHex = accentColorHex
            ) {
                RabbitAiApp(
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    initialExternalQuery = initialExternalQuery,
                    initialRestoreSessionId = initialRestoreSessionId
                )
            }
        }
    }
}

@Composable
fun RabbitAiApp(
    viewModel: RabbitViewModel = viewModel(),
    isDarkTheme: Boolean = true,
    initialExternalQuery: String? = null,
    initialRestoreSessionId: String? = null
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val googleAccount by viewModel.googleAccount.collectAsState()
    val isArabic by viewModel.isArabic.collectAsState()
    val showVersion21Intro by viewModel.showVersion21Intro.collectAsState()
    val showSplashScreen by viewModel.showSplashScreen.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val showUserStudioWindow by viewModel.showUserStudioWindow.collectAsState()
    val showOwnerStudioWindow by viewModel.showOwnerStudioWindow.collectAsState()
    val showOwnerPinStudioModal by viewModel.showOwnerPinStudioModal.collectAsState()
    val isOfflineServiceOpen by viewModel.isOfflineServiceOpen.collectAsState()

    // Shared VoiceRecognizerManager for bottom Search Bar voice dictation
    val context = LocalContext.current
    val voiceRecognizer = remember(context) { VoiceRecognizerManager(context) }
    DisposableEffect(voiceRecognizer) {
        onDispose { voiceRecognizer.destroy() }
    }

    val haptics = rememberLiquidHaptics()

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    var showDefaultAssistantDialog by remember { mutableStateOf(false) }
    var isDefaultAssistantHeld by remember {
        mutableStateOf(AssistantRoleHelper.isDefaultAssistantHeld(context))
    }
    val sideButtonPlacement = remember(context) { SideButtonLocator.resolvePlacement(context) }

    val assistantRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val heldNow = AssistantRoleHelper.isDefaultAssistantHeld(context)
        isDefaultAssistantHeld = heldNow
        AssistantRoleHelper.markAssistantPromptHandled(context)
        if (heldNow) {
            showDefaultAssistantDialog = false
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (isArabic) "تم تعيين Rabbit AI كمساعد افتراضي! اضغط مطولاً على الزر الجانبي للاستيقاظ."
                    else "Rabbit AI is now your Default Assistant! Long-press your side button anytime."
                )
            }
        }
    }

    val lifecycleOwner = context as? androidx.lifecycle.LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val heldNow = AssistantRoleHelper.isDefaultAssistantHeld(context)
                if (heldNow && !isDefaultAssistantHeld) {
                    showDefaultAssistantDialog = false
                }
                isDefaultAssistantHeld = heldNow
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
        }
    }

    LaunchedEffect(initialExternalQuery, initialRestoreSessionId) {
        if (!initialRestoreSessionId.isNullOrBlank()) {
            viewModel.restoreSessionById(initialRestoreSessionId)
        } else if (!initialExternalQuery.isNullOrBlank()) {
            viewModel.submitQueryDirectly(initialExternalQuery)
        }
    }

    LaunchedEffect(showVersion21Intro, showSplashScreen) {
        if (!showVersion21Intro && !showSplashScreen) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                val notifPrefs = context.getSharedPreferences("rabbit_assistant_prefs", Context.MODE_PRIVATE)
                if (!notifPrefs.getBoolean("post_notifications_prompted", false)) {
                    notifPrefs.edit().putBoolean("post_notifications_prompted", true).apply()
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            if (AssistantRoleHelper.shouldShowDownloadAssistantPrompt(context)) {
                kotlinx.coroutines.delay(450L)
                isDefaultAssistantHeld = AssistantRoleHelper.isDefaultAssistantHeld(context)
                showDefaultAssistantDialog = true
            }
        }
    }

    BackHandler(enabled = showVersion21Intro || showSplashScreen || showOwnerPinStudioModal || showUserStudioWindow || showOwnerStudioWindow || isOfflineServiceOpen || currentTab != RabbitNavTab.ADVISOR || drawerState.isOpen) {
        if (showVersion21Intro) {
            viewModel.dismissVersion21Intro()
        } else if (showSplashScreen) {
            viewModel.dismissSplashScreen()
        } else if (showOwnerPinStudioModal) {
            viewModel.closeOwnerPinStudioModal()
        } else if (isOfflineServiceOpen) {
            viewModel.closeOfflineService()
        } else if (showUserStudioWindow) {
            viewModel.closeUserStudioWindow()
        } else if (showOwnerStudioWindow) {
            viewModel.closeOwnerStudioWindow()
        } else if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.setTab(RabbitNavTab.ADVISOR)
        }
    }

    val isDrawerTargetOpen = drawerState.targetValue == DrawerValue.Open || drawerState.isOpen
    val isBackdropBlurred = isDrawerTargetOpen || showUserStudioWindow || showOwnerStudioWindow || showOwnerPinStudioModal
    val backdropBlurDp by animateDpAsState(
        targetValue = if (isBackdropBlurred) 18.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "MenuBackdropBlur"
    )
    val backdropScale by animateFloatAsState(
        targetValue = if (isBackdropBlurred) 0.965f else 1.0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "MenuBackdropScale"
    )
    val drawerMenuRotation by animateFloatAsState(
        targetValue = if (isDrawerTargetOpen) 90f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "DrawerMenuIconSpin"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Main Application Content (Mounted underneath for seamless unlock transitions)
        // Right-Side Navigation Drawer (Gemini style) using RTL LayoutDirection wrapper
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = if (isDarkTheme) Color(0xBC030712) else Color(0xCCF8FAFC),
                drawerContent = {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        RabbitGeminiDrawer(
                            viewModel = viewModel,
                            isDrawerOpen = isDrawerTargetOpen,
                            isDefaultAssistantHeld = isDefaultAssistantHeld,
                            onOpenAssistantSetup = {
                                scope.launch { drawerState.close() }
                                isDefaultAssistantHeld = AssistantRoleHelper.isDefaultAssistantHeld(context)
                                showDefaultAssistantDialog = true
                            },
                            onTestSideButtonWake = {
                                scope.launch { drawerState.close() }
                                val wakeIntent = Intent(context, AssistantWakeActivity::class.java).apply {
                                    putExtra(AssistantWakeActivity.EXTRA_FROM_SIDE_BUTTON, true)
                                }
                                context.startActivity(wakeIntent)
                            },
                            onCloseDrawer = { scope.launch { drawerState.close() } }
                        )
                    }
                },
                modifier = Modifier.testTag("gemini_modal_drawer")
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val blurCompatModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropBlurDp > 0.5.dp) {
                        Modifier.blur(backdropBlurDp)
                    } else {
                        Modifier
                    }
                    val legacyScrimAlpha by animateFloatAsState(
                        targetValue = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && isBackdropBlurred) 0.42f else 0f,
                        animationSpec = tween(durationMillis = 220),
                        label = "LegacyBackdropScrimAlpha"
                    )
                    Scaffold(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(blurCompatModifier)
                            .graphicsLayer {
                                scaleX = backdropScale
                                scaleY = backdropScale
                            },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        val animBgColor1 by animateColorAsState(
                            targetValue = if (isDarkTheme) Color(0xFF070B12) else LightBackground,
                            animationSpec = tween(durationMillis = 400),
                            label = "animBgColor1"
                        )
                        val animBgColor2 by animateColorAsState(
                            targetValue = if (isDarkTheme) RabbitObsidian else Color(0xFFF1F5F9),
                            animationSpec = tween(durationMillis = 400),
                            label = "animBgColor2"
                        )
                        val animBgColor3 by animateColorAsState(
                            targetValue = if (isDarkTheme) Color(0xFF090E1A) else Color(0xFFE2E8F0),
                            animationSpec = tween(durationMillis = 400),
                            label = "animBgColor3"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(animBgColor1, animBgColor2, animBgColor3)
                                    )
                                )
                                .padding(innerPadding)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                // If on secondary category screen, render solid opaque top bar with Back button
                                if (currentTab != RabbitNavTab.ADVISOR) {
                                    val secondaryTopBarBg = if (isDarkTheme) com.example.ui.theme.SolidTopBarDark else com.example.ui.theme.SolidTopBarLight
                                    val secondaryTopBarBorder = if (isDarkTheme) com.example.ui.theme.SolidTopBarBorderDark else com.example.ui.theme.SolidTopBarBorderLight
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(secondaryTopBarBg)
                                    ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(secondaryTopBarBg)
                                            .windowInsetsPadding(
                                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                                            )
                                            .animateContentSize(
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .background(Color.Transparent)
                                                .animateContentSize(
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .springTouchBounce()
                                                    .clip(CircleShape)
                                                    .clickable { viewModel.setTab(RabbitNavTab.ADVISOR) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = "Back",
                                                    tint = Color(0xFF38BDF8),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(4.dp))

                                            RabbitBrandLogo(size = 24.dp, framed = false, animateGlow = false)

                                            Spacer(modifier = Modifier.width(6.dp))

                                            val customFont = com.example.ui.theme.LocalCustomFontColor.current
                                            val textPrimaryColor = if (customFont != Color.Unspecified) customFont else (if (isDarkTheme) TextPrimary else LightTextPrimary)

                                            val mutedLabelColor = if (isDarkTheme) TextMuted else LightTextMuted
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "Rabbit AI",
                                                        color = textPrimaryColor,
                                                        fontFamily = com.example.ui.theme.OrbitronFontFamily,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Black,
                                                        maxLines = 1
                                                    )

                                                    Spacer(modifier = Modifier.width(6.dp))

                                                    val secondaryBadgeLabels = remember(googleAccount) {
                                                        com.example.ui.components.buildHeaderSignatureLabels(googleAccount)
                                                    }

                                                    com.example.ui.components.ByMahmoudCompactLiveBadge(
                                                        text = "| By Mahmoud",
                                                        cycleLabels = secondaryBadgeLabels,
                                                        cycleIntervalMs = 3200L,
                                                        isDark = isDarkTheme,
                                                        fontSize = 11.sp,
                                                        showSparkle = false,
                                                        onFiveTaps = { viewModel.openOwnerPinStudioModal() }
                                                    )
                                                }
                                                Text(
                                                    text = if (isArabic) "صُنع لـ Rabbit Mobility" else "Made for Rabbit Mobility",
                                                    color = mutedLabelColor,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1
                                                )
                                            }


                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = " | ",
                                                color = if (isDarkTheme) TextMuted.copy(alpha = 0.5f) else LightTextMuted.copy(alpha = 0.5f),
                                                fontSize = 11.sp
                                            )

                                            // Language with smooth flip & spring bounce
                                            Text(
                                                text = if (isArabic) "EN" else "عربي",
                                                color = if (isArabic) Color(0xFF38BDF8) else if (isDarkTheme) TextSecondary else LightTextSecondary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                modifier = Modifier
                                                    .springTouchBounce()
                                                    .clickable { viewModel.toggleLanguageMode() }
                                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                            )

                                            Text(
                                                text = " | ",
                                                color = if (isDarkTheme) TextMuted.copy(alpha = 0.5f) else LightTextMuted.copy(alpha = 0.5f),
                                                fontSize = 11.sp
                                            )

                                            // The three lines (transparent drawer menu with spin animation)
                                            IconButton(
                                                onClick = {
                                                    haptics.lightTick()
                                                    scope.launch { drawerState.open() }
                                                },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .springTouchBounce(pressedScale = 0.88f)
                                                    .clip(CircleShape)
                                                    .background(Color.Transparent)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Menu,
                                                    contentDescription = "The three lines menu",
                                                    tint = if (isDarkTheme) TextPrimary else LightTextPrimary,
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .graphicsLayer { rotationZ = drawerMenuRotation }
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = secondaryTopBarBorder, thickness = 1.dp)
                                    }
                                }

                                // Main Viewport with V3.0 Fluid Spring Tab Transitions & safeDrawing full-screen bounds
                                val tabInsetsModifier = if (currentTab == RabbitNavTab.ADVISOR) {
                                    Modifier.weight(1f).fillMaxWidth()
                                } else {
                                    Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .windowInsetsPadding(
                                            WindowInsets.safeDrawing.only(
                                                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                                            )
                                        )
                                }
                                Box(modifier = tabInsetsModifier) {
                                    AnimatedContent(
                                        targetState = currentTab,
                                        transitionSpec = {
                                            (fadeIn(animationSpec = tween(220)) +
                                                slideInHorizontally(
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    ),
                                                    initialOffsetX = { fullWidth ->
                                                        if (targetState == RabbitNavTab.ADVISOR) -fullWidth / 8 else fullWidth / 8
                                                    }
                                                )).togetherWith(
                                                fadeOut(animationSpec = tween(160)) +
                                                    slideOutHorizontally(
                                                        animationSpec = tween(180),
                                                        targetOffsetX = { fullWidth ->
                                                            if (targetState == RabbitNavTab.ADVISOR) fullWidth / 10 else -fullWidth / 10
                                                        }
                                                    )
                                            ).using(SizeTransform(clip = false))
                                        },
                                        label = "V30TabTransition"
                                    ) { tab ->
                                        when (tab) {
                                            RabbitNavTab.ADVISOR -> EnterpriseAdvisorScreen(
                                                viewModel = viewModel,
                                                snackbarHostState = snackbarHostState,
                                                onOpenRightDrawer = { scope.launch { drawerState.open() } },
                                                sharedVoiceRecognizer = voiceRecognizer,
                                                onAudioPermissionGranted = { hasAudioPermission = true }
                                            )
                                            RabbitNavTab.SUGGESTIONS -> SuggestionsScreen(viewModel = viewModel)
                                            RabbitNavTab.TELEMATICS -> TelematicsTerminalScreen(viewModel = viewModel)
                                            RabbitNavTab.ZONES -> CairoHubsScreen(viewModel = viewModel)
                                            RabbitNavTab.AUDIT -> EcoAuditScreen(viewModel = viewModel)
                                            RabbitNavTab.SUPPORT -> CustomerSupportScreen(
                                                viewModel = viewModel
                                            )
                                            RabbitNavTab.PRO_SUBSCRIPTION -> com.example.ui.screens.RabbitProSubscriptionScreen(
                                                viewModel = viewModel
                                            )
                                            RabbitNavTab.NEWS_CENTER -> com.example.ui.screens.ZynxNewsAndAdsCenterScreen(
                                                viewModel = viewModel
                                            )
                                            RabbitNavTab.ABOUT_APP -> com.example.ui.screens.AboutAppScreen(
                                                viewModel = viewModel
                                            )
                                            RabbitNavTab.OWNER_STUDIO -> OwnerStudioContent(
                                                viewModel = viewModel,
                                                onClose = { viewModel.setTab(RabbitNavTab.ADVISOR) }
                                            )
                                        }
                                    }
                                }
                            }

                            // Full-screen offline barrier & animated "| Offline Category" workspace
                            if (!isOnline || isOfflineServiceOpen) {
                                com.example.ui.components.OfflineBarrierAndCategoryHost(
                                    viewModel = viewModel,
                                    isArabic = isArabic,
                                    isOfflineServiceOpen = isOfflineServiceOpen,
                                    onOpenOfflineService = { viewModel.openOfflineService() },
                                    onCloseOfflineService = { viewModel.closeOfflineService() },
                                    onRetry = { viewModel.retryConnection() }
                                )
                            }

                            // Clean frosted scrim fallback on Android 8-11 (API 26-30) where RenderEffect blur is unavailable
                            if (legacyScrimAlpha > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            (if (isDarkTheme) Color(0xFF020617) else Color(0xFF0F172A))
                                                .copy(alpha = legacyScrimAlpha)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Living Ambient Aurora Screen Wash Overlay
        com.example.ui.components.EdgeLightingOverlay(viewModel = viewModel)

        // User Studio Customization Window (Spring Modal Entrance & Exit)
        AnimatedVisibility(
            visible = showUserStudioWindow,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
            ) + slideInVertically(initialOffsetY = { it / 12 }),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.95f)
        ) {
            com.example.ui.components.UserStudioWindow(
                viewModel = viewModel,
                onClose = { viewModel.closeUserStudioWindow() }
            )
        }

        // Owner Studio Window (Spring Modal Entrance & Exit)
        AnimatedVisibility(
            visible = showOwnerStudioWindow,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
            ) + slideInVertically(initialOffsetY = { it / 12 }),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.95f)
        ) {
            com.example.ui.components.OwnerStudioWindow(
                viewModel = viewModel,
                onClose = { viewModel.closeOwnerStudioWindow() }
            )
        }

        // PIN-Protected Owner Studio Modal (Opened via 5 taps on By Mahmoud, PIN: 2514)
        AnimatedVisibility(
            visible = showOwnerPinStudioModal,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
            ) + slideInVertically(initialOffsetY = { it / 12 }),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.95f)
        ) {
            com.example.ui.components.ZynxOwnerPinStudioModal(
                viewModel = viewModel,
                onClose = { viewModel.closeOwnerPinStudioModal() }
            )
        }

        // First-Time Intro (v3.0) & Replayable Splash Overlay
        if (showVersion21Intro) {
            com.example.ui.screens.Version21IntroScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                onFinish = {
                    viewModel.dismissVersion21Intro() // Dismisses v3.0 intro and launches the App opening animation!
                }
            )
        } else if (showSplashScreen) {
            // App Starting Animation (Animated Logo Line Drawing -> AI Stars -> Dynamic Welcome Typewriter -> Smooth Unlock)
            com.example.ui.screens.GalaxyAiSplashScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                onFinish = { viewModel.dismissSplashScreen() }
            )
        }

        if (showDefaultAssistantDialog && !showVersion21Intro && !showSplashScreen) {
            DefaultAssistantPromptDialog(
                isArabic = isArabic,
                sideButtonGuideText = AssistantRoleHelper.getSideButtonGuideText(isArabic),
                detectedSideButtonDeviceLabel = sideButtonPlacement.manufacturerLabel,
                isAlreadyDefaultAssistant = isDefaultAssistantHeld,
                onSetDefaultAssistant = {
                    AssistantRoleHelper.markAssistantPromptHandled(context)
                    AssistantRoleHelper.openDefaultAssistantSettingsPage(context = context)
                },
                onOpenSideButtonSettings = {
                    AssistantRoleHelper.markAssistantPromptHandled(context)
                    try {
                        context.startActivity(
                            AssistantRoleHelper.createManageDefaultAppsSettingsIntent(newTask = true)
                        )
                    } catch (_: Exception) {
                        AssistantRoleHelper.openDefaultAssistantSettingsPage(context)
                    }
                },
                onTestWakeup = {
                    AssistantRoleHelper.markAssistantPromptHandled(context)
                    showDefaultAssistantDialog = false
                    val wakeIntent = Intent(context, AssistantWakeActivity::class.java).apply {
                        putExtra(AssistantWakeActivity.EXTRA_FROM_SIDE_BUTTON, true)
                    }
                    context.startActivity(wakeIntent)
                },
                onDismiss = {
                    AssistantRoleHelper.markAssistantPromptHandled(context)
                    showDefaultAssistantDialog = false
                }
            )
        }
    }
}
