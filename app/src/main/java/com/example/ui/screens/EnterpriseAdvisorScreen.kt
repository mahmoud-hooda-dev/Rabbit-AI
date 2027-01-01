package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.filled.QueryStats
import com.example.ui.components.EnterpriseAnalyticsDialog
import com.example.ui.components.LiveVoiceWaveformVisualizer
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.JetBrainsMonoFontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.ai.ExecutiveDiagnosticResult
import com.example.ui.AttachedImage
import com.example.ui.RabbitChatMessage
import com.example.ui.RabbitNavTab
import com.example.ui.RabbitViewModel
import com.example.util.ImageUtils
import com.example.util.VoiceRecognizerManager
import com.example.ui.components.FluidStaggeredEntrance
import com.example.ui.components.FullscreenImageLightboxDialog
import com.example.ui.components.HomepageAiStarsLogo
import com.example.ui.components.ImageCreatorGalleryCard
import com.example.ui.components.ImageStudioControlBar
import com.example.ui.components.ImageSynthesisLiveCard
import com.example.ui.components.RabbitBrandLogo
import com.example.ui.components.SmartRouteEstimatorDialog
import com.example.ui.components.WaterWaveSendAnimation
import com.example.ui.components.glassifiedReveal
import com.example.ui.components.pressScaleHaptic
import com.example.ui.components.rememberFluidShimmerBrush
import com.example.ui.components.rememberV30TypewriterText
import com.example.ui.components.springTouchBounce
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BorderHighlight
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EdgelessGradientFade
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightBubbleAi
import com.example.ui.theme.LightBubbleUser
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextMuted
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalCustomFontColor
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.RabbitCyan
import com.example.ui.theme.RabbitLime
import com.example.ui.theme.RabbitMint
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.rememberLiquidHaptics
import kotlinx.coroutines.launch

@Composable
fun EnterpriseAdvisorScreen(
    viewModel: RabbitViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenRightDrawer: () -> Unit,
    sharedVoiceRecognizer: VoiceRecognizerManager? = null,
    onAudioPermissionGranted: () -> Unit = {},
    heroLogoAlpha: Float = 1f,
    onHeroLogoPositioned: (centerInRoot: Offset, sizePx: Float) -> Unit = { _, _ -> }
) {
    val isLoading by viewModel.isLoading.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val currentQuery by viewModel.currentQuery.collectAsState()
    val attachedImages by viewModel.attachedImages.collectAsState()
    val googleAccount by viewModel.googleAccount.collectAsState()
    val activeLocalAccount by viewModel.activeLocalAccount.collectAsState()
    val isSpeaking by viewModel.ttsManager.isSpeakingState.collectAsState()
    val isArabic by viewModel.isArabic.collectAsState()
    val autoVoice by viewModel.autoVoiceBriefing.collectAsState()
    val showAnalyticsDashboard by viewModel.showAnalyticsDashboard.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val isImageGenMode by viewModel.isImageGenMode.collectAsState()
    val isGeneratingImage by viewModel.isGeneratingImage.collectAsState()
    val imageArtStyle by viewModel.imageArtStyle.collectAsState()
    val imageAspectRatio by viewModel.imageAspectRatio.collectAsState()
    val imageQualityTier by viewModel.imageQualityTier.collectAsState()
    val isEnhancingPrompt by viewModel.isEnhancingPrompt.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val reopenHomeNonce by viewModel.reopenHomeNonce.collectAsState()
    val openRouteEstimatorNonce by viewModel.openRouteEstimatorNonce.collectAsState()
    val mapAssistantCommand by viewModel.mapAssistantCommand.collectAsState()
    val isDark = LocalIsDarkTheme.current
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val haptics = rememberLiquidHaptics()

    var isAskBarExpanded by remember { mutableStateOf(false) }
    var collapseAskBarNonce by remember { mutableIntStateOf(0) }
    var showRouteEstimator by remember { mutableStateOf(false) }
    var fullscreenBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sendWaveNonce by remember { mutableIntStateOf(0) }
    var speakingMessageId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isSpeaking) {
        if (!isSpeaking) {
            speakingMessageId = null
        }
    }

    LaunchedEffect(openRouteEstimatorNonce) {
        if (openRouteEstimatorNonce > 0) {
            showRouteEstimator = true
        }
    }

    LaunchedEffect(mapAssistantCommand?.nonce) {
        if (mapAssistantCommand != null) {
            showRouteEstimator = true
        }
    }

    LaunchedEffect(reopenHomeNonce) {
        if (reopenHomeNonce > 0) {
            showRouteEstimator = false
            isAskBarExpanded = false
            fullscreenBitmap = null
        }
    }
    val initialMessageIds = remember { chatMessages.map { it.id }.toSet() }
    val streamedMessageIds = remember { androidx.compose.runtime.mutableStateListOf<String>() }

    val saveBitmapToGallery: (Bitmap) -> Unit = { bmp ->
        haptics.successRipple()
        viewModel.saveGeneratedImageToGallery(bmp) { _, message ->
            scope.launch {
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val shareBitmap: (Bitmap) -> Unit = { bmp ->
        haptics.click()
        scope.launch {
            val uri = ImageUtils.getShareableImageUri(context, bmp)
            if (uri != null) {
                try {
                    com.example.util.AppBackgroundResetGuard.suppressNextReset()
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(
                            shareIntent,
                            if (isArabic) "مشاركة الصورة" else "Share AI Image"
                        )
                    )
                } catch (_: Exception) {
                    snackbarHostState.showSnackbar(
                        if (isArabic) "تعذر فتح قائمة المشاركة" else "Unable to open share sheet"
                    )
                }
            } else {
                snackbarHostState.showSnackbar(
                    if (isArabic) "تعذر تجهيز الصورة للمشاركة" else "Unable to prepare image for sharing"
                )
            }
        }
    }

    // --- LIVE VOICE SPEECH RECOGNIZER (shared with Hands-Free Wake when provided) ---
    val ownVoiceRecognizer = remember(context, sharedVoiceRecognizer) {
        if (sharedVoiceRecognizer == null) VoiceRecognizerManager(context) else null
    }
    val voiceRecognizer = sharedVoiceRecognizer ?: ownVoiceRecognizer!!
    val isVoiceRecording by voiceRecognizer.isListening.collectAsState()
    val isSingleShotRecording = isVoiceRecording
    val voicePartialText by voiceRecognizer.partialText.collectAsState()
    val voiceRmsLevel by voiceRecognizer.rmsLevel.collectAsState()
    val voiceError by voiceRecognizer.errorMessage.collectAsState()

    LaunchedEffect(isSingleShotRecording) {
        viewModel.setVoiceScanning(isSingleShotRecording)
    }

    DisposableEffect(ownVoiceRecognizer) {
        onDispose { ownVoiceRecognizer?.destroy() }
    }

    LaunchedEffect(voiceError) {
        val err = voiceError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            voiceRecognizer.clearError()
        }
    }

    val systemSpeechFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotBlank()) {
                val combined = if (currentQuery.isBlank()) spoken else "${currentQuery.trim()} $spoken"
                viewModel.updateQuery(combined)
                isAskBarExpanded = true
            }
        }
    }

    val startVoiceCapture: () -> Unit = {
        if (isSingleShotRecording) {
            voiceRecognizer.stopListening()
        } else {
            voiceRecognizer.startListening(
                isArabic = isArabic,
                onFinalResult = { spoken ->
                    val combined = if (currentQuery.isBlank()) spoken else "${currentQuery.trim()} $spoken"
                    viewModel.updateQuery(combined)
                    isAskBarExpanded = true
                },
                onSystemFallbackRequired = { fallbackIntent ->
                    try {
                        com.example.util.AppBackgroundResetGuard.suppressNextReset()
                        systemSpeechFallbackLauncher.launch(fallbackIntent)
                    } catch (_: Exception) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (isArabic) "خدمة التعرف الصوتي غير متوفرة على هذا الجهاز"
                                else "Speech recognition service is unavailable on this device."
                            )
                        }
                    }
                }
            )
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onAudioPermissionGranted()
            startVoiceCapture()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (isArabic) "يرجى منح صلاحية الميكروفون للتسجيل الصوتي"
                    else "Microphone permission is required for voice input."
                )
            }
        }
    }

    val onVoiceMicClick: () -> Unit = {
        haptics.click()
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasAudio) {
            startVoiceCapture()
        } else {
            com.example.util.AppBackgroundResetGuard.suppressNextReset()
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // --- ZERO-PERMISSION ANDROID PHOTO PICKER ---
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri -> viewModel.attachImageFromUri(uri) }
            isAskBarExpanded = true
        }
    }

    val onPickGalleryClick: () -> Unit = {
        haptics.click()
        com.example.util.AppBackgroundResetGuard.suppressNextReset()
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // --- CAMERA PHOTO CAPTURE ---
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.attachImageFromUri(uri)
            isAskBarExpanded = true
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = ImageUtils.createCameraImageUri(context)
            pendingCameraUri = uri
            com.example.util.AppBackgroundResetGuard.suppressNextReset()
            cameraLauncher.launch(uri)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (isArabic) "يرجى منح صلاحية الكاميرا لالتقاط صورة"
                    else "Camera permission is required to capture a photo."
                )
            }
        }
    }

    val onTakeCameraClick: () -> Unit = {
        haptics.click()
        val hasCamera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCamera) {
            val uri = ImageUtils.createCameraImageUri(context)
            pendingCameraUri = uri
            com.example.util.AppBackgroundResetGuard.suppressNextReset()
            cameraLauncher.launch(uri)
        } else {
            com.example.util.AppBackgroundResetGuard.suppressNextReset()
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Smooth auto-scroll when new message arrives
    LaunchedEffect(chatMessages.size, isLoading) {
        if (chatMessages.isNotEmpty() || isLoading) {
            val targetIndex = if (isLoading) chatMessages.size else (chatMessages.size - 1).coerceAtLeast(0)
            listState.animateScrollToItem(targetIndex)
            val lastMsg = chatMessages.lastOrNull()
            if (lastMsg != null && !lastMsg.isUser) {
                haptics.messageDelivered()
            }
        }
    }

    val screenBg by animateColorAsState(
        targetValue = if (isDark) SurfaceDark else LightBackground,
        animationSpec = tween(durationMillis = 350),
        label = "animScreenBg"
    )
    val cardBg by animateColorAsState(
        targetValue = if (isDark) SurfaceElevated else LightSurface,
        animationSpec = tween(durationMillis = 350),
        label = "animCardBg"
    )
    val customFont = LocalCustomFontColor.current
    val targetTextColor = if (customFont != Color.Unspecified) customFont else (if (isDark) TextPrimary else LightTextPrimary)
    val textPrimaryColor by animateColorAsState(
        targetValue = targetTextColor,
        animationSpec = tween(durationMillis = 350),
        label = "animTextPrimary"
    )
    val textSecondaryColor by animateColorAsState(
        targetValue = if (customFont != Color.Unspecified) customFont.copy(alpha = 0.78f) else (if (isDark) TextSecondary else LightTextSecondary),
        animationSpec = tween(durationMillis = 350),
        label = "animTextSecondary"
    )
    val textMutedColor by animateColorAsState(
        targetValue = if (customFont != Color.Unspecified) customFont.copy(alpha = 0.55f) else (if (isDark) TextMuted else LightTextMuted),
        animationSpec = tween(durationMillis = 350),
        label = "animTextMuted"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isDark) BorderSubtle else LightBorder,
        animationSpec = tween(durationMillis = 350),
        label = "animBorderColor"
    )



    CompositionLocalProvider(LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBg)
        ) {
            // Continuous ambient frosted-glass organic corner & edge waves in the chat background
            // (gently undulate while idle; smoothly accelerate & glow brighter while AI thinks/streams)
            com.example.ui.components.CornerStreamingWavesOverlay(
                isActive = isLoading || chatMessages.any { it.isStreaming },
                isDark = isDark,
                modifier = Modifier.fillMaxSize()
            )

            // --- FULL-BLEED CONTINUOUS SCROLLING VIEWPORT (scrolls seamlessly behind frosted top & bottom bars) ---
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            collapseAskBarNonce++
                        }
                    },
                contentAlignment = Alignment.TopCenter
            ) {
            if (chatMessages.isEmpty()) {
                // MINIMALIST LUXURY V3.0 AI HOMESCREEN WITH LIQUID GLASS PILLS
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(top = 64.dp, bottom = 92.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // 1. Hero Homepage Rabbit AI Brand Logo (exact existing vector asset)
                        RabbitBrandLogo(
                            size = 92.dp,
                            framed = false,
                            animateGlow = false,
                            modifier = Modifier.testTag("home_hero_rabbit_logo")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // 2. Neural Turbo Status Pill (Real Clear Liquid Glass)
                        FluidStaggeredEntrance(delayMillis = 45) {
                            val billingState by viewModel.billingState.collectAsState()
                            RealLiquidGlassSurface(
                                isDark = isDark,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .clickable {
                                        haptics.click()
                                        viewModel.setTab(com.example.ui.RabbitNavTab.PRO_SUBSCRIPTION)
                                    }
                                    .testTag("home_v30_status_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (billingState.isProEffective) Color(0xFFFBBF24) else Color(0xFF10D876))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (billingState.isProEffective) {
                                                if (isArabic) "Rabbit AI • Pro مُفعل" else "Rabbit AI • AI Pro Active"
                                            } else {
                                                if (isArabic) "Rabbit AI • Neural Turbo" else "Rabbit AI • Neural Turbo"
                                            },
                                            color = if (isDark) Color(0xFFF1F3F4) else Color(0xFF0D9458),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.2.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 3. Personalized Greeting
                            FluidStaggeredEntrance(delayMillis = 80) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    val userGreeting = if (googleAccount.isSignedIn && googleAccount.displayName.isNotBlank() && !googleAccount.displayName.equals("Guest", ignoreCase = true)) {
                                        if (isArabic) "أهلاً بك، ${googleAccount.displayName.trim()} 👋" else "Welcome, ${googleAccount.displayName.trim()}"
                                    } else {
                                        if (isArabic) "أهلاً بيك في Rabbit AI" else "Welcome to Rabbit AI"
                                    }

                                    Text(
                                        text = userGreeting,
                                        color = textPrimaryColor,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(5.dp))

                                    Text(
                                        text = if (isArabic)
                                            "اسأل أي شيء، أضف صورة، أو احسب المسار والبطارية عبر مصر"
                                        else
                                            "Ask anything, attach a photo, create AI art, or explore smart scooter routes",
                                        color = textSecondaryColor,
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 16.5.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 4. Smart Route & Battery Estimator Real Liquid Glass Action Pill
                            FluidStaggeredEntrance(delayMillis = 120) {
                                RealLiquidGlassSurface(
                                    isDark = isDark,
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .springTouchBounce()
                                        .clickable {
                                            haptics.click()
                                            viewModel.triggerScanRippleWave()
                                            showRouteEstimator = true
                                        }
                                        .testTag("open_route_estimator_button")
                                ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Route,
                                        contentDescription = "Smart Route & Battery Estimator",
                                        tint = RabbitMint,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "حاسبة المسار والبطارية" else "Smart Route & Battery Estimator",
                                            color = textPrimaryColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "(Beta)",
                                            color = RabbitCyan,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                }
                            }
                        }
                    }
                } else {
                    // CONTINUOUS EDGE-TO-EDGE FULL-BLEED SCROLLABLE CHAT (scrolls to true top & bottom screen edges underneath floating chrome)
                    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(
                            top = statusTop + 62.dp,
                            bottom = maxOf(navBottom, imeBottom) + 84.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(chatMessages, key = { it.id }) { message ->
                            val isThisMessageSpeaking = isSpeaking && speakingMessageId == message.id
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassifiedReveal(
                                        revealKey = message.id,
                                        initialBlurPx = 8f,
                                        durationMillis = 320
                                    )
                            ) {
                                AnimatedVisibility(
                                    visible = true,
                                    enter = fadeIn(animationSpec = tween(260)) + slideInVertically(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        initialOffsetY = { 28 }
                                    )
                                ) {
                                if (message.isUser) {
                                    // User Bubble: Compact Smooth Capsule with Optional Attached Photos
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = if (isArabic) 0.dp else 40.dp, end = if (isArabic) 40.dp else 0.dp),
                                        horizontalAlignment = if (isArabic) Alignment.Start else Alignment.End
                                    ) {
                                        if (message.attachedBitmaps.isNotEmpty()) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .horizontalScroll(rememberScrollState())
                                                    .padding(bottom = 6.dp)
                                            ) {
                                                message.attachedBitmaps.forEach { bmp ->
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = "Attached photo",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(80.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                    )
                                                }
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(
                                                    RoundedCornerShape(
                                                        topStart = 18.dp,
                                                        topEnd = 18.dp,
                                                        bottomStart = if (isArabic) 5.dp else 18.dp,
                                                        bottomEnd = if (isArabic) 18.dp else 5.dp
                                                    )
                                                )
                                                .background(if (isDark) Color(0xFF1E1F20) else LightBubbleUser)
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                .testTag("chat_user_message")
                                        ) {
                                            Text(
                                                text = message.text,
                                                color = textPrimaryColor,
                                                fontSize = 13.5.sp,
                                                lineHeight = 19.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                } else if (message.isStreaming) {
                                    LaunchedEffect(message.id) {
                                        if (message.id !in streamedMessageIds) {
                                            streamedMessageIds.add(message.id)
                                        }
                                    }
                                    val (streamedVisible, _) = rememberV30TypewriterText(
                                        fullText = message.text,
                                        animateOnMount = false,
                                        isStreaming = true
                                    )
                                    val streamFadeAlpha by animateFloatAsState(
                                        targetValue = if (streamedVisible.isNotEmpty()) 1f else 0.35f,
                                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                        label = "StreamingFadeAlpha"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.Transparent)
                                            .graphicsLayer { alpha = streamFadeAlpha }
                                            .padding(horizontal = 4.dp, vertical = 3.dp)
                                            .testTag("streaming_ai_message")
                                    ) {
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                RabbitBrandLogo(size = 17.dp, framed = false, animateGlow = true)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Rabbit AI",
                                                    color = textPrimaryColor,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (isArabic) "• بث مباشر" else "• Live stream",
                                                    color = Color(0xFF8AB4F8),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(5.dp))
                                            val streamLines = remember(streamedVisible) {
                                                streamedVisible.split("\n")
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                streamLines.forEachIndexed { lineIdx, lineText ->
                                                    val annotatedLine = remember(lineText, isDark) {
                                                        buildAiHighlightedAnnotatedText(lineText, isDark)
                                                    }
                                                    Text(
                                                        text = annotatedLine,
                                                        color = textPrimaryColor,
                                                        fontSize = 13.5.sp,
                                                        lineHeight = 20.sp,
                                                        modifier = Modifier.glassifiedReveal(
                                                            revealKey = "${message.id}_line_$lineIdx",
                                                            initialBlurPx = 8f,
                                                            durationMillis = 320
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // AI Response Card
                                    val diag = message.diagnosticResult
                                    if (diag != null) {
                                        val msgBitmaps = diag.generatedImages.ifEmpty { message.generatedBitmaps }
                                        val shouldTypewrite = message.id !in initialMessageIds && message.id !in streamedMessageIds
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            CleanGeminiMessageCard(
                                                result = diag,
                                                generatedBitmaps = msgBitmaps,
                                                isArabic = isArabic,
                                                isDark = isDark,
                                                isSpeaking = isThisMessageSpeaking,
                                                animateTypewriter = shouldTypewrite,
                                                onSpeak = {
                                                    speakingMessageId = message.id
                                                    viewModel.speakDiagnostic(diag)
                                                },
                                                onStopSpeak = {
                                                    speakingMessageId = null
                                                    viewModel.stopSpeaking()
                                                },
                                                onSaveImage = saveBitmapToGallery,
                                                onShareImage = shareBitmap,
                                                onPreviewImage = { fullscreenBitmap = it },
                                                onRemixImage = { bmp ->
                                                    viewModel.attachBitmapForRemix(bmp)
                                                    isAskBarExpanded = true
                                                },
                                                onRegenerateImage = {
                                                    viewModel.regenerateImageFromPrompt(diag.query)
                                                },
                                                onSaveReport = {
                                                    viewModel.saveReportToAuditLog()
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            if (isArabic) "تم حفظ التقرير في سجل الأمان بنجاح" else "Report saved to Audit Log"
                                                        )
                                                    }
                                                },
                                                onCopy = {
                                                    clipboardManager.setText(AnnotatedString(diag.fullMarkdownResponse.ifBlank { diag.executiveSummary }))
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            if (isArabic) "تم نسخ إجابة رابيت AI" else "Copied to clipboard"
                                                        )
                                                    }
                                                },
                                                onCodeCopied = {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            if (isArabic) "تم نسخ الكود" else "Code block copied"
                                                        )
                                                    }
                                                }
                                            )
                                            val followUps = remember(diag.fullMarkdownResponse, diag.executiveSummary, isArabic) {
                                                buildContextualFollowUpChips(
                                                    messageText = diag.fullMarkdownResponse.ifBlank { diag.executiveSummary },
                                                    isArabic = isArabic
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            ContextualFollowUpChipsRow(
                                                chips = followUps,
                                                isDark = isDark,
                                                onChipClick = { chip ->
                                                    haptics.lightTick()
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                    if (chip.contains("battery", ignoreCase = true) || chip.contains("البطارية")) {
                                                        showRouteEstimator = true
                                                    } else {
                                                        viewModel.submitQueryDirectly(chip)
                                                    }
                                                }
                                            )
                                        }
                                    } else {
                                        // Plain conversational message
                                        val (typedPlain, _) = rememberV30TypewriterText(
                                            fullText = message.text,
                                            animateOnMount = message.id !in initialMessageIds && message.id !in streamedMessageIds,
                                            isStreaming = false
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color.Transparent)
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    RabbitBrandLogo(size = 18.dp, framed = true)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Rabbit AI",
                                                        color = textPrimaryColor,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(6.dp))

                                                RichAiMarkdownContent(
                                                    rawText = typedPlain,
                                                    isDark = isDark,
                                                    primaryTextColor = textPrimaryColor,
                                                    onCodeCopied = {
                                                        scope.launch {
                                                            snackbarHostState.showSnackbar(
                                                                if (isArabic) "تم نسخ الكود" else "Code block copied"
                                                            )
                                                        }
                                                    }
                                                )

                                                if (message.generatedBitmaps.isNotEmpty()) {
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    ImageCreatorGalleryCard(
                                                        bitmaps = message.generatedBitmaps,
                                                        promptQuery = message.text,
                                                        modelUsed = "",
                                                        styleLabel = "",
                                                        aspectRatioLabel = "",
                                                        enhancedPromptUsed = "",
                                                        latencyMs = 0L,
                                                        isArabic = isArabic,
                                                        isDark = isDark,
                                                        onPreview = { fullscreenBitmap = it },
                                                        onSave = saveBitmapToGallery,
                                                        onShare = shareBitmap,
                                                        onRemix = { bmp ->
                                                            viewModel.attachBitmapForRemix(bmp)
                                                            isAskBarExpanded = true
                                                        },
                                                        onRegenerate = {
                                                            viewModel.regenerateImageFromPrompt(message.text)
                                                        }
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(6.dp))

                                                ReplyActionBar(
                                                    isArabic = isArabic,
                                                    isDark = isDark,
                                                    isSpeaking = isThisMessageSpeaking,
                                                    showSave = false,
                                                    onCopy = {
                                                        clipboardManager.setText(AnnotatedString(message.text))
                                                        scope.launch {
                                                            snackbarHostState.showSnackbar(
                                                                if (isArabic) "تم نسخ النص" else "Copied to clipboard"
                                                            )
                                                        }
                                                    },
                                                    onSpeakToggle = {
                                                        if (isThisMessageSpeaking) {
                                                            speakingMessageId = null
                                                            viewModel.stopSpeaking()
                                                        } else {
                                                            speakingMessageId = message.id
                                                            viewModel.speakText(message.text)
                                                        }
                                                    }
                                                )

                                                val plainFollowUps = remember(message.text, isArabic) {
                                                    buildContextualFollowUpChips(message.text, isArabic)
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                ContextualFollowUpChipsRow(
                                                    chips = plainFollowUps,
                                                    isDark = isDark,
                                                    onChipClick = { chip ->
                                                        haptics.lightTick()
                                                        keyboardController?.hide()
                                                        focusManager.clearFocus()
                                                        if (chip.contains("battery", ignoreCase = true) || chip.contains("البطارية")) {
                                                            showRouteEstimator = true
                                                        } else {
                                                            viewModel.submitQueryDirectly(chip)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // --- GEMINI-STYLE THINKING / GATHERING INFO / IMAGE GENERATION ANIMATION ---
                    if (isLoading) {
                        val hasStreamingStarted = chatMessages.lastOrNull()?.isStreaming == true
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                contentAlignment = if (isArabic) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                if (isGeneratingImage) {
                                    ImageSynthesisLiveCard(
                                        style = imageArtStyle,
                                        aspectRatio = imageAspectRatio,
                                        quality = imageQualityTier,
                                        isArabic = isArabic,
                                        isDark = isDark
                                    )
                                } else {
                                    GeminiThinkingStatusRow(
                                        isArabic = isArabic,
                                        isDark = isDark,
                                        hasStreamingStarted = hasStreamingStarted
                                    )
                                }
                            }
                        }
                    }
                }
            }
            } // end MAIN VIEWPORT Box

            // --- 100% TRANSPARENT FLOATING TOP HEADER (No backdrop box or gradient fade; messages scroll edge-to-edge underneath) ---
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color.Transparent)
            ) {
                Column(modifier = Modifier.fillMaxWidth().background(Color.Transparent)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .widthIn(max = 680.dp)
                            .align(Alignment.CenterHorizontally)
                            .animateContentSize(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left: Rabbit AI | By Mahmoud (all animated perspectives intact)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .background(Color.Transparent)
                                .animateContentSize()
                        ) {
                            DisposableEffect(Unit) {
                                onDispose {
                                    onHeroLogoPositioned(Offset.Zero, 0f)
                                }
                            }
                            RabbitBrandLogo(
                                size = 24.dp,
                                framed = false,
                                animateGlow = false,
                                modifier = Modifier
                                    .graphicsLayer { alpha = heroLogoAlpha }
                                    .onGloballyPositioned { coords ->
                                        val pos = coords.positionInRoot()
                                        val w = coords.size.width.toFloat()
                                        val h = coords.size.height.toFloat()
                                        if (w > 0f && h > 0f) {
                                            onHeroLogoPositioned(
                                                Offset(pos.x + w / 2f, pos.y + h / 2f),
                                                minOf(w, h)
                                            )
                                        }
                                    }
                                    .testTag("header_rabbit_logo")
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Rabbit AI",
                                        color = textPrimaryColor,
                                        fontFamily = com.example.ui.theme.OrbitronFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.4.sp,
                                        maxLines = 1
                                    )

                                    Spacer(modifier = Modifier.width(6.dp))

                                    val topBadgeLabels = remember(googleAccount, activeLocalAccount) {
                                        com.example.ui.components.buildHeaderSignatureLabels(googleAccount, activeLocalAccount)
                                    }

                                    com.example.ui.components.ByMahmoudCompactLiveBadge(
                                        text = "| By Mahmoud",
                                        cycleLabels = topBadgeLabels,
                                        cycleIntervalMs = 2800L,
                                        isDark = isDark,
                                        fontSize = 11.sp,
                                        showSparkle = false,
                                        useTestTag = true,
                                        onFiveTaps = { viewModel.openOwnerPinStudioModal() }
                                    )
                                }
                                Text(
                                    text = if (isArabic) "صُنع لـ Rabbit Mobility" else "Made for Rabbit Mobility",
                                    color = textSecondaryColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }

                        // Right: Offline badge | Route Estimator | Stats | Language | Drawer Menu
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Color.Transparent)
                                .animateContentSize()
                        ) {
                            if (!isOnline) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x28F59E0B))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                        .testTag("top_bar_offline_badge")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WifiOff,
                                        contentDescription = "Offline",
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isArabic) "أوفلاين" else "Offline",
                                        color = Color(0xFFFBBF24),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    haptics.lightTick()
                                    showRouteEstimator = true
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .springTouchBounce(pressedScale = 0.85f)
                                    .background(Color.Transparent)
                                    .testTag("top_bar_route_estimator_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Route,
                                    contentDescription = "Route & Battery Estimator",
                                    tint = Color(0xFF10D876),
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Text(
                                text = " | ",
                                color = textMutedColor.copy(alpha = 0.5f),
                                fontSize = 11.sp
                            )

                            IconButton(
                                onClick = {
                                    haptics.lightTick()
                                    viewModel.toggleAnalyticsDashboard()
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .springTouchBounce(pressedScale = 0.85f)
                                    .background(Color.Transparent)
                                    .testTag("top_bar_analytics_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QueryStats,
                                    contentDescription = "Analytics Dashboard",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Text(
                                text = " | ",
                                color = textMutedColor.copy(alpha = 0.5f),
                                fontSize = 11.sp
                            )

                            AnimatedContent(
                                targetState = isArabic,
                                transitionSpec = {
                                    (fadeIn(tween(180)) + slideInVertically { -it / 2 })
                                        .togetherWith(fadeOut(tween(140)) + slideOutVertically { it / 2 })
                                },
                                label = "LanguageFlip"
                            ) { arabicActive ->
                                Text(
                                    text = if (arabicActive) "EN" else "عربي",
                                    color = if (arabicActive) Color(0xFF38BDF8) else textSecondaryColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .springTouchBounce()
                                        .clickable {
                                            haptics.lightTick()
                                            viewModel.toggleLanguageMode()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("language_toggle_button")
                                )
                            }


                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // --- ZERO-SURROUNDINGS FLOATING BOTTOM ASK PILL (100% transparent container; zero solid bar or gradient fade) ---
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Transparent)
            ) {
                Column(modifier = Modifier.fillMaxWidth().background(Color.Transparent)) {
                    // --- LIVE VOICE WAVEFORM VISUALIZER ON MICROPHONE RECORDING ---
                    LiveVoiceWaveformVisualizer(
                        isListening = isSingleShotRecording,
                        isArabic = isArabic,
                        rmsLevel = voiceRmsLevel,
                        partialText = voicePartialText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .align(Alignment.CenterHorizontally)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    )

                    // --- AI IMAGE CREATOR STUDIO BAR (Visible when Create Image mode is active) ---
                    AnimatedVisibility(
                        visible = isImageGenMode,
                        enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Bottom),
                        exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom),
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            ImageStudioControlBar(
                                selectedStyle = imageArtStyle,
                                onSelectStyle = { viewModel.setImageArtStyle(it) },
                                selectedRatio = imageAspectRatio,
                                onSelectRatio = { viewModel.setImageAspectRatio(it) },
                                selectedQuality = imageQualityTier,
                                onSelectQuality = { viewModel.setImageQualityTier(it) },
                                canEnhancePrompt = currentQuery.isNotBlank(),
                                isEnhancingPrompt = isEnhancingPrompt,
                                onEnhancePrompt = { viewModel.enhanceCurrentImagePrompt() },
                                showQuickIdeas = currentQuery.isBlank() && attachedImages.isEmpty(),
                                onApplyIdea = { idea ->
                                    viewModel.updateQuery(idea)
                                    isAskBarExpanded = true
                                },
                                isArabic = isArabic,
                                isDark = isDark
                            )
                        }
                    }

                    // --- REAL LIQUID GLASS EXPANDABLE SEARCH / MULTIMODAL INPUT PILL ---
                    ExpandableStylishAskBar(
                        textInput = currentQuery,
                        onTextChange = { viewModel.updateQuery(it) },
                        isExpanded = isAskBarExpanded,
                        onExpandedChange = { isAskBarExpanded = it },
                        isArabic = isArabic,
                        isDark = isDark,
                        autoVoice = autoVoice,
                        isImageGenMode = isImageGenMode,
                        isVoiceRecording = isSingleShotRecording,
                        isLoading = isLoading,
                        attachedImages = attachedImages,
                        onRemoveImage = { id -> viewModel.removeAttachedImage(id) },
                        onPickGalleryClick = onPickGalleryClick,
                        onTakeCameraClick = onTakeCameraClick,
                        onVoiceMicClick = onVoiceMicClick,
                        onToggleImageGen = {
                            haptics.lightTick()
                            viewModel.toggleImageGenMode()
                        },
                        onToggleAutoVoice = {
                            haptics.lightTick()
                            viewModel.toggleAutoVoice()
                        },
                        onSubmit = {
                            haptics.click()
                            if (isSingleShotRecording) {
                                voiceRecognizer.stopListening()
                            }
                            viewModel.submitDiagnosticQuery()
                        },
                        onStopResponse = {
                            haptics.lightTick()
                            viewModel.cancelActiveResponse()
                        },
                        onSendWave = { sendWaveNonce++ },
                        collapseTriggerNonce = collapseAskBarNonce
                    )
                }
            }

            // App-Native Water Wave Send Animation emanating smoothly above the Ask Bar
            WaterWaveSendAnimation(
                triggerNonce = sendWaveNonce,
                modifier = Modifier.fillMaxSize()
            )

        // Full-Screen Built-In Interactive Smart Route & Battery Estimator
        // Mounted directly (without AnimatedVisibility graphicsLayer) so WebView/WebGL never renders black.
        if (showRouteEstimator) {
            SmartRouteEstimatorDialog(
                isArabic = isArabic,
                isDark = isDark,
                initialCommand = mapAssistantCommand,
                onCommandConsumed = { viewModel.clearMapAssistantCommand() },
                onScanTriggered = { viewModel.triggerScanRippleWave() },
                onDismiss = { showRouteEstimator = false },
                onAskAiAboutRoute = { estimate ->
                    showRouteEstimator = false
                    val distStr = estimate.formattedDistance(isArabic)
                    val routePrompt = if (isArabic) {
                        "احسب تفاصيل وتوصيات رحلة سكوتر رابيت من ${estimate.from.name} (${estimate.from.subtitle}) إلى ${estimate.to.name} (${estimate.to.subtitle}) بوضع ${estimate.rideMode.labelAr} (${estimate.ratePerMinEgp} جنيه/دقيقة): المسافة $distStr، الوقت المتوقع حسب الزحام ${estimate.durationMinutes} دقيقة، استهلاك البطارية ${estimate.batteryDrainPercent}%، والتكلفة التقديرية ${estimate.estimatedCostEgp} جنيه."
                    } else {
                        "Analyze this scooter route from ${estimate.from.name} (${estimate.from.subtitle}) to ${estimate.to.name} (${estimate.to.subtitle}) in ${estimate.rideMode.labelEn} mode (${estimate.ratePerMinEgp} EGP/min): $distStr distance, ~${estimate.durationMinutes} min real-time traffic ride time, ${estimate.batteryDrainPercent}% battery consumption, and ${estimate.estimatedCostEgp} EGP estimated trip cost. Recommend safe lanes and parking at ${estimate.to.name}."
                    }
                    viewModel.submitQueryDirectly(routePrompt)
                }
            )
        }

        // Enterprise Performance & Resource Cost Analytics Modal
        if (showAnalyticsDashboard) {
            EnterpriseAnalyticsDialog(
                viewModel = viewModel,
                onDismiss = { viewModel.dismissAnalyticsDashboard() }
            )
        }

        // Fullscreen Generated Image Zoom Lightbox Dialog
        val previewBmp = fullscreenBitmap
        if (previewBmp != null) {
            FullscreenImageLightboxDialog(
                bitmap = previewBmp,
                isArabic = isArabic,
                onDismiss = { fullscreenBitmap = null },
                onSave = saveBitmapToGallery,
                onShare = shareBitmap,
                onRemix = { bmp ->
                    viewModel.attachBitmapForRemix(bmp)
                    isAskBarExpanded = true
                }
            )
        }
        }
    }
}

/**
 * Authentic Google Gemini Bottom Pill Bar:
 * - Clean borderless #1E1F20 dark pill (28.dp rounded corners) with subtle light-mode counterpart (#F0F4F9).
 * - Left: '+' expandable tools button (Pic, Camera, AI Art, Auto Voice)
 * - Center: Direct 'Ask Rabbit AI' BasicTextField
 * - Right: Tap-to-speak mic button + live waveform / smooth send trigger
 */
@Composable
fun ExpandableStylishAskBar(
    textInput: String,
    onTextChange: (String) -> Unit,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    isArabic: Boolean,
    isDark: Boolean,
    autoVoice: Boolean,
    isImageGenMode: Boolean,
    isVoiceRecording: Boolean,
    isLoading: Boolean,
    attachedImages: List<AttachedImage>,
    onRemoveImage: (String) -> Unit,
    onPickGalleryClick: () -> Unit,
    onTakeCameraClick: () -> Unit,
    onVoiceMicClick: () -> Unit,
    onToggleImageGen: () -> Unit,
    onToggleAutoVoice: () -> Unit,
    onSubmit: () -> Unit,
    onStopResponse: () -> Unit = {},
    onSendWave: () -> Unit = {},
    collapseTriggerNonce: Int = 0
) {
    var isSendingAnimation by remember { mutableStateOf(false) }
    var isUserActivated by remember { mutableStateOf(false) }
    var isInputFocused by remember { mutableStateOf(false) }
    var pendingAutoFocus by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptics = rememberLiquidHaptics()
    val coroutineScope = rememberCoroutineScope()

    val isMorphExpanded = isUserActivated ||
        isInputFocused ||
        isExpanded ||
        textInput.isNotEmpty() ||
        attachedImages.isNotEmpty() ||
        isVoiceRecording ||
        isImageGenMode ||
        isLoading

    LaunchedEffect(collapseTriggerNonce) {
        if (collapseTriggerNonce > 0) {
            pendingAutoFocus = false
            isInputFocused = false
            isUserActivated = false
            onExpandedChange(false)
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    LaunchedEffect(pendingAutoFocus, isMorphExpanded) {
        if (pendingAutoFocus && isMorphExpanded) {
            kotlinx.coroutines.delay(90)
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
            pendingAutoFocus = false
        }
    }

    BackHandler(
        enabled = isMorphExpanded &&
            textInput.isEmpty() &&
            attachedImages.isEmpty() &&
            !isExpanded &&
            !isVoiceRecording &&
            !isImageGenMode &&
            !isLoading
    ) {
        pendingAutoFocus = false
        isInputFocused = false
        isUserActivated = false
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    var flyingMessageText by remember { mutableStateOf<String?>(null) }
    val flyingOffsetY = remember { androidx.compose.animation.core.Animatable(0f) }
    val flyingAlpha = remember { androidx.compose.animation.core.Animatable(1f) }
    val flyingScale = remember { androidx.compose.animation.core.Animatable(0.92f) }

    val sendFlyOffset by animateFloatAsState(
        targetValue = if (isSendingAnimation) -26f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "SendFlyOffset"
    )

    val sendFlyAlpha by animateFloatAsState(
        targetValue = if (isSendingAnimation) 0f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "SendFlyAlpha"
    )

    val sendButtonScale by animateFloatAsState(
        targetValue = if (isSendingAnimation) 1.18f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "SendButtonPunch"
    )

    val plusRotation by animateFloatAsState(
        targetValue = if (isExpanded) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "GeminiPlusRotation"
    )

    val triggerSendAnimationAndSubmit: (String?) -> Unit = { overrideQuery ->
        val raw = overrideQuery ?: textInput
        val trimmed = raw.trim()
        val hasContent = trimmed.isNotBlank() || attachedImages.isNotEmpty()
        if (hasContent && !isLoading) {
            haptics.click()
            keyboardController?.hide()
            focusManager.clearFocus()
            if (overrideQuery != null) {
                onTextChange(trimmed)
            }
            val flyLabel = trimmed.ifBlank { if (isArabic) "📷 صورة مرفقة" else "📷 Photo attached" }
            pendingAutoFocus = false
            isInputFocused = false
            isUserActivated = false
            onExpandedChange(false)
            isSendingAnimation = true
            onSendWave()
            coroutineScope.launch {
                flyingMessageText = flyLabel
                flyingOffsetY.snapTo(0f)
                flyingAlpha.snapTo(1f)
                flyingScale.snapTo(0.92f)
                launch {
                    flyingOffsetY.animateTo(
                        targetValue = -110f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    flyingScale.animateTo(
                        targetValue = 1.04f,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    kotlinx.coroutines.delay(200)
                    flyingAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 220, easing = LinearEasing)
                    )
                    flyingMessageText = null
                }
            }
            onSubmit()
        }
    }

    val iconColor = if (isDark) Color(0xFFE3E3E3) else LightTextSecondary
    val canSend = (textInput.isNotBlank() || attachedImages.isNotEmpty()) && !isLoading

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .animateContentSize(spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (flyingMessageText != null) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = flyingOffsetY.value
                            scaleX = flyingScale.value
                            scaleY = flyingScale.value
                            alpha = flyingAlpha.value
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF10D876), Color(0xFF00F0FF), Color(0xFF38BDF8))
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = flyingMessageText!!,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Attached Photos Preview Strip
            if (attachedImages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 8.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    attachedImages.forEach { attached ->
                        Box(modifier = Modifier.size(56.dp)) {
                            Image(
                                bitmap = attached.bitmap.asImageBitmap(),
                                contentDescription = if (isArabic) "صورة مرفقة" else "Attached image preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(20.dp)
                                    .springTouchBounce(pressedScale = 0.85f)
                                    .clip(CircleShape)
                                    .background(Color(0xCC131314))
                                    .clickable {
                                        haptics.lightTick()
                                        onRemoveImage(attached.id)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isArabic) "إزالة الصورة" else "Remove photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Expandable Gemini Tools Tray (Borderless Pure Liquid Blurry)
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom)
            ) {
                RealLiquidGlassSurface(
                    isDark = isDark,
                    shape = RoundedCornerShape(28.dp),
                    blurRadiusPx = 84f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeatToolChipButton(
                        modifier = Modifier.weight(0.84f).testTag("compact_gallery_button"),
                        icon = Icons.Default.PhotoLibrary,
                        label = if (isArabic) "صورة" else "Gallery",
                        accentColor = Color(0xFF8AB4F8),
                        isActive = false,
                        isDark = isDark,
                        onClick = {
                            onExpandedChange(false)
                            onPickGalleryClick()
                        }
                    )
                    NeatToolChipButton(
                        modifier = Modifier.weight(0.88f).testTag("compact_camera_button"),
                        icon = Icons.Default.CameraAlt,
                        label = if (isArabic) "كاميرا" else "Camera",
                        accentColor = Color(0xFF10D876),
                        isActive = false,
                        isDark = isDark,
                        onClick = {
                            onExpandedChange(false)
                            onTakeCameraClick()
                        }
                    )
                    NeatToolChipButton(
                        modifier = Modifier.weight(1.28f).testTag("compact_image_gen_button"),
                        icon = Icons.Default.Palette,
                        label = if (isArabic) "إنشاء صورة" else "Create Image",
                        accentColor = Color(0xFFF472B6),
                        isActive = isImageGenMode,
                        isDark = isDark,
                        onClick = {
                            onToggleImageGen()
                            onExpandedChange(false)
                        }
                    )
                    IconButton(
                        onClick = {
                            haptics.lightTick()
                            onToggleAutoVoice()
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (autoVoice) Color(0x2838BDF8) else Color.Transparent)
                            .testTag("auto_voice_tts_toggle")
                    ) {
                        Icon(
                            imageVector = if (autoVoice) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (isArabic) "قراءة تلقائية" else "Auto Voice Readout",
                            tint = if (autoVoice) Color(0xFF8AB4F8) else iconColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                }
            }

            // Morphing Liquid Glass Pill ("Ask Rabbit AI..." compact pill <-> calc(100% - 24dp) 46-48dp capsule)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                contentAlignment = Alignment.Center
            ) {
                val fullBarWidth = maxWidth
                val collapsedPillWidth = 172.dp.coerceAtMost(fullBarWidth)
                val animatedBarWidth by animateDpAsState(
                    targetValue = if (isMorphExpanded) fullBarWidth else collapsedPillWidth,
                    animationSpec = tween(
                        durationMillis = 350,
                        easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                    ),
                    label = "MorphAskBarWidth"
                )

                RealLiquidGlassSurface(
                    isDark = isDark,
                    shape = RoundedCornerShape(24.dp),
                    isHighlighted = isMorphExpanded && (isInputFocused || isVoiceRecording || isImageGenMode),
                    blurRadiusPx = 92f,
                    shadowElevation = if (isDark) 6.dp else 10.dp,
                    modifier = Modifier
                        .width(animatedBarWidth)
                        .heightIn(min = 46.dp)
                        .testTag("gemini_bottom_ask_bar")
                ) {
                    if (!isMorphExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clickable {
                                    haptics.lightTick()
                                    isUserActivated = true
                                    pendingAutoFocus = true
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            RabbitBrandLogo(
                                size = 19.dp,
                                framed = false,
                                animateGlow = false
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = if (isArabic) "اسأل Rabbit AI..." else "Ask Rabbit AI...",
                                color = if (isDark) Color(0xFFE3E3E3) else LightTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // '+' Button (Toggles Gallery / Camera / AI Art / Auto Voice tray)
                            IconButton(
                                onClick = {
                                    haptics.lightTick()
                                    onExpandedChange(!isExpanded)
                                },
                                modifier = Modifier.testTag("gemini_plus_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isExpanded) {
                                                if (isDark) Color(0xFF282A2C) else Color(0xFFE4E7EC)
                                            } else Color.Transparent
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = if (isArabic) "إضافة أداة أو صورة" else "Add media or tools",
                                        tint = iconColor,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer { rotationZ = plusRotation }
                                    )
                                }
                            }

                            // Single-line initially 'Ask Rabbit AI...' Input Field (expands vertically only if multi-line typed)
                            BasicTextField(
                                value = textInput,
                                onValueChange = onTextChange,
                                textStyle = TextStyle(
                                    color = if (isDark) Color(0xFFE3E3E3) else LightTextPrimary,
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                ),
                                cursorBrush = SolidColor(if (isDark) Color(0xFF10D876) else Color(0xFF0D9458)),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = { triggerSendAnimationAndSubmit(null) }
                                ),
                                maxLines = 4,
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 32.dp)
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (textInput.isEmpty()) {
                                            Text(
                                                text = when {
                                                    isImageGenMode -> if (isArabic) "اوصف الصورة..." else "Describe image to create..."
                                                    isVoiceRecording -> if (isArabic) "جاري الاستماع..." else "Listening..."
                                                    else -> if (isArabic) "اسأل Rabbit AI..." else "Ask Rabbit AI..."
                                                },
                                                color = if (isImageGenMode) Color(0xFFF472B6).copy(alpha = 0.85f)
                                                else if (isDark) Color(0xFF9AA0A6) else LightTextMuted,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .onFocusChanged { focusState ->
                                        isInputFocused = focusState.isFocused
                                        if (!focusState.isFocused &&
                                            !pendingAutoFocus &&
                                            textInput.isEmpty() &&
                                            attachedImages.isEmpty() &&
                                            !isExpanded &&
                                            !isVoiceRecording &&
                                            !isImageGenMode &&
                                            !isLoading
                                        ) {
                                            isUserActivated = false
                                        }
                                    }
                                    .testTag("gemini_prompt_input")
                            )

                            // Tap-to-Speak Microphone Button
                            IconButton(
                                onClick = onVoiceMicClick,
                                modifier = Modifier.testTag("compact_mic_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isVoiceRecording) Color(0x2810D876) else Color.Transparent
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isVoiceRecording) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = if (isArabic) "التحدث مع رابيت AI" else "Tap to speak",
                                        tint = if (isVoiceRecording) Color(0xFF10D876) else iconColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            // Send ('↑') / Stop Response ('■') Button
                            IconButton(
                                onClick = {
                                    if (isLoading) {
                                        haptics.click()
                                        onStopResponse()
                                    } else if (canSend) {
                                        triggerSendAnimationAndSubmit(null)
                                    } else {
                                        haptics.lightTick()
                                    }
                                },
                                modifier = Modifier
                                    .scale(sendButtonScale)
                                    .testTag(if (isLoading) "gemini_stop_response_button" else "gemini_send_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isLoading -> if (isDark) Color(0xFFF1F3F4) else Color(0xFF131314)
                                                canSend -> if (isDark) Color(0xFFF1F3F4) else Color(0xFF131314)
                                                else -> if (isDark) Color(0xFF282A2C) else Color(0xFFE4E7EC)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLoading) {
                                        Icon(
                                            imageVector = Icons.Default.Stop,
                                            contentDescription = if (isArabic) "إيقاف الرد" else "Stop response",
                                            tint = if (isDark) Color(0xFF131314) else Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.ArrowUpward,
                                            contentDescription = if (isArabic) "إرسال" else "Send",
                                            tint = if (canSend) {
                                                if (isDark) Color(0xFF131314) else Color.White
                                            } else {
                                                iconColor.copy(alpha = 0.55f)
                                            },
                                            modifier = Modifier
                                                .size(18.dp)
                                                .graphicsLayer {
                                                    translationY = sendFlyOffset
                                                    alpha = sendFlyAlpha
                                                }
                                        )
                                    }
                                }
                            }

                            LaunchedEffect(isSendingAnimation) {
                                if (isSendingAnimation) {
                                    kotlinx.coroutines.delay(240)
                                    isSendingAnimation = false
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OneUiSearchCircleAction(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    contentDesc: String,
    accentColor: Color,
    isActive: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val haptics = rememberLiquidHaptics()
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(
                if (isActive) accentColor.copy(alpha = 0.26f)
                else if (isDark) Color(0xFF282A2C) else accentColor.copy(alpha = 0.12f)
            )
            .pressScaleHaptic(haptics = haptics, pressedScale = 0.90f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (isActive) accentColor else accentColor.copy(alpha = 0.95f),
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun NeatToolChipButton(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    accentColor: Color,
    isActive: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val haptics = rememberLiquidHaptics()
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (isActive) accentColor.copy(alpha = 0.22f)
                else if (isDark) Color(0xFF282A2C) else Color.White.copy(alpha = 0.72f)
            )
            .pressScaleHaptic(haptics = haptics, pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) accentColor else accentColor.copy(alpha = 0.92f),
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            color = if (isActive) accentColor else if (isDark) Color(0xFFE2E8F0) else LightTextPrimary,
            fontSize = 10.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CleanGeminiMessageCard(
    result: ExecutiveDiagnosticResult,
    generatedBitmaps: List<Bitmap> = emptyList(),
    isArabic: Boolean,
    isDark: Boolean,
    isSpeaking: Boolean,
    animateTypewriter: Boolean = false,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    onSaveImage: (Bitmap) -> Unit = {},
    onShareImage: (Bitmap) -> Unit = {},
    onPreviewImage: (Bitmap) -> Unit = {},
    onRemixImage: (Bitmap) -> Unit = {},
    onRegenerateImage: () -> Unit = {},
    onSaveReport: () -> Unit,
    onCopy: () -> Unit,
    onCodeCopied: () -> Unit = {}
) {
    val haptics = rememberLiquidHaptics()
    val customFont = LocalCustomFontColor.current
    val primaryTextColor = if (customFont != Color.Unspecified) customFont else (if (isDark) Color.White else LightTextPrimary)

    // Clean Transparent AI Message (NO background under text)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(vertical = 4.dp, horizontal = 4.dp)
    ) {
        Column {
            // Compact Header Row: Identity + Model label
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RabbitBrandLogo(
                    size = 19.dp,
                    framed = true
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = "Rabbit AI",
                    color = primaryTextColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = result.modelUsed.ifBlank { if (result.isFromAi) "Rabbit Pro Max" else "Rabbit AI" },
                    color = Color(0xFF38BDF8),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Main Text Content (Smooth V3.0 20%+ faster typewriter reveal on fresh completions)
            val fullDisplayText = result.fullMarkdownResponse.ifBlank { result.executiveSummary }
            val (visibleDisplayText, _) = rememberV30TypewriterText(
                fullText = fullDisplayText,
                animateOnMount = animateTypewriter,
                isStreaming = false
            )
            RichAiMarkdownContent(
                rawText = visibleDisplayText,
                isDark = isDark,
                primaryTextColor = primaryTextColor,
                onCodeCopied = onCodeCopied
            )

            // Generated AI Artwork / Photos
            if (generatedBitmaps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                ImageCreatorGalleryCard(
                    bitmaps = generatedBitmaps,
                    promptQuery = result.query,
                    modelUsed = result.modelUsed,
                    styleLabel = result.imageStyleLabel,
                    aspectRatioLabel = result.imageAspectRatioLabel,
                    enhancedPromptUsed = result.enhancedPromptUsed,
                    latencyMs = result.generationLatencyMs,
                    isArabic = isArabic,
                    isDark = isDark,
                    onPreview = onPreviewImage,
                    onSave = onSaveImage,
                    onShare = onShareImage,
                    onRemix = onRemixImage,
                    onRegenerate = onRegenerateImage
                )
            }

            // Solution Steps (Only if technical issue)
            if (!result.isGeneralChat && result.solutionFrameworkSteps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isArabic) "خطوات الحل السريع" else "ACTIONABLE SOLUTION STEPS",
                    color = Color(0xFF38BDF8),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                )
                Spacer(modifier = Modifier.height(5.dp))

                result.solutionFrameworkSteps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${index + 1}.",
                            color = Color(0xFF38BDF8),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = step,
                            color = if (isDark) Color(0xFFE2E8F0) else LightTextSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 17.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Financial Guarantee Box
                if (result.financialSafeguardAssurance.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDark) Color(0x12FFFFFF) else LightSurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Security, contentDescription = "Safeguard", tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = result.financialSafeguardAssurance,
                            color = if (isDark) Color(0xFFCBD5E1) else LightTextSecondary,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Compact Copy + Speaker Mini-Icon directly under every Rabbit AI reply
            ReplyActionBar(
                isArabic = isArabic,
                isDark = isDark,
                isSpeaking = isSpeaking,
                showSave = !result.isGeneralChat,
                onCopy = onCopy,
                onSpeakToggle = {
                    if (isSpeaking) onStopSpeak() else onSpeak()
                },
                onSaveReport = onSaveReport
            )
        }
    }
}

@Composable
private fun ReplyActionBar(
    isArabic: Boolean,
    isDark: Boolean,
    isSpeaking: Boolean,
    showSave: Boolean,
    onCopy: () -> Unit,
    onSpeakToggle: () -> Unit,
    onSaveReport: () -> Unit = {}
) {
    val haptics = rememberLiquidHaptics()
    var copiedFeedback by remember { mutableStateOf(false) }
    var savedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            kotlinx.coroutines.delay(1300)
            copiedFeedback = false
        }
    }
    LaunchedEffect(savedFeedback) {
        if (savedFeedback) {
            kotlinx.coroutines.delay(1400)
            savedFeedback = false
        }
    }

    val subtleMuted = if (isDark) Color(0xFF9AA0A6) else LightTextMuted
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Compact Copy button
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .background(if (copiedFeedback) Color(0x2010D876) else Color.Transparent)
                .springTouchBounce(pressedScale = 0.88f)
                .clickable {
                    haptics.successRipple()
                    copiedFeedback = true
                    onCopy()
                }
                .padding(horizontal = 7.dp, vertical = 4.dp)
                .testTag("reply_copy_button"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (copiedFeedback) Icons.Default.Check else Icons.Default.ContentCopy,
                contentDescription = if (isArabic) "نسخ" else "Copy",
                tint = if (copiedFeedback) Color(0xFF10D876) else subtleMuted,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (copiedFeedback) {
                    if (isArabic) "تم النسخ" else "Copied"
                } else {
                    if (isArabic) "نسخ" else "Copy"
                },
                color = if (copiedFeedback) Color(0xFF10D876) else subtleMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Compact Speaker mini-icon directly next to "Copy" (reads aloud in selected Gemini voice & toggles to Stop)
        IconButton(
            onClick = {
                haptics.lightTick()
                onSpeakToggle()
            },
            modifier = Modifier
                .springTouchBounce(pressedScale = 0.85f)
                .testTag("reply_speaker_button")
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isSpeaking) Color(0x28EF4444) else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isSpeaking) (if (isArabic) "إيقاف" else "Stop") else (if (isArabic) "استماع" else "Speak"),
                    tint = if (isSpeaking) AlertRed else Color(0xFF38BDF8),
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        if (showSave) {
            IconButton(
                onClick = {
                    haptics.successRipple()
                    savedFeedback = true
                    onSaveReport()
                },
                modifier = Modifier
                    .springTouchBounce(pressedScale = 0.85f)
                    .testTag("reply_save_report_button")
            ) {
                Icon(
                    imageVector = if (savedFeedback) Icons.Default.Check else Icons.Default.BookmarkAdd,
                    contentDescription = if (isArabic) "حفظ التقرير" else "Save Report",
                    tint = if (savedFeedback) Color(0xFF10D876) else Color(0xFF38BDF8),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/**
 * Native AI Text Highlighting & Rich Markdown Engine:
 * Parses markdown headers (#, ##, ###), bold (**text**), italics (*text*), bullets (* / - / +),
 * and vehicle telematics figures without displaying raw markdown symbols.
 */
fun buildAiHighlightedAnnotatedText(
    text: String,
    isDark: Boolean
): AnnotatedString {
    if (text.isBlank()) return AnnotatedString("")

    val primaryAccent = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val headingColor = if (isDark) Color(0xFFE0F2FE) else Color(0xFF0F172A)
    val codeHighlightBg = if (isDark) Color(0x3538BDF8) else Color(0x280284C7)
    val successHighlightBg = if (isDark) Color(0x3810B981) else Color(0x2810B981)
    val brandHighlightBg = if (isDark) Color(0x30818CF8) else Color(0x206366F1)

    val telematicsPattern = Regex(
        """(RB-[A-Z0-9-]+|EGP\s*\d+|100%|\b[0-9]+-[0-9]+\s*km/h\b|RabbitAI®|Rabbit\s*Prime|Cairo\s*Hub|Zayed|Zamalek|AUC\s*Gate|BLE\s*[0-9.]+|QR\s*code|GPS\s*Drift)""",
        RegexOption.IGNORE_CASE
    )

    fun AnnotatedString.Builder.appendWithTelematicsHighlights(rawText: String) {
        val matches = telematicsPattern.findAll(rawText).toList()
        if (matches.isEmpty()) {
            append(rawText)
            return
        }
        var last = 0
        for (m in matches) {
            if (m.range.first > last) {
                append(rawText.substring(last, m.range.first))
            }
            val matchVal = m.value
            val bg = when {
                matchVal.startsWith("RB-", ignoreCase = true) -> codeHighlightBg
                matchVal.contains("100%", ignoreCase = true) || matchVal.contains("EGP", ignoreCase = true) -> successHighlightBg
                else -> brandHighlightBg
            }
            withStyle(
                SpanStyle(
                    background = bg,
                    fontWeight = FontWeight.SemiBold
                )
            ) {
                append(matchVal)
            }
            last = m.range.last + 1
        }
        if (last < rawText.length) {
            append(rawText.substring(last))
        }
    }

    // Handles inline markdown formatting: **bold**, *italic*, `code`
    fun AnnotatedString.Builder.appendInlineMarkdown(lineText: String) {
        val inlinePattern = Regex("""(\*\*\*(.+?)\*\*\*|\*\*(.+?)\*\*|\*(.+?)\*|`([^`]+)`)""")
        val matches = inlinePattern.findAll(lineText).toList()
        if (matches.isEmpty()) {
            appendWithTelematicsHighlights(lineText)
            return
        }
        var last = 0
        for (m in matches) {
            if (m.range.first > last) {
                appendWithTelematicsHighlights(lineText.substring(last, m.range.first))
            }
            val whole = m.value
            when {
                // ***bold italic***
                whole.startsWith("***") && whole.endsWith("***") && whole.length > 6 -> {
                    val content = whole.substring(3, whole.length - 3)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = primaryAccent)) {
                        appendWithTelematicsHighlights(content)
                    }
                }
                // **bold**
                whole.startsWith("**") && whole.endsWith("**") && whole.length > 4 -> {
                    val content = whole.substring(2, whole.length - 2)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A))) {
                        appendWithTelematicsHighlights(content)
                    }
                }
                // `code`
                whole.startsWith("`") && whole.endsWith("`") && whole.length > 2 -> {
                    val content = whole.substring(1, whole.length - 1)
                    withStyle(SpanStyle(background = codeHighlightBg, fontWeight = FontWeight.SemiBold, fontFamily = JetBrainsMonoFontFamily)) {
                        append(content)
                    }
                }
                // *italic*
                whole.startsWith("*") && whole.endsWith("*") && whole.length > 2 -> {
                    val content = whole.substring(1, whole.length - 1)
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        appendWithTelematicsHighlights(content)
                    }
                }
                else -> {
                    appendWithTelematicsHighlights(whole)
                }
            }
            last = m.range.last + 1
        }
        if (last < lineText.length) {
            appendWithTelematicsHighlights(lineText.substring(last))
        }
    }

    return buildAnnotatedString {
        val lines = text.split("\n")
        lines.forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trimStart()
            when {
                // Header: # , ## , ### , ####
                trimmed.startsWith("#") -> {
                    val hashes = trimmed.takeWhile { it == '#' }
                    if (hashes.length in 1..6 && (trimmed.length == hashes.length || trimmed[hashes.length] == ' ')) {
                        val headerText = trimmed.drop(hashes.length).trimStart()
                        val headerSize = when (hashes.length) {
                            1 -> 16.sp
                            2 -> 14.5.sp
                            else -> 13.5.sp
                        }
                        withStyle(
                            SpanStyle(
                                fontSize = headerSize,
                                fontWeight = FontWeight.Black,
                                color = headingColor
                            )
                        ) {
                            appendInlineMarkdown(headerText)
                        }
                    } else {
                        appendInlineMarkdown(rawLine)
                    }
                }
                // Bullet list: * , - , +
                (trimmed.startsWith("* ") || trimmed.startsWith("- ") || trimmed.startsWith("+ ")) -> {
                    val indent = rawLine.takeWhile { it.isWhitespace() }
                    val bulletContent = trimmed.drop(2)
                    withStyle(SpanStyle(color = primaryAccent, fontWeight = FontWeight.Black)) {
                        append("$indent• ")
                    }
                    appendInlineMarkdown(bulletContent)
                }
                // Numbered list: 1. , 2. , etc.
                Regex("""^\d+\.\s+.*""").matches(trimmed) -> {
                    val indent = rawLine.takeWhile { it.isWhitespace() }
                    val numPrefix = trimmed.substringBefore(". ") + ". "
                    val itemContent = trimmed.drop(numPrefix.length)
                    withStyle(SpanStyle(color = primaryAccent, fontWeight = FontWeight.ExtraBold)) {
                        append("$indent$numPrefix")
                    }
                    appendInlineMarkdown(itemContent)
                }
                else -> {
                    appendInlineMarkdown(rawLine)
                }
            }

            if (index < lines.size - 1) {
                append("\n")
            }
        }
    }
}

/**
 * Structured block representation for rich Markdown rendering (Tables, Fenced Code Blocks, Dividers, and Formatted Text).
 */
sealed class AiMarkdownBlock {
    data class TextBlock(val text: String) : AiMarkdownBlock()
    data class CodeBlock(val language: String, val code: String) : AiMarkdownBlock()
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : AiMarkdownBlock()
    data object DividerBlock : AiMarkdownBlock()
}

private val TABLE_SEPARATOR_REGEX = Regex("""^\s*\|?\s*:?-{2,}:?(\s*\|\s*:?-{2,}:?)*\s*\|?\s*$""")
private val DIVIDER_LINE_REGEX = Regex("""^\s*([-*_])(\s*\1){2,}\s*$""")

private fun parsePipeCells(line: String): List<String> {
    var trimmed = line.trim()
    if (trimmed.startsWith("|")) trimmed = trimmed.drop(1)
    if (trimmed.endsWith("|")) trimmed = trimmed.dropLast(1)
    return trimmed.split("|").map { it.trim() }
}

/**
 * Parses Markdown into ordered Text, Table, Divider, and Fenced Code blocks without leaking raw syntax.
 */
fun parseEnhancedMarkdownBlocks(rawText: String): List<AiMarkdownBlock> {
    if (rawText.isBlank()) return emptyList()
    val lines = rawText.split("\n")
    val blocks = mutableListOf<AiMarkdownBlock>()
    val textBuffer = mutableListOf<String>()

    fun flushTextBuffer() {
        val joined = textBuffer.joinToString("\n").trimEnd()
        if (joined.isNotBlank()) {
            blocks.add(AiMarkdownBlock.TextBlock(joined))
        }
        textBuffer.clear()
    }

    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trimStart()

        // 1. Fenced Code Block (```lang ... ```)
        if (trimmed.startsWith("```")) {
            flushTextBuffer()
            val language = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size && lines[i].trimStart().startsWith("```")) {
                i++
            }
            blocks.add(AiMarkdownBlock.CodeBlock(language = language, code = codeLines.joinToString("\n").trimEnd()))
            continue
        }

        // 2. Markdown Table (| col1 | col2 | followed by | --- | --- |)
        if (trimmed.contains("|") && i + 1 < lines.size && TABLE_SEPARATOR_REGEX.matches(lines[i + 1])) {
            flushTextBuffer()
            val headers = parsePipeCells(line)
            i += 2 // skip header + separator
            val rows = mutableListOf<List<String>>()
            while (i < lines.size) {
                val rowLine = lines[i].trim()
                if (!rowLine.contains("|") || rowLine.isBlank()) break
                val cells = parsePipeCells(rowLine)
                val normalized = List(headers.size) { colIdx -> cells.getOrElse(colIdx) { "" } }
                rows.add(normalized)
                i++
            }
            blocks.add(AiMarkdownBlock.TableBlock(headers = headers, rows = rows))
            continue
        }

        // 3. Markdown Horizontal Rule (---, ***, ___)
        if (DIVIDER_LINE_REGEX.matches(line)) {
            flushTextBuffer()
            blocks.add(AiMarkdownBlock.DividerBlock)
            i++
            continue
        }

        textBuffer.add(line)
        i++
    }
    flushTextBuffer()
    return blocks
}

/**
 * Renders rich AI Markdown: formatted tables, dividers, copyable code/command blocks, headers, bold text, and bullet lists.
 */
@Composable
fun RichAiMarkdownContent(
    rawText: String,
    isDark: Boolean,
    primaryTextColor: Color,
    onCodeCopied: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val blocks = remember(rawText) { parseEnhancedMarkdownBlocks(rawText) }
    val clipboardManager = LocalClipboardManager.current
    val haptics = rememberLiquidHaptics()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is AiMarkdownBlock.DividerBlock -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        thickness = 1.dp,
                        color = if (isDark) Color(0x2E38BDF8) else LightBorder
                    )
                }

                is AiMarkdownBlock.TextBlock -> {
                    val annotated = remember(block.text, isDark) {
                        buildAiHighlightedAnnotatedText(block.text, isDark)
                    }
                    Text(
                        text = annotated,
                        color = primaryTextColor,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.1.sp,
                        modifier = Modifier.glassifiedReveal(
                            revealKey = block.text.take(32),
                            initialBlurPx = 7f,
                            durationMillis = 300
                        )
                    )
                }

                is AiMarkdownBlock.CodeBlock -> {
                    var copied by remember(block.code) { mutableStateOf(false) }
                    LaunchedEffect(copied) {
                        if (copied) {
                            kotlinx.coroutines.delay(1400)
                            copied = false
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF131314) else Color.White.copy(alpha = 0.72f))
                            .testTag("markdown_code_block")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isDark) Color(0xFF1E1F20) else LightSurfaceElevated)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = block.language.ifBlank { "COMMAND" }.uppercase(),
                                color = Color(0xFF38BDF8),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptics.successRipple()
                                        clipboardManager.setText(AnnotatedString(block.code))
                                        copied = true
                                        onCodeCopied()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                    .testTag("markdown_copy_code_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = "Copy Code",
                                    tint = if (copied) RabbitMint else Color(0xFF9AA0A6),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (copied) "Copied" else "Copy",
                                    color = if (copied) RabbitMint else if (isDark) Color(0xFFBDC1C6) else LightTextSecondary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = block.code,
                                color = if (isDark) Color(0xFFF1F3F4) else Color(0xFF1F1F1F),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                is AiMarkdownBlock.TableBlock -> {
                    val tableBorder = if (isDark) Color(0x2EFFFFFF) else LightBorder
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF131314) else Color.White.copy(alpha = 0.72f))
                            .horizontalScroll(rememberScrollState())
                            .testTag("markdown_table_block")
                    ) {
                        Column {
                            // Header Row
                            Row(
                                modifier = Modifier
                                    .background(if (isDark) Color(0xFF1E1F20) else LightSurfaceElevated)
                                    .padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                block.headers.forEach { header ->
                                    Text(
                                        text = buildAiHighlightedAnnotatedText(header, isDark),
                                        color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .widthIn(min = 96.dp, max = 180.dp)
                                            .padding(horizontal = 8.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = tableBorder)
                            block.rows.forEachIndexed { rowIdx, row ->
                                val rowBg = if (rowIdx % 2 == 1) {
                                    if (isDark) Color(0x14FFFFFF) else Color(0x0D0F172A)
                                } else {
                                    Color.Transparent
                                }
                                Row(
                                    modifier = Modifier
                                        .background(rowBg)
                                        .padding(vertical = 7.dp, horizontal = 6.dp)
                                ) {
                                    row.forEach { cell ->
                                        Text(
                                            text = buildAiHighlightedAnnotatedText(cell, isDark),
                                            color = primaryTextColor,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp,
                                            modifier = Modifier
                                                .widthIn(min = 96.dp, max = 180.dp)
                                                .padding(horizontal = 8.dp)
                                        )
                                    }
                                }
                                if (rowIdx < block.rows.lastIndex) {
                                    HorizontalDivider(color = tableBorder.copy(alpha = 0.45f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Generates 3 contextual tappable follow-up suggestion chips tailored to an AI response.
 */
fun buildContextualFollowUpChips(messageText: String, isArabic: Boolean): List<String> {
    val lower = messageText.lowercase()
    return when {
        lower.contains("battery") || lower.contains("range") || lower.contains("route") ||
            lower.contains("بطارية") || lower.contains("مسار") -> {
            if (isArabic) listOf("حساب استهلاك البطارية", "أقرب محطة رابيت", "قواعد الركن الخضراء")
            else listOf("Estimate battery drain", "Find nearest hub", "Show parking rules")
        }
        lower.contains("error") || lower.contains("qr") || lower.contains("ble") ||
            lower.contains("lock") || lower.contains("قفل") || lower.contains("عطل") -> {
            if (isArabic) listOf("خطوات فحص BLE", "أقرب محطة رابيت", "قواعد الركن الخضراء")
            else listOf("Run BLE check steps", "Find nearest hub", "Show parking rules")
        }
        lower.contains("hub") || lower.contains("zayed") || lower.contains("zamalek") ||
            lower.contains("maadi") || lower.contains("محطة") -> {
            if (isArabic) listOf("حساب استهلاك البطارية", "قواعد الركن الخضراء", "مواصفات سكوتر Pro")
            else listOf("Estimate battery drain", "Show parking rules", "Compare Rabbit Pro specs")
        }
        else -> {
            if (isArabic) listOf("أقرب محطة رابيت", "حساب استهلاك البطارية", "قواعد الركن الخضراء")
            else listOf("Find nearest hub", "Estimate battery drain", "Show parking rules")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContextualFollowUpChipsRow(
    chips: List<String>,
    isDark: Boolean,
    onChipClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (chips.isEmpty()) return
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
            .testTag("followup_chips_row"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        chips.forEachIndexed { idx, chip ->
            RealLiquidGlassSurface(
                isDark = isDark,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .springTouchBounce()
                    .clickable { onChipClick(chip) }
                    .testTag("followup_chip_$idx")
            ) {
                Text(
                    text = chip,
                    color = if (isDark) TextPrimary else LightTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun GeminiThinkingStatusRow(
    isArabic: Boolean,
    isDark: Boolean,
    hasStreamingStarted: Boolean
) {
    var phaseIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(hasStreamingStarted) {
        if (!hasStreamingStarted) {
            phaseIndex = 0
            kotlinx.coroutines.delay(1300L)
            phaseIndex = 1
            kotlinx.coroutines.delay(1800L)
            phaseIndex = 2
        }
    }

    val statusText = when {
        hasStreamingStarted -> if (isArabic) "جاري كتابة الرد..." else "Responding..."
        phaseIndex == 0 -> if (isArabic) "جاري التفكير..." else "Thinking..."
        phaseIndex == 1 -> if (isArabic) "جاري جمع المعلومات..." else "Gathering info..."
        else -> if (isArabic) "جاري تجهيز الإجابة..." else "Preparing answer..."
    }

    val infiniteTransition = rememberInfiniteTransition(label = "GeminiThinkingShimmer")
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -120f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ThinkingShimmerShift"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ThinkingSparklePulse"
    )

    val shimmerBrush = remember(shimmerShift, isDark) {
        val baseColor = if (isDark) Color(0xFFB8C4D4) else Color(0xFF475569)
        val highlight = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        val mint = if (isDark) Color(0xFF10D876) else Color(0xFF059669)
        Brush.linearGradient(
            colors = listOf(baseColor, mint, highlight, baseColor),
            start = androidx.compose.ui.geometry.Offset(shimmerShift, 0f),
            end = androidx.compose.ui.geometry.Offset(shimmerShift + 160f, 36f)
        )
    }

    Row(
        modifier = Modifier
            .background(Color.Transparent)
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .testTag("gemini_thinking_indicator"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RabbitBrandLogo(
            size = 24.dp,
            framed = true,
            animateGlow = true
        )

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (isDark) Color(0x88131314) else Color(0x99ECEEF2))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = if (isDark) Color(0xFF10D876) else Color(0xFF059669),
                modifier = Modifier
                    .size(13.dp)
                    .scale(pulseScale)
            )
            AnimatedContent(
                targetState = statusText,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically { it / 3 })
                        .togetherWith(fadeOut(tween(160)) + slideOutVertically { -it / 3 })
                },
                label = "GeminiThinkingPhase"
            ) { label ->
                Text(
                    text = label,
                    style = TextStyle(
                        brush = shimmerBrush,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
