package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Wifi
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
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
    private val rabbitViewModel: RabbitViewModel by viewModels()
    private val deepLinkTabState = mutableStateOf<String?>(null)
    private val deepLinkQueryState = mutableStateOf<String?>(null)
    private val deepLinkSessionIdState = mutableStateOf<String?>(null)
    private val deepLinkOpenUpdatesNonce = mutableIntStateOf(0)
    private var wasStoppedToBackground: Boolean = false

    private fun hasDeepLinkExtras(targetIntent: Intent?): Boolean {
        if (targetIntent == null) return false
        return !targetIntent.getStringExtra("extra_open_tab").isNullOrBlank() ||
            !targetIntent.getStringExtra("extra_initial_query").isNullOrBlank() ||
            !targetIntent.getStringExtra("extra_restore_session_id").isNullOrBlank() ||
            targetIntent.getBooleanExtra(com.example.util.UpdateNotificationHelper.EXTRA_OPEN_UPDATES, false)
    }

    private fun extractIntentExtras(targetIntent: Intent?) {
        val tabExtra = targetIntent?.getStringExtra("extra_open_tab")
        val queryExtra = targetIntent?.getStringExtra("extra_initial_query")
        val sessionExtra = targetIntent?.getStringExtra("extra_restore_session_id")
        val openUpdatesExtra = targetIntent?.getBooleanExtra(
            com.example.util.UpdateNotificationHelper.EXTRA_OPEN_UPDATES,
            false
        ) == true
        if (!tabExtra.isNullOrBlank()) deepLinkTabState.value = tabExtra
        if (!queryExtra.isNullOrBlank()) deepLinkQueryState.value = queryExtra
        if (!sessionExtra.isNullOrBlank()) deepLinkSessionIdState.value = sessionExtra
        if (openUpdatesExtra) {
            deepLinkOpenUpdatesNonce.intValue = deepLinkOpenUpdatesNonce.intValue + 1
        }
        targetIntent?.removeExtra("extra_open_tab")
        targetIntent?.removeExtra("extra_initial_query")
        targetIntent?.removeExtra("extra_restore_session_id")
        targetIntent?.removeExtra(com.example.util.UpdateNotificationHelper.EXTRA_OPEN_UPDATES)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        extractIntentExtras(intent)
        setContent {
            val viewModel: RabbitViewModel = rabbitViewModel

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
                    initialExternalQuery = deepLinkQueryState.value,
                    initialRestoreSessionId = deepLinkSessionIdState.value,
                    initialOpenTab = deepLinkTabState.value,
                    openUpdatesNonce = deepLinkOpenUpdatesNonce.intValue
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !com.example.util.AppBackgroundResetGuard.consumeIfSuppressed()) {
            wasStoppedToBackground = true
        }
    }

    override fun onRestart() {
        super.onRestart()
        if (wasStoppedToBackground) {
            wasStoppedToBackground = false
            if (!hasDeepLinkExtras(intent)) {
                rabbitViewModel.resetToHomepageFromBackground()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.example.util.AppBackgroundResetGuard.clear()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")) {
            configureAppCheck(this, intent)
        }
        if (hasDeepLinkExtras(intent)) {
            wasStoppedToBackground = false
            extractIntentExtras(intent)
        } else if (wasStoppedToBackground) {
            wasStoppedToBackground = false
            rabbitViewModel.resetToHomepageFromBackground()
        }
    }
}

internal fun isSplitClusterLayoutSize(maxWidthDp: Float, maxHeightDp: Float): Boolean {
    return maxWidthDp >= 600f || (maxWidthDp > maxHeightDp && maxWidthDp >= 480f)
}

@Composable
fun RabbitAiApp(
    viewModel: RabbitViewModel = viewModel(),
    isDarkTheme: Boolean = true,
    initialExternalQuery: String? = null,
    initialRestoreSessionId: String? = null,
    initialOpenTab: String? = null,
    openUpdatesNonce: Int = 0
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val googleAccount by viewModel.googleAccount.collectAsState()
    val isArabic by viewModel.isArabic.collectAsState()
    val showVersion21Intro by viewModel.showVersion21Intro.collectAsState()
    val show2027Celebration by viewModel.show2027Celebration.collectAsState()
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
    val showConnectivityRestoredBanner by viewModel.showConnectivityRestoredBanner.collectAsState()
    val reopenHomeNonce by viewModel.reopenHomeNonce.collectAsState()
    val gitHubRelease by viewModel.gitHubRelease.collectAsState()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsState()
    val gitHubDownloadProgress by viewModel.gitHubDownloadProgress.collectAsState()
    val gitHubDownloadedMb by viewModel.gitHubDownloadedMb.collectAsState()
    val gitHubTotalMb by viewModel.gitHubTotalMb.collectAsState()
    val downloadedUpdateVersion by viewModel.downloadedUpdateVersion.collectAsState()
    val awaitingInstallPermission by viewModel.awaitingInstallPermission.collectAsState()
    val updateDialogError by viewModel.updateDialogError.collectAsState()
    val userBucket by viewModel.userBucket.collectAsState()
    val installStatus by viewModel.installStatus.collectAsState()
    val activeLocalAccount by viewModel.activeLocalAccount.collectAsState()
    val savedLocalLogins by viewModel.savedLocalLogins.collectAsState()
    val showLocalAuthSwitcher by viewModel.showLocalAuthSwitcher.collectAsState()
    val pendingSaveLoginAccount by viewModel.pendingSaveLoginAccount.collectAsState()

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
                hasNotificationPermission = com.example.util.UpdateNotificationHelper.canPostNotifications(context)
                viewModel.onResumeCheckPendingUpdateInstall(context)
                viewModel.maybeAutoCheckForUpdates(context, minIntervalMs = 2L * 60L * 1000L)
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
        }
    }

    // Non-blocking background startup check + periodic 15-min JobScheduler registration
    LaunchedEffect(Unit) {
        viewModel.runStartupUpdateCheck(context)
    }

    // Handle tapping an "Update Available" system notification -> open About App & update dialog
    LaunchedEffect(openUpdatesNonce) {
        if (openUpdatesNonce > 0) {
            if (drawerState.isOpen) drawerState.close()
            viewModel.handleOpenUpdatesFromNotification(context)
        }
    }

    LaunchedEffect(initialExternalQuery, initialRestoreSessionId, initialOpenTab) {
        if (!initialOpenTab.isNullOrBlank()) {
            val targetTab = runCatching { RabbitNavTab.valueOf(initialOpenTab) }.getOrNull()
            if (targetTab != null) {
                viewModel.setTab(targetTab)
                viewModel.closeOfflineService()
            }
        }
        if (!initialRestoreSessionId.isNullOrBlank()) {
            viewModel.restoreSessionById(initialRestoreSessionId)
            viewModel.closeOfflineService()
        } else if (!initialExternalQuery.isNullOrBlank()) {
            viewModel.submitQueryDirectly(initialExternalQuery)
        }
    }

    LaunchedEffect(reopenHomeNonce) {
        if (reopenHomeNonce > 0) {
            if (drawerState.isOpen) drawerState.close()
            showDefaultAssistantDialog = false
        }
    }

    LaunchedEffect(showVersion21Intro, showSplashScreen) {
        if (!showVersion21Intro && !showSplashScreen) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                val notifPrefs = context.getSharedPreferences("rabbit_assistant_prefs", Context.MODE_PRIVATE)
                if (!notifPrefs.getBoolean("post_notifications_prompted", false)) {
                    notifPrefs.edit().putBoolean("post_notifications_prompted", true).apply()
                    com.example.util.AppBackgroundResetGuard.suppressNextReset()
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

    var heroLogoCenterInRoot by remember { mutableStateOf<Offset?>(null) }
    var heroLogoSizePx by remember { mutableFloatStateOf(0f) }
    var splashHomeRevealProgress by remember {
        mutableFloatStateOf(if (showVersion21Intro || showSplashScreen) 0f else 1f)
    }

    val anyLaunchOverlayActive = show2027Celebration || showVersion21Intro || showSplashScreen

    LaunchedEffect(anyLaunchOverlayActive) {
        splashHomeRevealProgress = if (anyLaunchOverlayActive) 0.28f else 1f
    }

    val isDrawerTargetOpen = drawerState.targetValue == DrawerValue.Open || drawerState.isOpen
    val isBackdropBlurred = isDrawerTargetOpen ||
        showUserStudioWindow ||
        showOwnerStudioWindow ||
        showOwnerPinStudioModal ||
        showDefaultAssistantDialog ||
        showUpdateDialog

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isSplitClusterLayout = isSplitClusterLayoutSize(
            maxWidthDp = maxWidth.value,
            maxHeightDp = maxHeight.value
        )

        BackHandler(
            enabled = anyLaunchOverlayActive ||
                showOwnerPinStudioModal ||
                showUserStudioWindow ||
                showOwnerStudioWindow ||
                isOfflineServiceOpen ||
                currentTab != RabbitNavTab.ADVISOR ||
                (!isSplitClusterLayout && drawerState.isOpen)
        ) {
            if (show2027Celebration) {
                viewModel.dismiss2027Celebration()
            } else if (showVersion21Intro) {
                viewModel.dismissVersion21Intro(launchSplash = false)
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
            } else if (!isSplitClusterLayout && drawerState.isOpen) {
                scope.launch { drawerState.close() }
            } else {
                viewModel.setTab(RabbitNavTab.ADVISOR)
            }
        }

        val backdropScale by animateFloatAsState(
            targetValue = if (!isSplitClusterLayout && isBackdropBlurred) 0.93f else 1.0f,
            animationSpec = spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMediumLow),
            label = "MenuBackdropScale"
        )
        val backdropShiftPx by animateFloatAsState(
            targetValue = if (!isSplitClusterLayout && isDrawerTargetOpen) -32f else 0f,
            animationSpec = spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessMediumLow),
            label = "MenuBackdropShift"
        )
        val legacyScrimAlpha by animateFloatAsState(
            targetValue = if (!isSplitClusterLayout && isBackdropBlurred) 0.34f else 0f,
            animationSpec = tween(durationMillis = 190),
            label = "LegacyBackdropScrimAlpha"
        )
        val overlayBackdropBlurPx by animateFloatAsState(
            targetValue = if (isBackdropBlurred) 24f else 0f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            label = "OverlayBackdropBlurPx"
        )
        val splashBackdropBlurPx = if (splashHomeRevealProgress > 0.02f && splashHomeRevealProgress < 0.995f) {
            (1f - splashHomeRevealProgress) * 26f
        } else {
            0f
        }
        val effectiveBackdropBlurPx = maxOf(overlayBackdropBlurPx, splashBackdropBlurPx)
        val effectiveHomeAlpha = if (anyLaunchOverlayActive) {
            splashHomeRevealProgress.coerceIn(0.28f, 1f)
        } else {
            splashHomeRevealProgress.coerceIn(0f, 1f)
        }
        val heroLogoAlpha = if (anyLaunchOverlayActive && heroLogoCenterInRoot != null) 0f else 1f

        val animBgColor1 by animateColorAsState(
            targetValue = if (isDarkTheme) Color(0xFF000000) else LightBackground,
            animationSpec = tween(durationMillis = 360),
            label = "animBgColor1"
        )
        val animBgColor2 by animateColorAsState(
            targetValue = if (isDarkTheme) Color(0xFF000000) else Color(0xFFCBD0D8),
            animationSpec = tween(durationMillis = 360),
            label = "animBgColor2"
        )
        val animBgColor3 by animateColorAsState(
            targetValue = if (isDarkTheme) Color(0xFF000000) else LightSurfaceElevated,
            animationSpec = tween(durationMillis = 360),
            label = "animBgColor3"
        )

        val openAssistantSetupAction: () -> Unit = {
            if (!isSplitClusterLayout) {
                scope.launch { drawerState.close() }
            }
            isDefaultAssistantHeld = AssistantRoleHelper.isDefaultAssistantHeld(context)
            showDefaultAssistantDialog = true
        }
        val testSideWakeAction: () -> Unit = {
            if (!isSplitClusterLayout) {
                scope.launch { drawerState.close() }
            }
            val wakeIntent = Intent(context, AssistantWakeActivity::class.java).apply {
                putExtra(AssistantWakeActivity.EXTRA_FROM_SIDE_BUTTON, true)
            }
            context.startActivity(wakeIntent)
        }
        val openRouteEstimatorAction: () -> Unit = {
            if (!isSplitClusterLayout) {
                scope.launch { drawerState.close() }
            }
            viewModel.triggerOpenRouteEstimator()
        }

        if (isSplitClusterLayout) {
            // Responsive Landscape / Foldable / Tablet Two-Cluster Split Layout:
            // Left Cluster = Vertical Chat / Main Pane; Right Cluster = Persistent Menu Bar + Bottom Quick Controls
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(animBgColor1, animBgColor2, animBgColor3)
                        )
                    )
                    .testTag("split_cluster_container")
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.18f)
                        .fillMaxHeight()
                        .testTag("split_cluster_chat_pane")
                ) {
                    MainViewportScaffold(
                        viewModel = viewModel,
                        currentTab = currentTab,
                        isArabic = isArabic,
                        isDarkTheme = isDarkTheme,
                        isOnline = isOnline,
                        isOfflineServiceOpen = isOfflineServiceOpen,
                        showConnectivityRestoredBanner = showConnectivityRestoredBanner,
                        snackbarHostState = snackbarHostState,
                        voiceRecognizer = voiceRecognizer,
                        onOpenRightDrawer = { },
                        onAudioPermissionGranted = { hasAudioPermission = true },
                        backdropScale = 1f,
                        backdropShiftPx = 0f,
                        legacyScrimAlpha = 0f,
                        backdropBlurPx = effectiveBackdropBlurPx,
                        homeRevealAlpha = effectiveHomeAlpha,
                        heroLogoAlpha = heroLogoAlpha,
                        onHeroLogoPositioned = { center, sizePx ->
                            if (sizePx > 0f) {
                                heroLogoCenterInRoot = center
                                heroLogoSizePx = sizePx
                            } else {
                                heroLogoCenterInRoot = null
                                heroLogoSizePx = 0f
                            }
                        },
                        bgColor1 = animBgColor1,
                        bgColor2 = animBgColor2,
                        bgColor3 = animBgColor3,
                        haptics = haptics
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(0.82f)
                        .widthIn(min = 285.dp, max = 385.dp)
                        .fillMaxHeight()
                        .testTag("split_cluster_menu_pane")
                ) {
                    RabbitGeminiDrawer(
                        viewModel = viewModel,
                        isDrawerOpen = true,
                        isSplitClusterMode = true,
                        isDefaultAssistantHeld = isDefaultAssistantHeld,
                        onOpenAssistantSetup = openAssistantSetupAction,
                        onTestSideButtonWake = testSideWakeAction,
                        onOpenRouteEstimator = openRouteEstimatorAction,
                        onCloseDrawer = { }
                    )
                }
            }
        } else {
            // Portrait Handheld Mode: Right-Side Navigation Drawer (Gemini style)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    scrimColor = if (isDarkTheme) Color(0xA6000000) else Color(0x88ECEEF2),
                    drawerContent = {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            RabbitGeminiDrawer(
                                viewModel = viewModel,
                                isDrawerOpen = isDrawerTargetOpen,
                                isSplitClusterMode = false,
                                isDefaultAssistantHeld = isDefaultAssistantHeld,
                                onOpenAssistantSetup = openAssistantSetupAction,
                                onTestSideButtonWake = testSideWakeAction,
                                onOpenRouteEstimator = openRouteEstimatorAction,
                                onCloseDrawer = { scope.launch { drawerState.close() } }
                            )
                        }
                    },
                    modifier = Modifier.testTag("gemini_modal_drawer")
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        MainViewportScaffold(
                            viewModel = viewModel,
                            currentTab = currentTab,
                            isArabic = isArabic,
                            isDarkTheme = isDarkTheme,
                            isOnline = isOnline,
                            isOfflineServiceOpen = isOfflineServiceOpen,
                            showConnectivityRestoredBanner = showConnectivityRestoredBanner,
                            snackbarHostState = snackbarHostState,
                            voiceRecognizer = voiceRecognizer,
                            onOpenRightDrawer = { scope.launch { drawerState.open() } },
                            onAudioPermissionGranted = { hasAudioPermission = true },
                            backdropScale = backdropScale,
                            backdropShiftPx = backdropShiftPx,
                            legacyScrimAlpha = legacyScrimAlpha,
                            backdropBlurPx = effectiveBackdropBlurPx,
                            homeRevealAlpha = effectiveHomeAlpha,
                            heroLogoAlpha = heroLogoAlpha,
                            onHeroLogoPositioned = { center, sizePx ->
                                if (sizePx > 0f) {
                                    heroLogoCenterInRoot = center
                                    heroLogoSizePx = sizePx
                                } else {
                                    heroLogoCenterInRoot = null
                                    heroLogoSizePx = 0f
                                }
                            },
                            bgColor1 = animBgColor1,
                            bgColor2 = animBgColor2,
                            bgColor3 = animBgColor3,
                            haptics = haptics
                        )
                    }
                }
            }
        }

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

        // First-Time Intro, One-Time 2027 Celebration + 2026 Wrapped & Replayable Blurry Splash
        val showGestureTutorial by viewModel.showGestureTutorial.collectAsState()
        if (showGestureTutorial && !anyLaunchOverlayActive) {
            com.example.ui.components.GestureTutorialOverlay(
                isArabic = isArabic,
                isDark = isDarkTheme,
                onDismiss = { viewModel.dismissGestureTutorial() }
            )
        }

        if (show2027Celebration) {
            com.example.ui.screens.Celebration2027WrappedScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                onRevealProgressChange = { progress ->
                    splashHomeRevealProgress = progress
                },
                onFinish = {
                    splashHomeRevealProgress = 1f
                    viewModel.dismiss2027Celebration()
                }
            )
        } else if (showVersion21Intro) {
            com.example.ui.screens.Version21IntroScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                targetLogoCenterInRoot = heroLogoCenterInRoot,
                targetLogoSizePx = heroLogoSizePx,
                onRevealProgressChange = { progress ->
                    splashHomeRevealProgress = progress
                },
                onFinish = {
                    splashHomeRevealProgress = 1f
                    // Docks directly into the middle hero logo without a second splash screen
                    viewModel.dismissVersion21Intro(launchSplash = false)
                }
            )
        } else if (showSplashScreen) {
            // App Starting Animation: blurry frosted backdrop gliding into the middle hero logo
            com.example.ui.screens.GalaxyAiSplashScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                targetLogoCenterInRoot = heroLogoCenterInRoot,
                targetLogoSizePx = heroLogoSizePx,
                onRevealProgressChange = { progress ->
                    splashHomeRevealProgress = progress
                },
                onFinish = {
                    splashHomeRevealProgress = 1f
                    viewModel.dismissSplashScreen()
                }
            )
        }

        if (showDefaultAssistantDialog && !anyLaunchOverlayActive) {
            DefaultAssistantPromptDialog(
                isArabic = isArabic,
                sideButtonGuideText = AssistantRoleHelper.getSideButtonGuideText(isArabic),
                detectedSideButtonDeviceLabel = sideButtonPlacement.manufacturerLabel,
                isAlreadyDefaultAssistant = isDefaultAssistantHeld,
                onSetDefaultAssistant = {
                    AssistantRoleHelper.markAssistantPromptHandled(context)
                    com.example.util.AppBackgroundResetGuard.suppressNextReset()
                    AssistantRoleHelper.openDefaultAssistantSettingsPage(context = context)
                },
                onOpenSideButtonSettings = {
                    AssistantRoleHelper.markAssistantPromptHandled(context)
                    com.example.util.AppBackgroundResetGuard.suppressNextReset()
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

        val activeNewerRelease = gitHubRelease?.takeIf { it.isNewer }
        if (showUpdateDialog && activeNewerRelease != null && !anyLaunchOverlayActive) {
            val isAlreadyDownloaded = remember(activeNewerRelease.updateKey, downloadedUpdateVersion) {
                downloadedUpdateVersion == activeNewerRelease.updateKey ||
                    com.example.util.OneOsGitHubUpdater.getDownloadedApkForVersion(
                        context,
                        activeNewerRelease.updateKey
                    ) != null
            }
            com.example.ui.components.AppUpdateDialog(
                release = activeNewerRelease,
                isDark = isDarkTheme,
                isArabic = isArabic,
                downloadProgress = gitHubDownloadProgress,
                downloadedMb = gitHubDownloadedMb,
                totalMb = gitHubTotalMb,
                isAlreadyDownloaded = isAlreadyDownloaded,
                awaitingInstallPermission = awaitingInstallPermission,
                errorMessage = updateDialogError,
                onUpdateOrInstallClick = {
                    viewModel.downloadAndInstallGitHubApk(
                        context = context,
                        downloadUrl = activeNewerRelease.apkDownloadUrl
                    )
                },
                onDismiss = {
                    viewModel.dismissUpdateDialog()
                },
                userBucket = userBucket,
                isInstalling = installStatus is com.example.util.PackageInstallStatus.Installing
            )
        }

        // One-Time Install Auth & Switch Account Overlay (skips completely once logged in & persisted!)
        val showAuthGate = !anyLaunchOverlayActive &&
            (activeLocalAccount == null || showLocalAuthSwitcher)
        if (showAuthGate) {
            com.example.ui.components.RabbitLocalAuthOverlay(
                isDark = isDarkTheme,
                isArabic = isArabic,
                savedLogins = savedLocalLogins,
                showCloseButton = activeLocalAccount != null,
                onValidateNewAccount = { displayName, email, user, pass ->
                    viewModel.validateNewAccountDraft(displayName, email, user, pass)
                },
                onFindEmailForUsername = { user -> viewModel.findEmailForUsername(user) },
                onCompleteVerifiedFirebaseLogin = { email, preferredUser, displayName, pass ->
                    viewModel.completeVerifiedFirebaseLogin(email, preferredUser, displayName, pass)
                },
                onOwnerLogin = { pass, displayName -> viewModel.loginOwnerAccount(pass, displayName) },
                onLoginWithSaved = { user -> viewModel.loginWithSavedLocalAccount(user) },
                onRemoveSaved = { user -> viewModel.removeSavedLocalLogin(user) },
                onClose = { viewModel.closeSwitchAccountOverlay() }
            )
        }

        // Instagram-style "Save login info?" prompt right after login or create account
        val pendingSave = pendingSaveLoginAccount
        if (pendingSave != null && !showAuthGate && !showVersion21Intro && !showSplashScreen) {
            com.example.ui.components.SaveLoginPromptDialog(
                account = pendingSave,
                isDark = isDarkTheme,
                isArabic = isArabic,
                onSave = { viewModel.confirmSavePendingLogin() },
                onNotNow = { viewModel.dismissSavePendingLogin() }
            )
        }
    }
}

@Composable
private fun MainViewportScaffold(
    viewModel: RabbitViewModel,
    currentTab: RabbitNavTab,
    isArabic: Boolean,
    isDarkTheme: Boolean,
    isOnline: Boolean,
    isOfflineServiceOpen: Boolean,
    showConnectivityRestoredBanner: Boolean,
    snackbarHostState: SnackbarHostState,
    voiceRecognizer: VoiceRecognizerManager,
    onOpenRightDrawer: () -> Unit,
    onAudioPermissionGranted: () -> Unit,
    backdropScale: Float,
    backdropShiftPx: Float,
    legacyScrimAlpha: Float,
    backdropBlurPx: Float = 0f,
    homeRevealAlpha: Float = 1f,
    heroLogoAlpha: Float = 1f,
    onHeroLogoPositioned: (centerInRoot: Offset, sizePx: Float) -> Unit = { _, _ -> },
    bgColor1: Color,
    bgColor2: Color,
    bgColor3: Color,
    haptics: com.example.util.LiquidHaptics
) {
    val googleAccount by viewModel.googleAccount.collectAsState()
    val activeLocalAccount by viewModel.activeLocalAccount.collectAsState()

    val roundedBlurPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        homeRevealAlpha > 0.02f &&
        backdropBlurPx > 0.5f
    ) {
        backdropBlurPx.toInt().coerceAtLeast(1)
    } else {
        0
    }
    val cachedBlurEffect = remember(roundedBlurPx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && roundedBlurPx > 0) {
            AndroidRenderEffect.createBlurEffect(
                roundedBlurPx.toFloat(),
                roundedBlurPx.toFloat(),
                Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        } else {
            null
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                transformOrigin = TransformOrigin(1f, 0.5f)
                scaleX = backdropScale
                scaleY = backdropScale
                translationX = backdropShiftPx
                alpha = homeRevealAlpha
                renderEffect = cachedBlurEffect
            },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(bgColor1, bgColor2, bgColor3)
                    )
                )
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Secondary category top bar: smooth vertical feathered gradient blur fade with cutout clearance
                if (currentTab != RabbitNavTab.ADVISOR) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        com.example.ui.theme.SmoothTopHeaderScrim(
                            isDark = isDarkTheme,
                            modifier = Modifier.matchParentSize()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .displayCutoutPadding()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .background(Color.Transparent)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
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

                                        val secondaryBadgeLabels = remember(googleAccount, activeLocalAccount) {
                                            com.example.ui.components.buildHeaderSignatureLabels(googleAccount, activeLocalAccount)
                                        }

                                        com.example.ui.components.ByMahmoudCompactLiveBadge(
                                            text = "| By Mahmoud",
                                            cycleLabels = secondaryBadgeLabels,
                                            cycleIntervalMs = 2800L,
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
                                if (!isOnline) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0x28F59E0B))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                            .testTag("secondary_bar_offline_badge")
                                    ) {
                                        Text(
                                            text = if (isArabic) "بدون إنترنت" else "Offline",
                                            color = Color(0xFFFBBF24),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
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
                            }
                        }
                    }
                }

                // Main Viewport: Cards smoothly dock into and expand out of the Menu Bar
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
                            val enterAnim = fadeIn(animationSpec = tween(220)) +
                                scaleIn(
                                    initialScale = 0.86f,
                                    transformOrigin = TransformOrigin(1.0f, 0.5f),
                                    animationSpec = spring(
                                        dampingRatio = 0.84f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) +
                                slideInHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = 0.84f,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    initialOffsetX = { fullWidth -> fullWidth / 4 }
                                )
                            val exitAnim = fadeOut(animationSpec = tween(160)) +
                                scaleOut(
                                    targetScale = 0.78f,
                                    transformOrigin = TransformOrigin(1.0f, 0.5f),
                                    animationSpec = tween(180)
                                ) +
                                slideOutHorizontally(
                                    animationSpec = tween(180),
                                    targetOffsetX = { fullWidth -> fullWidth / 3 }
                                )
                            enterAnim.togetherWith(exitAnim).using(SizeTransform(clip = false))
                        },
                        label = "CardIntoMenuBarTransition"
                    ) { tab ->
                        when (tab) {
                            RabbitNavTab.ADVISOR -> EnterpriseAdvisorScreen(
                                viewModel = viewModel,
                                snackbarHostState = snackbarHostState,
                                onOpenRightDrawer = onOpenRightDrawer,
                                sharedVoiceRecognizer = voiceRecognizer,
                                onAudioPermissionGranted = onAudioPermissionGranted,
                                heroLogoAlpha = heroLogoAlpha,
                                onHeroLogoPositioned = onHeroLogoPositioned
                            )
                            RabbitNavTab.SUGGESTIONS -> SuggestionsScreen(viewModel = viewModel)
                            RabbitNavTab.TELEMATICS -> TelematicsTerminalScreen(viewModel = viewModel)
                            RabbitNavTab.ZONES -> CairoHubsScreen(viewModel = viewModel)
                            RabbitNavTab.AUDIT -> EcoAuditScreen(viewModel = viewModel)
                            RabbitNavTab.SUPPORT -> CustomerSupportScreen(viewModel = viewModel)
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

            // Non-intrusive floating Connectivity Restored banner when internet returns
            AnimatedVisibility(
                visible = showConnectivityRestoredBanner && isOnline,
                enter = fadeIn(tween(220)) + slideInVertically { -it },
                exit = fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                com.example.ui.theme.RealLiquidGlassSurface(
                    isDark = isDarkTheme,
                    shape = RoundedCornerShape(22.dp),
                    isHighlighted = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connectivity_restored_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = "Online",
                                tint = Color(0xFF10D876),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isArabic) "عاد الاتصال بالإنترنت" else "Connection restored",
                                color = if (isDarkTheme) TextPrimary else LightTextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF10D876))
                                    .clickable {
                                        haptics.successRipple()
                                        viewModel.returnToOnlineMode()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("return_to_online_mode_button")
                            ) {
                                Text(
                                    text = if (isArabic) "العودة للأونلاين" else "Return Online",
                                    color = Color(0xFF042F1A),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            IconButton(
                                onClick = { viewModel.dismissConnectivityRestoredBanner() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    tint = if (isDarkTheme) TextMuted else LightTextMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Clean neutral scrim overlay during portrait drawer/modal opening (zero per-frame blur lag)
            if (legacyScrimAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            (if (isDarkTheme) Color(0xFF000000) else Color(0xFF1F1F1F))
                                .copy(alpha = legacyScrimAlpha)
                        )
                )
            }
        }
    }
}
