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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onToggleLanguage: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showKeyboardInput by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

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

    val barBorderBrush = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF00F0FF),
            Color(0xFF6366F1),
            Color(0xFFA855F7),
            Color(0xFFEC4899),
            Color(0xFF10D876)
        )
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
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
        // Compact Siri/Bixby Answer Sheet above the bar when AI responds or thinks
        AnimatedVisibility(
            visible = isThinking || responseText.isNotBlank(),
            enter = fadeIn(tween(200)) + expandVertically(expandFrom = Alignment.Bottom) + scaleIn(initialScale = 0.95f),
            exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xE80A101D))
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(Color(0x7000F0FF), Color(0x50A855F7), Color(0x50EC4899))
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("siri_bixby_response_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RabbitBrandLogo(size = 20.dp, framed = false, animateGlow = isThinking)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isThinking && responseText.isBlank()) {
                                    if (isArabic) "جاري التفكير..." else "Rabbit AI..."
                                } else {
                                    "Rabbit AI"
                                },
                                color = Color(0xFFF8FAFC),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (responseText.isNotBlank()) {
                                IconButton(
                                    onClick = onToggleSpeak,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("wake_bar_speak_button")
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (isSpeaking) "Stop Voice" else "Read Answer",
                                        tint = if (isSpeaking) Color(0xFFEF4444) else Color(0xFF38BDF8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onOpenFullApp,
                                modifier = Modifier
                                    .size(36.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("wake_bar_open_app_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open Full App",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (actionBadge.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x2600F0FF))
                                .border(1.dp, Color(0x5500F0FF), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("wake_bar_action_badge")
                        ) {
                            Text(
                                text = "⚡ $actionBadge",
                                color = Color(0xFF7DD3FC),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (isThinking && responseText.isBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF00F0FF)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isArabic) "تجهيز الإجابة الكاملة..." else "Getting your full answer...",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.5.sp
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = responseText,
                                color = Color(0xFFF1F5F9),
                                fontSize = 14.5.sp,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }
            }
        }

        // Normal, Simple Siri / Bixby Style Floating Assistant Pill
        val orbScale by animateFloatAsState(
            targetValue = if (isListening) (1.0f + rmsLevel.coerceIn(0f, 1f) * 0.22f) else 1.0f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
            label = "siriOrbScale"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xEE111A2E), Color(0xF5080D1A))
                    )
                )
                .border(
                    width = if (isListening) 1.6.dp else 1.2.dp,
                    brush = barBorderBrush,
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("siri_bixby_floating_bar"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Siri/Bixby Glowing Orb Emblem
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .scale(orbScale)
                    .clip(CircleShape)
                    .clickable { onToggleMic() },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    val pulse = 0.78f + 0.22f * sin(orbPhase)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF00F0FF).copy(alpha = (if (isListening) 0.45f else 0.24f) * pulse),
                                Color(0xFFA855F7).copy(alpha = (if (isListening) 0.28f else 0.14f) * pulse),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension * 0.55f
                        )
                    )
                }
                RabbitBrandLogo(
                    size = 26.dp,
                    framed = false,
                    animateGlow = isListening || isThinking
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Center: Live Listening Status / Spoken Transcript or Simple Text Input
            Box(
                modifier = Modifier.weight(1f),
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
                            color = if (partialVoiceText.isNotBlank()) Color.White else Color(0xFF7DD3FC),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // Subtle compact audio wave dots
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
                            color = Color.White,
                            fontSize = 14.5.sp,
                            lineHeight = 20.sp
                        ),
                        cursorBrush = SolidColor(Color(0xFF00F0FF)),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (queryText.isNotBlank()) onSubmitQuery()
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
                                        text = if (isArabic) "اسأل رابيت أي شيء..." else "Ask Rabbit AI anything...",
                                        color = Color(0xFF94A3B8),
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

            // Right Controls: EN/AR Toggle + Mic + Send (Transparent background) + Close
            if (onToggleLanguage != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x1E38BDF8))
                        .border(1.dp, Color(0x4038BDF8), RoundedCornerShape(10.dp))
                        .clickable { onToggleLanguage() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("wake_bar_lang_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isArabic) "عربي" else "EN",
                        color = Color(0xFF7DD3FC),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            IconButton(
                onClick = {
                    showKeyboardInput = false
                    onToggleMic()
                },
                modifier = Modifier
                    .size(48.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(if (isListening) Color(0x30EF4444) else Color.Transparent)
                    .testTag("wake_bar_mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (isListening) "Stop listening" else "Start voice",
                    tint = if (isListening) Color(0xFFEF4444) else Color(0xFF38BDF8),
                    modifier = Modifier.size(20.dp)
                )
            }

            if (queryText.isNotBlank()) {
                IconButton(
                    onClick = onSubmitQuery,
                    modifier = Modifier
                        .size(48.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.Transparent)
                        .testTag("wake_bar_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Send",
                        tint = Color(0xFF00F0FF),
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else if (!showKeyboardInput && !isListening) {
                IconButton(
                    onClick = {
                        showKeyboardInput = true
                        runCatching { focusRequester.requestFocus() }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = "Type question",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("wake_bar_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss assistant",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(18.dp)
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
