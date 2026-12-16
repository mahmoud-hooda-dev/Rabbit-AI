package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.RabbitChatMessage
import com.example.ui.theme.LightTextMuted
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.sin

/**
 * Simple, normal Siri / Bixby style floating wake-up bar and compact answer bubble.
 * Opens smoothly in a floating capsule animation, auto-records audio, displays live transcript,
 * and shows complete streamed AI responses cleanly right above the pill.
 */
@Composable
fun SiriBixbyAssistantBar(
    queryText: String,
    partialVoiceText: String,
    responseText: String,
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    rmsLevel: Float,
    isArabic: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleSpeak: () -> Unit,
    onOpenFullApp: () -> Unit,
    onDismiss: () -> Unit,
    actionBadge: String = "",
    messages: List<RabbitChatMessage> = emptyList(),
    autoSpeak: Boolean = true,
    activeModelLabel: String = "Rabbit AI",
    activeVoiceLabel: String = "Aoede",
    onToggleAutoSpeak: (() -> Unit)? = null,
    onCycleVoice: (() -> Unit)? = null,
    onToggleLanguage: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val textMuted = if (isDark) TextMuted else LightTextMuted

    var showKeyboardInput by remember { mutableStateOf(false) }
    var showPopupSettings by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val chatScrollState = rememberScrollState()

    val infiniteTransition = rememberInfiniteTransition(label = "siriBixbyBarGlow")
    val orbPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "siriOrbPhase"
    )

    val userBubbles = messages.count { it.isUser }
    val aiBubbles = messages.count { !it.isUser }
    val chatProgressFraction = when {
        isThinking && responseText.isBlank() -> 0.38f
        isThinking && responseText.isNotBlank() -> 0.72f
        aiBubbles > 0 || responseText.isNotBlank() -> 1.0f
        isListening -> 0.18f
        else -> 0.0f
    }

    LaunchedEffect(messages.size, responseText.length, isThinking) {
        if (chatScrollState.maxValue > 0) {
            chatScrollState.animateScrollTo(chatScrollState.maxValue)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .background(Color.Transparent)
            .statusBarsPadding()
            .displayCutoutPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 100% Transparent Floating Chat Bubbles (Only User & AI bubbles visible, zero outer card box)
        AnimatedVisibility(
            visible = messages.isNotEmpty() || isThinking || responseText.isNotBlank(),
            enter = fadeIn(tween(200)) + expandVertically(expandFrom = Alignment.Bottom) + scaleIn(initialScale = 0.96f),
            exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .background(Color.Transparent)
                    .verticalScroll(chatScrollState)
                    .padding(bottom = 10.dp)
                    .testTag("siri_bixby_transparent_chat"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                messages.forEach { msg ->
                    if (msg.isUser) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 310.dp)
                                    .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                                    .background(
                                        if (isDark) Color(0xDC1F242B) else Color(0xEEFFFFFF)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("popup_user_bubble")
                            ) {
                                Text(
                                    text = msg.text,
                                    color = textPrimary,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    } else {
                        PopupAiMessageBubble(
                            text = msg.text,
                            actionBadge = "",
                            isThinking = false,
                            isSpeaking = isSpeaking,
                            isArabic = isArabic,
                            isDark = isDark,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            onToggleSpeak = onToggleSpeak,
                            onOpenFullApp = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                onOpenFullApp()
                            }
                        )
                    }
                }

                // Live streaming / active turn bubble before committed to wakeMessages
                val isCurrentReplyAlreadyCommitted = !isThinking &&
                    messages.lastOrNull()?.isUser == false &&
                    responseText.isNotBlank()
                if (isThinking || (responseText.isNotBlank() && !isCurrentReplyAlreadyCommitted)) {
                    PopupAiMessageBubble(
                        text = responseText,
                        actionBadge = actionBadge,
                        isThinking = isThinking,
                        isSpeaking = isSpeaking,
                        isArabic = isArabic,
                        isDark = isDark,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onToggleSpeak = onToggleSpeak,
                        onOpenFullApp = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            onOpenFullApp()
                        }
                    )
                }
            }
        }

        // Inline Pop-up Settings Panel with Chat Progress option
        AnimatedVisibility(
            visible = showPopupSettings,
            enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            RealLiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("popup_settings_panel"),
                isDark = isDark,
                shape = RoundedCornerShape(22.dp),
                blurRadiusPx = 64f
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "إعدادات النافذة المنبثقة" else "Pop-up Settings",
                            color = textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activeModelLabel,
                            color = if (isDark) Color(0xFF10D876) else Color(0xFF0D9458),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Chat Progress Option / Live Indicator Line
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDark) Color(0x5522252A) else Color(0x88FFFFFF))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("popup_chat_progress_row"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val statusText = when {
                            isThinking && responseText.isNotBlank() ->
                                if (isArabic) "جاري البث المباشر..." else "Streaming reply..."
                            isThinking ->
                                if (isArabic) "جاري التفكير..." else "Thinking..."
                            aiBubbles > 0 || responseText.isNotBlank() ->
                                if (isArabic) "مكتمل" else "Completed"
                            isListening ->
                                if (isArabic) "يستمع..." else "Listening..."
                            else ->
                                if (isArabic) "جاهز" else "Ready"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) {
                                    "تقدم المحادثة • $userBubbles سؤال / $aiBubbles رد"
                                } else {
                                    "Chat Progress • $userBubbles prompt / $aiBubbles reply"
                                },
                                color = textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$statusText (${(chatProgressFraction * 100).toInt()}%)",
                                color = Color(0xFF10D876),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { chatProgressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape),
                            color = Color(0xFF10D876),
                            trackColor = textMuted.copy(alpha = 0.25f)
                        )
                    }

                    if (onToggleAutoSpeak != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) Color(0x4022252A) else Color(0x70FFFFFF))
                                .clickable { onToggleAutoSpeak() }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("popup_autospeak_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "نطق الردود تلقائياً" else "Auto-Speak AI Replies",
                                color = textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (autoSpeak) (if (isArabic) "مفعل" else "ON") else (if (isArabic) "متوقف" else "OFF"),
                                color = if (autoSpeak) Color(0xFF10D876) else textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (onCycleVoice != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) Color(0x4022252A) else Color(0x70FFFFFF))
                                .clickable { onCycleVoice() }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("popup_voice_cycle_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "صوت Gemini العصبي" else "Gemini Neural Voice",
                                color = textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = activeVoiceLabel,
                                color = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (onToggleLanguage != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDark) Color(0x4022252A) else Color(0x70FFFFFF))
                                .clickable { onToggleLanguage() }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("wake_bar_lang_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "لغة المساعد" else "Assistant Language",
                                color = textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (isArabic) "العربية" else "English",
                                color = if (isDark) Color(0xFF10D876) else Color(0xFF0D9458),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Sleek Liquid Glass Floating Assistant Pill (matches in-app Ask Bar)
        val orbScale by animateFloatAsState(
            targetValue = if (isListening) (1.0f + rmsLevel.coerceIn(0f, 1f) * 0.16f) else 1.0f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
            label = "siriOrbScale"
        )

        RealLiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("siri_bixby_floating_bar"),
            isDark = isDark,
            shape = RoundedCornerShape(24.dp),
            isHighlighted = isListening,
            blurRadiusPx = 92f
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            // Left: Compact Gradient Rabbit Orb Emblem (tap to toggle voice)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .scale(orbScale)
                    .clip(CircleShape)
                    .clickable { onToggleMic() },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(36.dp)) {
                    val pulse = 0.78f + 0.22f * sin(orbPhase)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF10D876).copy(alpha = (if (isListening) 0.42f else 0.18f) * pulse),
                                Color(0xFFA855F7).copy(alpha = (if (isListening) 0.24f else 0.10f) * pulse),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension * 0.55f
                        )
                    )
                }
                RabbitBrandLogo(
                    size = 20.dp,
                    framed = false,
                    animateGlow = isListening || isThinking
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Center: Live Listening Transcript or Direct Single-Line Text Input
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = isListening && !showKeyboardInput) {
                        showKeyboardInput = true
                        runCatching { focusRequester.requestFocus() }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                if (isListening && !showKeyboardInput) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val liveLabel = partialVoiceText.ifBlank {
                            if (isArabic) "تحدث الآن، أستمع إليك..." else "Listening..."
                        }
                        Text(
                            text = liveLabel,
                            color = if (partialVoiceText.isNotBlank()) textPrimary else if (isDark) Color(0xFF10D876) else Color(0xFF0D9458),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        SiriMiniWave(rmsLevel = rmsLevel, phase = orbPhase)
                    }
                } else {
                    BasicTextField(
                        value = queryText,
                        onValueChange = {
                            showKeyboardInput = true
                            onQueryChange(it)
                        },
                        textStyle = TextStyle(
                            color = textPrimary,
                            fontSize = 14.5.sp,
                            lineHeight = 20.sp
                        ),
                        cursorBrush = SolidColor(if (isDark) Color(0xFF10D876) else Color(0xFF0D9458)),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (queryText.isNotBlank()) {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                onSubmitQuery()
                            }
                        }),
                        maxLines = 3,
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (queryText.isEmpty()) {
                                    Text(
                                        text = if (isArabic) "اسأل Rabbit AI..." else "Ask Rabbit AI...",
                                        color = textMuted,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("wake_bar_text_input")
                    )
                }
            }

            // Right Controls: Clean Mic + Send ('↑') + Pop-up Settings + Close
            IconButton(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    showKeyboardInput = false
                    onToggleMic()
                },
                modifier = Modifier.testTag("wake_bar_mic_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isListening) Color(0x28EF4444) else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (isListening) "Stop listening" else "Start voice",
                        tint = if (isListening) Color(0xFFEF4444) else textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            if (queryText.isNotBlank()) {
                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onSubmitQuery()
                    },
                    modifier = Modifier.testTag("wake_bar_send_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFFF1F3F4) else Color(0xFF131314)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Send",
                            tint = if (isDark) Color(0xFF131314) else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = { showPopupSettings = !showPopupSettings },
                modifier = Modifier.testTag("wake_bar_settings_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (showPopupSettings) Color(0x2410D876) else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Pop-up Settings",
                        tint = if (showPopupSettings) Color(0xFF10D876) else textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onDismiss()
                },
                modifier = Modifier.testTag("wake_bar_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss assistant",
                    tint = textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            }
        }
    }
}

@Composable
private fun PopupAiMessageBubble(
    text: String,
    actionBadge: String,
    isThinking: Boolean,
    isSpeaking: Boolean,
    isArabic: Boolean,
    isDark: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onToggleSpeak: () -> Unit,
    onOpenFullApp: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp))
                .background(
                    if (isDark) Color(0xDB13161B) else Color(0xEFF5F7FA)
                )
                .padding(horizontal = 12.dp, vertical = 9.dp)
                .testTag("popup_ai_bubble"),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RabbitBrandLogo(size = 18.dp, framed = false, animateGlow = isThinking)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isThinking && text.isBlank()) {
                            if (isArabic) "جاري التفكير..." else "Rabbit AI..."
                        } else {
                            "Rabbit AI"
                        },
                        color = textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (text.isNotBlank()) {
                        IconButton(
                            onClick = onToggleSpeak,
                            modifier = Modifier.testTag("wake_bar_speak_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop Voice" else "Read Answer",
                                tint = if (isSpeaking) Color(0xFFEF4444) else if (isDark) Color(0xFF10D876) else Color(0xFF0D9458),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenFullApp,
                        modifier = Modifier.testTag("wake_bar_open_app_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open Full App",
                            tint = textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (actionBadge.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x2210D876))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("wake_bar_action_badge")
                ) {
                    Text(
                        text = "⚡ $actionBadge",
                        color = if (isDark) Color(0xFF10D876) else Color(0xFF0D9458),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (isThinking && text.isBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF10D876)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isArabic) "تجهيز الإجابة..." else "Getting your answer...",
                        color = textSecondary,
                        fontSize = 13.sp
                    )
                }
            } else {
                Text(
                    text = text,
                    color = textPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.5.sp
                )
            }
        }
    }
}

@Composable
private fun SiriMiniWave(
    rmsLevel: Float,
    phase: Float
) {
    val colors = listOf(Color(0xFF00F0FF), Color(0xFF818CF8), Color(0xFFA855F7), Color(0xFFEC4899))
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0..3) {
            val wave = ((sin(phase * 2.2f + i * 1.15f) + 1f) * 0.5f)
            val heightDp = (6f + (10f + 12f * rmsLevel.coerceIn(0f, 1f)) * wave).dp
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(heightDp)
                    .clip(CircleShape)
                    .background(colors[i])
            )
        }
    }
}
