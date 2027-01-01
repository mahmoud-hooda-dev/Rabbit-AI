package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.FirebaseEmailAuthHelper
import com.example.util.rememberLiquidHaptics
import kotlinx.coroutines.delay

/**
 * Frosted Liquid Glass "Verify Your Email" card shown after Create Account or unverified Log In.
 * Strictly blocks app entry until Firebase confirms currentUser.isEmailVerified == true.
 */
@Composable
fun EmailVerificationCard(
    email: String,
    isDark: Boolean,
    isArabic: Boolean,
    isChecking: Boolean,
    isResending: Boolean,
    errorMessage: String?,
    successMessage: String?,
    resendNonce: Int,
    onCheckVerified: () -> Unit,
    onResendEmail: () -> Unit,
    onEditDetails: () -> Unit
) {
    val haptics = rememberLiquidHaptics()
    var cooldownSeconds by remember(resendNonce) {
        mutableIntStateOf(FirebaseEmailAuthHelper.RESEND_COOLDOWN_SECONDS)
    }

    LaunchedEffect(resendNonce) {
        while (cooldownSeconds > 0) {
            delay(1_000L)
            cooldownSeconds -= 1
        }
    }

    val pulse = rememberInfiniteTransition(label = "EmailIconPulse")
    val iconScale by pulse.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "EmailIconScale"
    )

    val cardBg = if (isDark) Color(0xD4131314) else Color(0xDBE4E7EC)
    val cardBorder = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                ZynxCyanGlow.copy(alpha = if (isDark) 0.55f else 0.45f),
                ZynxVioletGlow.copy(alpha = if (isDark) 0.35f else 0.25f)
            )
        )
    }
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val accentGradient = remember {
        Brush.horizontalGradient(listOf(ZynxCyanGlow, ZynxElectricBlue, ZynxVioletGlow))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 14.dp else 10.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = ZynxCyanGlow.copy(alpha = 0.22f),
                spotColor = ZynxVioletGlow.copy(alpha = 0.28f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(cardBg)
            .border(1.1.dp, cardBorder, RoundedCornerShape(26.dp))
            .padding(22.dp)
            .testTag("email_verification_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            ZynxCyanGlow.copy(alpha = 0.26f),
                            ZynxVioletGlow.copy(alpha = 0.14f)
                        )
                    )
                )
                .border(1.dp, ZynxCyanGlow.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MarkEmailUnread,
                contentDescription = "Verify Your Email",
                tint = ZynxCyanGlow,
                modifier = Modifier.size(30.dp)
            )
        }

        Text(
            text = if (isArabic) "تحقق من بريدك الإلكتروني" else "Verify Your Email",
            color = textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )

        Text(
            text = if (isArabic) {
                "أرسلنا رابط التفعيل إلى بريدك الإلكتروني:"
            } else {
                "We sent a verification link to:"
            },
            color = textSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDark) Color(0xFF0A0A0B) else Color(0xFFF3F4F6))
                .border(1.dp, ZynxCyanGlow.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp)
                .testTag("email_verify_address_pill"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = email,
                color = ZynxCyanGlow,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = if (isArabic) {
                "افتح بريدك الوارد، وتحقق من مجلد الرسائل غير المرغوب فيها (Spam) في تطبيق Gmail، اضغط رابط التفعيل، ثم اضغط الزر أدناه للدخول."
            } else {
                "Open your inbox, click the verification link, then tap \"I've Verified\" below. And check the Spam Folder in your Gmail App."
            },
            color = textSecondary,
            fontSize = 11.5.sp,
            textAlign = TextAlign.Center
        )

        AnimatedVisibility(visible = !successMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x2210B981))
                    .border(1.dp, Color(0x6610B981), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("email_verify_success_banner")
            ) {
                Text(
                    text = successMessage.orEmpty(),
                    color = if (isDark) Color(0xFF6EE7B7) else Color(0xFF065F46),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x26EF4444))
                    .border(1.dp, Color(0x66EF4444), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("email_verify_error_banner")
            ) {
                Text(
                    text = errorMessage.orEmpty(),
                    color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Primary: "I've Verified"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentGradient)
                .clickable(enabled = !isChecking && !isResending) {
                    haptics.click()
                    onCheckVerified()
                }
                .testTag("email_verify_check_button"),
            contentAlignment = Alignment.Center
        ) {
            if (isChecking) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF000000),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isArabic) "جارٍ التحقق..." else "Checking Verification...",
                        color = Color(0xFF000000),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF000000),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isArabic) "تم التفعيل، متابعة" else "I've Verified",
                        color = Color(0xFF000000),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Secondary: "Resend Email" with 60s cooldown
        val canResend = cooldownSeconds == 0 && !isResending && !isChecking
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isDark) Color(0xFF1A1A1D) else Color(0xFFE5E7EB))
                .border(
                    width = 1.dp,
                    color = if (canResend) ZynxCyanGlow.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable(enabled = canResend) {
                    haptics.lightTick()
                    onResendEmail()
                }
                .testTag("email_verify_resend_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isResending) {
                CircularProgressIndicator(
                    color = ZynxCyanGlow,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = if (isArabic) "جارٍ إعادة الإرسال..." else "Sending...",
                    color = textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = if (canResend) ZynxCyanGlow else textSecondary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = when {
                        cooldownSeconds > 0 && isArabic -> "إعادة الإرسال بعد ${cooldownSeconds}ث"
                        cooldownSeconds > 0 -> "Resend Email (${cooldownSeconds}s)"
                        isArabic -> "إعادة إرسال رابط التفعيل"
                        else -> "Resend Email"
                    },
                    color = if (canResend) ZynxCyanGlow else textSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Tertiary: "Back / Edit Details"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !isChecking && !isResending) {
                    haptics.lightTick()
                    onEditDetails()
                }
                .testTag("email_verify_edit_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = if (isArabic) "تعديل البيانات" else "Edit Details",
                color = textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
