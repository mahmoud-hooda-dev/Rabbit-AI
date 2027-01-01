package com.example.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.MainActivity
import com.example.data.ai.RabbitEnterpriseAiEngine
import com.example.ui.components.SiriBixbyAssistantBar
import com.example.ui.components.WaterWaveSendAnimation
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MyApplicationTheme
import androidx.compose.runtime.mutableStateListOf
import com.example.data.ai.ExecutiveDiagnosticResult
import com.example.ui.RabbitChatMessage
import com.example.util.AiVoiceProfile
import com.example.util.ChatPersistenceHelper
import com.example.util.GamingTtsManager
import com.example.util.RabbitDeviceActionExecutor
import com.example.util.VoiceRecognizerManager
import com.example.util.configureAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Translucent system overlay launched when the user long-presses the Side/Power button
 * (ACTION_ASSIST / ACTION_VOICE_COMMAND / VoiceInteractionSession) or triggers Test Wakeup.
 * Automatically animates neon edge lines outward from the physical side-button coordinate,
 * pops up the Siri/Bixby assistant bar, and opens voice recording immediately.
 */
class AssistantWakeActivity : ComponentActivity() {

    companion object {
        const val EXTRA_FROM_SIDE_BUTTON = "extra_from_side_button"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        val appPrefs = getSharedPreferences("rabbit_app_prefs", Context.MODE_PRIVATE)
        val savedMode = runCatching {
            AppThemeMode.valueOf(
                appPrefs.getString("rabbit_app_theme_mode", AppThemeMode.SYSTEM.name)
                    ?: AppThemeMode.SYSTEM.name
            )
        }.getOrDefault(AppThemeMode.SYSTEM)

        setContent {
            val isSystemDark = isSystemInDarkTheme()
            val isDarkTheme = when (savedMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemDark
            }
            LaunchedEffect(isDarkTheme) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !isDarkTheme
                    isAppearanceLightNavigationBars = !isDarkTheme
                }
            }
            MyApplicationTheme(darkTheme = isDarkTheme) {
                AssistantWakeOverlayContent(
                    onOpenFullApp = { spokenQuery, sessionIdToRestore ->
                        val intent = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            if (!sessionIdToRestore.isNullOrBlank()) {
                                putExtra("extra_restore_session_id", sessionIdToRestore)
                            } else if (!spokenQuery.isNullOrBlank()) {
                                putExtra("extra_initial_query", spokenQuery)
                            }
                        }
                        ContextCompat.startActivity(this, intent, null)
                        finish()
                    },
                    onDismiss = {
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun AssistantWakeOverlayContent(
    onOpenFullApp: (String?, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    val prefs = remember(context) {
        context.getSharedPreferences("rabbit_app_prefs", Context.MODE_PRIVATE)
    }
    var isArabic by remember(prefs) {
        mutableStateOf(prefs.getBoolean("rabbit_is_arabic_pref", false))
    }
    val preferredModel = remember(prefs) {
        prefs.getString("custom_ai_model", RabbitEnterpriseAiEngine.MODEL_RABBIT_PRO_MAX)
            ?: RabbitEnterpriseAiEngine.MODEL_RABBIT_PRO_MAX
    }
    val localAuthManager = remember(context) { com.example.util.LocalAccountAuthManager(context) }
    val activeLocalSession = remember(localAuthManager) { localAuthManager.getActiveSession() }
    val userEmail = remember(prefs, activeLocalSession) {
        activeLocalSession?.handle ?: prefs.getString("google_email", "").orEmpty()
    }
    val userDisplayName = remember(prefs, activeLocalSession) {
        activeLocalSession?.effectiveDisplayName?.takeIf { it.isNotBlank() }
            ?: run {
                val isSigned = prefs.getBoolean("google_is_signed_in", false)
                val raw = prefs.getString("google_display_name", "") ?: ""
                if (isSigned && raw.isNotBlank() && !raw.equals("Guest", ignoreCase = true)) raw else ""
            }
    }
    var voiceProfile by remember(prefs) {
        val id = prefs.getString("rabbit_ai_voice_profile", AiVoiceProfile.AOEDE.id) ?: AiVoiceProfile.AOEDE.id
        mutableStateOf(AiVoiceProfile.fromId(id))
    }
    val wakeSessionId = remember { UUID.randomUUID().toString() }
    val wakeMessages = remember { mutableStateListOf<RabbitChatMessage>() }

    val aiEngine = remember { RabbitEnterpriseAiEngine() }
    val voiceRecognizer = remember(context) { VoiceRecognizerManager(context) }
    val ttsManager = remember(context) {
        GamingTtsManager(context).apply {
            setVoiceProfile(voiceProfile)
            setLanguageArabic(isArabic)
        }
    }

    DisposableEffect(voiceRecognizer, ttsManager) {
        onDispose {
            voiceRecognizer.destroy()
            ttsManager.shutdown()
        }
    }

    val isListening by voiceRecognizer.isListening.collectAsState()
    val partialVoiceText by voiceRecognizer.partialText.collectAsState()
    val rmsLevel by voiceRecognizer.rmsLevel.collectAsState()
    val voiceError by voiceRecognizer.errorMessage.collectAsState()
    val isSpeaking by ttsManager.isSpeakingState.collectAsState()

    var queryText by remember { mutableStateOf("") }
    var responseText by remember { mutableStateOf("") }
    var actionBadge by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var showBar by remember { mutableStateOf(false) }
    var wakeWaveNonce by remember { mutableIntStateOf(0) }
    var autoSpeakNextReply by remember { mutableStateOf(true) }

    fun submitQuestion(question: String, speakReply: Boolean) {
        val clean = question.trim()
        if (clean.isBlank() || isThinking) return
        wakeWaveNonce += 1
        queryText = clean
        autoSpeakNextReply = speakReply
        responseText = ""
        actionBadge = ""
        ttsManager.stop()

        // 1. Instant <20ms execution for direct commands like "Open WhatsApp", "Set timer", etc.
        val quickAction = RabbitDeviceActionExecutor.tryExecuteQuickCommand(context, clean)
        if (quickAction != null && quickAction.handled) {
            val reply = quickAction.localizedMessage(isArabic)
            val fullMsg = if (quickAction.actionBadge.isNotBlank()) "⚡ ${quickAction.actionBadge}\n\n$reply" else reply
            responseText = reply
            actionBadge = quickAction.actionBadge
            wakeMessages.add(RabbitChatMessage(isUser = true, text = clean))
            wakeMessages.add(
                RabbitChatMessage(
                    isUser = false,
                    text = fullMsg,
                    diagnosticResult = ExecutiveDiagnosticResult(
                        query = clean,
                        issueCategory = "Device Action",
                        executiveSummary = reply,
                        fullMarkdownResponse = fullMsg,
                        isFromAi = true,
                        isGeneralChat = true
                    )
                )
            )
            scope.launch {
                ChatPersistenceHelper.upsertChatSession(
                    context = context,
                    sessionId = wakeSessionId,
                    messages = wakeMessages.toList(),
                    userEmail = userEmail,
                    titlePrefix = "🎙️ "
                )
            }
            if (autoSpeakNextReply && reply.isNotBlank()) {
                ttsManager.speak(reply)
            }
            return
        }

        val historyBeforeTurn = wakeMessages.toList()
        wakeMessages.add(RabbitChatMessage(isUser = true, text = clean))
        scope.launch {
            ChatPersistenceHelper.upsertChatSession(
                context = context,
                sessionId = wakeSessionId,
                messages = wakeMessages.toList(),
                userEmail = userEmail,
                titlePrefix = "🎙️ "
            )
        }

        isThinking = true
        val queryHasArabic = clean.any { it in '\u0600'..'\u06FF' }
        val replyIsArabic = isArabic || queryHasArabic
        if (autoSpeakNextReply) {
            ttsManager.beginLiveSpeechStream(isArabic = replyIsArabic)
        }
        scope.launch {
            try {
                val result = aiEngine.diagnoseQueryStreaming(
                    userQuery = clean,
                    history = historyBeforeTurn,
                    isArabic = replyIsArabic,
                    userName = userDisplayName,
                    preferredModel = preferredModel,
                    isVoiceWakeMode = true,
                    isVerifiedOwner = activeLocalSession?.isVerifiedOwner == true,
                    onPartialText = { partial ->
                        val cleanPartial = partial
                            .replace(Regex("""\[\[ACTION:[^\]]*(?:\]\]|$)"""), "")
                            .trim()
                        if (cleanPartial.isNotBlank()) {
                            responseText = cleanPartial
                            if (autoSpeakNextReply) {
                                ttsManager.onLivePartialText(cleanPartial)
                            }
                        }
                    }
                )
                val rawFinal = result.fullMarkdownResponse.ifBlank { result.executiveSummary }
                val parsed = RabbitDeviceActionExecutor.executeGeminiActionTags(context, rawFinal)
                val finalAnswer = parsed.cleanedText.ifBlank {
                    parsed.executedActions.firstOrNull()?.localizedMessage(replyIsArabic) ?: rawFinal
                }
                val badge = when {
                    parsed.executedActions.size > 1 -> "Multi-Task (${parsed.executedActions.size}): " +
                        parsed.executedActions.mapNotNull { it.actionBadge.takeIf { b -> b.isNotBlank() } }.joinToString(" → ")
                    else -> parsed.executedActions.firstOrNull()?.actionBadge.orEmpty()
                }
                responseText = finalAnswer
                actionBadge = badge
                val banner = badge.takeIf { it.isNotBlank() }?.let { "⚡ $it\n\n" }.orEmpty()
                val storedText = (banner + finalAnswer).trim()
                wakeMessages.add(
                    RabbitChatMessage(
                        isUser = false,
                        text = storedText,
                        diagnosticResult = result.copy(
                            executiveSummary = finalAnswer,
                            fullMarkdownResponse = storedText
                        )
                    )
                )
                ChatPersistenceHelper.upsertChatSession(
                    context = context,
                    sessionId = wakeSessionId,
                    messages = wakeMessages.toList(),
                    userEmail = userEmail,
                    titlePrefix = "🎙️ "
                )
                if (autoSpeakNextReply) {
                    if (finalAnswer.isNotBlank()) {
                        ttsManager.finishLiveSpeechStream(finalAnswer)
                    } else {
                        ttsManager.cancelLiveSpeechStream()
                    }
                }
            } catch (e: TimeoutCancellationException) {
                ttsManager.cancelLiveSpeechStream()
                val partial = responseText.trim()
                val timeoutNote = if (replyIsArabic) {
                    "استغرق الرد وقتاً أطول من المعتاد. يُرجى المحاولة مجدداً."
                } else {
                    "Request timed out. Please try asking again."
                }
                responseText = if (partial.isNotBlank()) "$partial\n\n($timeoutNote)" else timeoutNote
                if (partial.isNotBlank()) {
                    wakeMessages.add(RabbitChatMessage(isUser = false, text = responseText))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ttsManager.cancelLiveSpeechStream()
                val partial = responseText.trim()
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Unable to connect right now."
                val errNote = if (replyIsArabic) "تعذر الاتصال: $msg" else "Error: $msg"
                responseText = if (partial.isNotBlank()) "$partial\n\n($errNote)" else errNote
                if (partial.isNotBlank()) {
                    wakeMessages.add(RabbitChatMessage(isUser = false, text = responseText))
                }
            } finally {
                isThinking = false
            }
        }
    }

    fun beginAutoVoiceCapture() {
        ttsManager.stop()
        voiceRecognizer.startListening(
            isArabic = isArabic,
            onFinalResult = { spoken ->
                queryText = spoken
                submitQuestion(spoken, speakReply = true)
            }
        )
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginAutoVoiceCapture()
        }
    }

    LaunchedEffect(Unit) {
        delay(40L)
        showBar = true
        wakeWaveNonce += 1
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasAudio) {
            beginAutoVoiceCapture()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(voiceError) {
        if (!voiceError.isNullOrBlank()) {
            if (responseText.isBlank() && !isThinking) {
                responseText = voiceError.orEmpty()
            }
            voiceRecognizer.clearError()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                ttsManager.stop()
                onDismiss()
            }
    ) {
        // App-native Water Wave pulse when waking or sending an assistant query
        WaterWaveSendAnimation(
            triggerNonce = wakeWaveNonce,
            modifier = Modifier.fillMaxSize()
        )

        // Bottom Siri/Bixby Floating Wakeup Capsule
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume touches on bar itself */ }
        ) {
            AnimatedVisibility(
                visible = showBar,
                enter = fadeIn() +
                    slideInVertically(
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetY = { it / 2 }
                    ) +
                    scaleIn(initialScale = 0.92f)
            ) {
                SiriBixbyAssistantBar(
                    queryText = queryText,
                    partialVoiceText = partialVoiceText,
                    responseText = responseText,
                    messages = wakeMessages.toList(),
                    isListening = isListening,
                    isThinking = isThinking,
                    isSpeaking = isSpeaking,
                    rmsLevel = rmsLevel,
                    isArabic = isArabic,
                    actionBadge = actionBadge,
                    autoSpeak = autoSpeakNextReply,
                    activeModelLabel = RabbitEnterpriseAiEngine.displayNameFor(preferredModel),
                    activeVoiceLabel = voiceProfile.displayName,
                    onToggleAutoSpeak = {
                        val next = !autoSpeakNextReply
                        autoSpeakNextReply = next
                        if (!next) ttsManager.stop()
                    },
                    onCycleVoice = {
                        val all = AiVoiceProfile.entries
                        val nextVoice = all[(all.indexOf(voiceProfile) + 1) % all.size]
                        voiceProfile = nextVoice
                        prefs.edit().putString("rabbit_ai_voice_profile", nextVoice.id).apply()
                        ttsManager.setVoiceProfile(nextVoice)
                    },
                    onToggleLanguage = {
                        val nextArabic = !isArabic
                        isArabic = nextArabic
                        prefs.edit().putBoolean("rabbit_is_arabic_pref", nextArabic).apply()
                        ttsManager.setLanguageArabic(nextArabic)
                        if (isListening) {
                            voiceRecognizer.cancelListening()
                            beginAutoVoiceCapture()
                        }
                    },
                    onQueryChange = { queryText = it },
                    onSubmitQuery = { submitQuestion(queryText, speakReply = autoSpeakNextReply) },
                    onToggleMic = {
                        if (isListening) {
                            voiceRecognizer.stopListening()
                        } else {
                            val hasAudio = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasAudio) {
                                beginAutoVoiceCapture()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    onToggleSpeak = {
                        if (isSpeaking) {
                            ttsManager.stop()
                        } else if (responseText.isNotBlank()) {
                            ttsManager.speak(responseText)
                        }
                    },
                    onOpenFullApp = {
                        ttsManager.stop()
                        onOpenFullApp(
                            queryText.takeIf { it.isNotBlank() },
                            if (wakeMessages.isNotEmpty()) wakeSessionId else null
                        )
                    },
                    onDismiss = {
                        ttsManager.stop()
                        onDismiss()
                    }
                )
            }
        }
    }
}
