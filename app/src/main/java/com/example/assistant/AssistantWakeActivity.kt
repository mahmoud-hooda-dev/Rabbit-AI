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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.MainActivity
import com.example.data.ai.RabbitEnterpriseAiEngine
import com.example.ui.components.SideButtonEdgeWakeOverlay
import com.example.ui.components.SiriBixbyAssistantBar
import com.example.ui.theme.MyApplicationTheme
import androidx.compose.runtime.mutableStateListOf
import com.example.data.ai.ExecutiveDiagnosticResult
import com.example.ui.RabbitChatMessage
import com.example.util.AiVoiceProfile
import com.example.util.ChatPersistenceHelper
import com.example.util.GamingTtsManager
import com.example.util.RabbitDeviceActionExecutor
import com.example.util.SideButtonLocator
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
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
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

        setContent {
            MyApplicationTheme(darkTheme = true) {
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
        prefs.getString("custom_ai_model", RabbitEnterpriseAiEngine.MODEL_FLASH_38)
            ?: RabbitEnterpriseAiEngine.MODEL_FLASH_38
    }
    val userEmail = remember(prefs) { prefs.getString("google_email", "").orEmpty() }
    val userDisplayName = remember(prefs) {
        val isSigned = prefs.getBoolean("google_is_signed_in", false)
        val raw = prefs.getString("google_display_name", "") ?: ""
        if (isSigned && raw.isNotBlank() && !raw.equals("Guest", ignoreCase = true)) raw else ""
    }
    val voiceProfile = remember(prefs) {
        val id = prefs.getString("rabbit_ai_voice_profile", AiVoiceProfile.NOVA.id) ?: AiVoiceProfile.NOVA.id
        AiVoiceProfile.fromId(id)
    }
    val wakeSessionId = remember { UUID.randomUUID().toString() }
    val wakeMessages = remember { mutableStateListOf<RabbitChatMessage>() }

    val placement = remember(context) { SideButtonLocator.resolvePlacement(context) }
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
    var autoSpeakNextReply by remember { mutableStateOf(true) }

    fun submitQuestion(question: String, speakReply: Boolean) {
        val clean = question.trim()
        if (clean.isBlank() || isThinking) return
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
                responseText = if (replyIsArabic) {
                    "استغرق الرد وقتاً أطول من المعتاد. يُرجى المحاولة مجدداً."
                } else {
                    "Request timed out. Please try asking again."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ttsManager.cancelLiveSpeechStream()
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Unable to connect right now."
                responseText = if (replyIsArabic) "تعذر الاتصال: $msg" else "Error: $msg"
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
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x28040812),
                        Color(0x55040812),
                        Color(0xA603060E)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
    ) {
        // Side-Button Edge Light Lines radiating out from the recognized physical Side Button!
        SideButtonEdgeWakeOverlay(
            placement = placement,
            isActive = showBar,
            isListening = isListening,
            isThinking = isThinking,
            rmsLevel = rmsLevel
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
                    isListening = isListening,
                    isThinking = isThinking,
                    isSpeaking = isSpeaking,
                    rmsLevel = rmsLevel,
                    isArabic = isArabic,
                    actionBadge = actionBadge,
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
                        onOpenFullApp(
                            queryText.takeIf { it.isNotBlank() },
                            if (wakeMessages.isNotEmpty()) wakeSessionId else null
                        )
                    },
                    onDismiss = onDismiss
                )
            }
        }
    }
}
