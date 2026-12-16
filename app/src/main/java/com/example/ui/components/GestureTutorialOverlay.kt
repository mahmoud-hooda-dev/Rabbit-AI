package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwipeRight
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.util.rememberLiquidHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * First-launch Gesture Tutorial Overlay:
 * - Teaches user how to open the side menu drawer via edge swipe gesture.
 * - Features Mac-dock-style spring pop-out animation and crystal-clear liquid glass styling.
 */
@Composable
fun GestureTutorialOverlay(
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val haptics = rememberLiquidHaptics()
    val density = LocalDensity.current

    val scaleAnim = remember { Animatable(0.7f) }
    val alphaAnim = remember { Animatable(0f) }
    val swipeOffset = remember { Animatable(-40f) }

    LaunchedEffect(Unit) {
        haptics.successRipple()
        launch {
            alphaAnim.animateTo(1f, tween(240))
        }
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        while (true) {
            swipeOffset.animateTo(30f, tween(700))
            swipeOffset.animateTo(-40f, tween(700))
            delay(300)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f * alphaAnim.value))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            RealLiquidGlassSurface(
                isDark = isDark,
                shape = RoundedCornerShape(28.dp),
                isHighlighted = true,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp)
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                    }
                    .testTag("gesture_tutorial_overlay")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Animated Gesture Icon / Swipe Illustration
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF38BDF8).copy(alpha = 0.30f), Color(0xFF2563EB).copy(alpha = 0.12f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwipeRight,
                            contentDescription = null,
                            tint = Color(0xFF00F0FF),
                            modifier = Modifier
                                .size(36.dp)
                                .graphicsLayer { translationX = swipeOffset.value }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = if (isArabic) "دليل إيماءات القائمة" else "Menu Gesture Guide",
                        color = if (isDark) Color(0xFFF1F3F4) else Color(0xFF1F1F1F),
                        fontFamily = OrbitronFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isArabic) 
                            "يمكنك فتح قائمة رابيت AI في أي وقت عبر سحب الشاشة من الحافة اليسرى أو اليمنى بسلاسة."
                        else 
                            "Open the Rabbit AI menu instantly at any time by smoothly swiping from the left or right edge of your screen.",
                        color = if (isDark) Color(0xFF9AA0A6) else Color(0xFF5F6368),
                        fontSize = 13.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            haptics.click()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2563EB)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dismiss_tutorial_button")
                    ) {
                        Text(
                            text = if (isArabic) "فهمت، ابدأ الاستخدام" else "Got it, Let's Go",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
