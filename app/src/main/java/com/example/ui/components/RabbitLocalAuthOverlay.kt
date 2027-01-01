package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LightTextMuted
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.EmailAuthStartOutcome
import com.example.util.EmailResendOutcome
import com.example.util.EmailVerifyCheckOutcome
import com.example.util.FirebaseEmailAuthHelper
import com.example.util.LocalAccountAuthManager
import com.example.util.LocalAuthResult
import com.example.util.LocalUserAccount
import com.example.util.SavedLoginEntry
import com.example.util.rememberLiquidHaptics

private sealed interface AuthOverlayStep {
    data object Form : AuthOverlayStep
    data class EmailVerification(
        val email: String,
        val displayName: String,
        val username: String,
        val password: String
    ) : AuthOverlayStep
    data class Suspended(val username: String) : AuthOverlayStep
}

/**
 * Glowing cyan-to-purple Verified Owner badge used in the drawer, profile card, and saved switcher.
 */
@Composable
fun VerifiedOwnerBadge(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val brush = remember {
        Brush.horizontalGradient(
            colors = listOf(ZynxCyanGlow, ZynxElectricBlue, ZynxVioletGlow)
        )
    }
    Row(
        modifier = modifier
            .shadow(
                elevation = if (compact) 4.dp else 8.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = ZynxCyanGlow.copy(alpha = 0.55f),
                spotColor = ZynxVioletGlow.copy(alpha = 0.55f)
            )
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        ZynxCyanGlow.copy(alpha = 0.22f),
                        ZynxVioletGlow.copy(alpha = 0.24f)
                    )
                )
            )
            .border(1.dp, brush, RoundedCornerShape(999.dp))
            .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 2.dp else 3.dp)
            .testTag("verified_owner_badge"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Verified,
            contentDescription = "Verified Owner",
            tint = ZynxCyanGlow,
            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
        )
        Text(
            text = if (compact) "Owner" else "Verified Owner",
            color = Color.White,
            fontSize = if (compact) 9.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Full-screen frosted Liquid Glass Create Account / Log In & Switch Account overlay.
 * - Real Firebase Email & Password authentication + mandatory inbox email verification.
 * - Create Account requires Display Name, real Email Address, unique @username, and Password (>= 6 chars).
 * - Log In accepts Email Address OR linked @username + Password (preserving @hooda Owner & @1234 ban).
 * - Pure #000000 OLED black background in Dark Mode with zero blue tint.
 * - Instagram-style "Saved" account cards ONLY for accounts previously logged in and saved.
 * - Preserves all existing app font sizes and text weights.
 */
@Composable
fun RabbitLocalAuthOverlay(
    isDark: Boolean,
    isArabic: Boolean,
    savedLogins: List<SavedLoginEntry>,
    showCloseButton: Boolean,
    onValidateNewAccount: (
        displayName: String,
        email: String,
        username: String,
        password: String
    ) -> LocalAuthResult?,
    onFindEmailForUsername: (username: String) -> String?,
    onCompleteVerifiedFirebaseLogin: (
        email: String,
        preferredUsername: String,
        displayName: String,
        password: String
    ) -> LocalAuthResult,
    onOwnerLogin: (password: String, displayName: String) -> LocalAuthResult,
    onLoginWithSaved: (username: String) -> LocalAuthResult,
    onRemoveSaved: (username: String) -> Unit,
    onClose: () -> Unit = {}
) {
    val haptics = rememberLiquidHaptics()

    var isCreateMode by remember { mutableStateOf(savedLogins.isEmpty()) }
    var displayNameInput by remember { mutableStateOf("") }
    var loginDisplayNameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var usernameInput by remember { mutableStateOf("") }
    var loginIdentifierInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var formError by remember { mutableStateOf<String?>(null) }
    var authStep by remember { mutableStateOf<AuthOverlayStep>(AuthOverlayStep.Form) }

    var isSubmitting by remember { mutableStateOf(false) }
    var isCheckingVerified by remember { mutableStateOf(false) }
    var isResendingEmail by remember { mutableStateOf(false) }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var verifySuccess by remember { mutableStateOf<String?>(null) }
    var resendNonce by remember { mutableIntStateOf(0) }

    val bgColor = if (isDark) Color(0xFF000000) else Color(0xFFD2D6DE)
    val cardBg = if (isDark) Color(0xD4131314) else Color(0xDBE4E7EC)
    val cardBorder = if (isDark) Color(0x22FFFFFF) else Color(0x1F131314)
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val textMuted = if (isDark) TextMuted else LightTextMuted
    val accentGradient = remember {
        Brush.horizontalGradient(listOf(ZynxCyanGlow, ZynxElectricBlue, ZynxVioletGlow))
    }

    val handleFinalResult: (LocalAuthResult, Boolean) -> Unit = { result, fromVerify ->
        when (result) {
            is LocalAuthResult.Success -> {
                formError = null
                verifyError = null
                verifySuccess = null
                isSubmitting = false
                isCheckingVerified = false
                haptics.messageDelivered()
            }
            is LocalAuthResult.Suspended -> {
                formError = null
                verifyError = null
                verifySuccess = null
                isSubmitting = false
                isCheckingVerified = false
                authStep = AuthOverlayStep.Suspended(result.username)
                haptics.click()
            }
            is LocalAuthResult.Error -> {
                val msg = if (isArabic) result.messageAr else result.messageEn
                if (fromVerify) verifyError = msg else formError = msg
                isSubmitting = false
                isCheckingVerified = false
                haptics.click()
            }
        }
    }

    val submitCreateAccount: () -> Unit = {
        val cleanUser = LocalAccountAuthManager.normalizeUsername(usernameInput)
        if (LocalAccountAuthManager.isBannedUsername(cleanUser)) {
            formError = null
            authStep = AuthOverlayStep.Suspended(cleanUser)
            haptics.click()
        } else {
            val validationError = onValidateNewAccount(
                displayNameInput,
                emailInput,
                usernameInput,
                passwordInput
            )
            if (validationError != null) {
                handleFinalResult(validationError, false)
            } else {
                val cleanEmail = FirebaseEmailAuthHelper.normalizeEmail(emailInput)
                val cleanName = displayNameInput.trim()
                isSubmitting = true
                formError = null
                FirebaseEmailAuthHelper.createAccountAndSendVerification(
                    email = cleanEmail,
                    password = passwordInput,
                    displayName = cleanName
                ) { outcome ->
                    isSubmitting = false
                    when (outcome) {
                        is EmailAuthStartOutcome.VerificationEmailSent -> {
                            verifyError = null
                            verifySuccess = null
                            resendNonce += 1
                            authStep = AuthOverlayStep.EmailVerification(
                                email = outcome.email,
                                displayName = cleanName,
                                username = cleanUser,
                                password = passwordInput
                            )
                            haptics.successRipple()
                        }
                        is EmailAuthStartOutcome.AlreadyVerified -> {
                            val result = onCompleteVerifiedFirebaseLogin(
                                outcome.email,
                                cleanUser,
                                cleanName,
                                passwordInput
                            )
                            handleFinalResult(result, false)
                        }
                        is EmailAuthStartOutcome.Error -> {
                            formError = if (isArabic) outcome.messageAr else outcome.messageEn
                            haptics.click()
                        }
                    }
                }
            }
        }
    }

    val submitLogin: () -> Unit = {
        val rawId = loginIdentifierInput.trim()
        val normUser = LocalAccountAuthManager.normalizeUsername(rawId)
        when {
            LocalAccountAuthManager.isBannedUsername(normUser) -> {
                formError = null
                authStep = AuthOverlayStep.Suspended(normUser)
                haptics.click()
            }
            LocalAccountAuthManager.isReservedOwnerUsername(normUser) -> {
                handleFinalResult(onOwnerLogin(passwordInput, loginDisplayNameInput.trim()), false)
            }
            rawId.isBlank() -> {
                formError = if (isArabic) {
                    "أدخل بريدك الإلكتروني أو اسم المستخدم."
                } else {
                    "Enter your email address or linked @username."
                }
                haptics.click()
            }
            passwordInput.isBlank() -> {
                formError = if (isArabic) "أدخل كلمة المرور." else "Please enter your password."
                haptics.click()
            }
            else -> {
                val resolvedEmail = if (FirebaseEmailAuthHelper.looksLikeEmail(rawId)) {
                    FirebaseEmailAuthHelper.normalizeEmail(rawId)
                } else {
                    onFindEmailForUsername(normUser)
                }
                if (resolvedEmail.isNullOrBlank()) {
                    formError = if (isArabic) {
                        "لا يوجد بريد إلكتروني مرتبط بـ @$normUser على هذا الجهاز. سجّل الدخول ببريدك الإلكتروني."
                    } else {
                        "No email linked to @$normUser on this device. Sign in with your Email Address."
                    }
                    haptics.click()
                } else {
                    isSubmitting = true
                    formError = null
                    FirebaseEmailAuthHelper.signInWithEmail(
                        email = resolvedEmail,
                        password = passwordInput
                    ) { outcome ->
                        isSubmitting = false
                        when (outcome) {
                            is EmailAuthStartOutcome.AlreadyVerified -> {
                                val resolvedDisplayName = loginDisplayNameInput.trim().ifBlank { outcome.displayName }
                                val result = onCompleteVerifiedFirebaseLogin(
                                    outcome.email,
                                    if (FirebaseEmailAuthHelper.looksLikeEmail(rawId)) "" else normUser,
                                    resolvedDisplayName,
                                    passwordInput
                                )
                                handleFinalResult(result, false)
                            }
                            is EmailAuthStartOutcome.VerificationEmailSent -> {
                                verifyError = if (isArabic) {
                                    "لم يتم تفعيل هذا البريد الإلكتروني بعد. تحقق من بريدك الوارد وتحقق من مجلد الرسائل غير المرغوب فيها (Spam) في تطبيق Gmail لإكمال الدخول."
                                } else {
                                    "This email is not verified yet. Click the link in your inbox (or tap Resend Email) to continue. And check the Spam Folder in your Gmail App."
                                }
                                verifySuccess = null
                                authStep = AuthOverlayStep.EmailVerification(
                                    email = outcome.email,
                                    displayName = loginDisplayNameInput.trim(),
                                    username = if (FirebaseEmailAuthHelper.looksLikeEmail(rawId)) "" else normUser,
                                    password = passwordInput
                                )
                                haptics.click()
                            }
                            is EmailAuthStartOutcome.Error -> {
                                formError = if (isArabic) outcome.messageAr else outcome.messageEn
                                haptics.click()
                            }
                        }
                    }
                }
            }
        }
    }

    val submitForm: () -> Unit = {
        if (isCreateMode) submitCreateAccount() else submitLogin()
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = textPrimary,
        unfocusedTextColor = textPrimary,
        focusedBorderColor = ZynxCyanGlow,
        unfocusedBorderColor = cardBorder,
        focusedLabelColor = ZynxCyanGlow,
        unfocusedLabelColor = textSecondary,
        cursorColor = ZynxCyanGlow
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("rabbit_local_auth_overlay"),
        contentAlignment = Alignment.Center
    ) {
        if (showCloseButton) {
            IconButton(
                onClick = {
                    haptics.lightTick()
                    onClose()
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .testTag("auth_overlay_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RabbitBrandLogo(size = 56.dp, framed = false, animateGlow = false)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "RABBIT AI",
                color = textPrimary,
                fontFamily = OrbitronFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when (authStep) {
                    is AuthOverlayStep.EmailVerification ->
                        if (isArabic) "تفعيل البريد الإلكتروني" else "Email Verification Required"
                    is AuthOverlayStep.Suspended ->
                        if (isArabic) "تم إيقاف الوصول" else "Access Blocked"
                    AuthOverlayStep.Form ->
                        if (isCreateMode) {
                            if (isArabic) "أنشئ حسابك ببريدك الإلكتروني" else "Create your verified account"
                        } else {
                            if (isArabic) "سجّل الدخول بالبريد أو @username" else "Sign in with Email or @username"
                        }
                },
                color = textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(20.dp))

            AnimatedContent(
                targetState = authStep,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.93f, animationSpec = spring(dampingRatio = 0.78f)))
                        .togetherWith(fadeOut(tween(180)) + scaleOut(targetScale = 0.95f))
                },
                label = "AuthStepTransition"
            ) { step ->
                when (step) {
                    is AuthOverlayStep.Suspended -> {
                        SuspendedAccountCard(
                            username = step.username,
                            isDark = isDark,
                            isArabic = isArabic,
                            onTryAnother = {
                                haptics.click()
                                authStep = AuthOverlayStep.Form
                                usernameInput = ""
                                loginIdentifierInput = ""
                                passwordInput = ""
                                formError = null
                            }
                        )
                    }

                    is AuthOverlayStep.EmailVerification -> {
                        EmailVerificationCard(
                            email = step.email,
                            isDark = isDark,
                            isArabic = isArabic,
                            isChecking = isCheckingVerified,
                            isResending = isResendingEmail,
                            errorMessage = verifyError,
                            successMessage = verifySuccess,
                            resendNonce = resendNonce,
                            onCheckVerified = {
                                isCheckingVerified = true
                                verifyError = null
                                verifySuccess = null
                                FirebaseEmailAuthHelper.checkCurrentUserVerified { outcome ->
                                    isCheckingVerified = false
                                    when (outcome) {
                                        is EmailVerifyCheckOutcome.Verified -> {
                                            val result = onCompleteVerifiedFirebaseLogin(
                                                outcome.email.ifBlank { step.email },
                                                step.username,
                                                step.displayName.ifBlank { outcome.displayName },
                                                step.password
                                            )
                                            handleFinalResult(result, true)
                                        }
                                        is EmailVerifyCheckOutcome.NotVerifiedYet -> {
                                            verifyError = if (isArabic) outcome.messageAr else outcome.messageEn
                                            haptics.click()
                                        }
                                        is EmailVerifyCheckOutcome.Error -> {
                                            verifyError = if (isArabic) outcome.messageAr else outcome.messageEn
                                            haptics.click()
                                        }
                                    }
                                }
                            },
                            onResendEmail = {
                                isResendingEmail = true
                                verifyError = null
                                verifySuccess = null
                                FirebaseEmailAuthHelper.resendVerificationEmail { outcome ->
                                    isResendingEmail = false
                                    when (outcome) {
                                        EmailResendOutcome.Sent -> {
                                            resendNonce += 1
                                            verifySuccess = if (isArabic) {
                                                "تم إرسال رابط تفعيل جديد إلى بريدك الإلكتروني. وتحقق من مجلد الرسائل غير المرغوب فيها (Spam) في تطبيق Gmail."
                                            } else {
                                                "Verification email sent! And check the Spam Folder in your Gmail App."
                                            }
                                            haptics.successRipple()
                                        }
                                        is EmailResendOutcome.Error -> {
                                            verifyError = if (isArabic) outcome.messageAr else outcome.messageEn
                                            haptics.click()
                                        }
                                    }
                                }
                            },
                            onEditDetails = {
                                FirebaseEmailAuthHelper.signOutFirebaseSession()
                                verifyError = null
                                verifySuccess = null
                                isCheckingVerified = false
                                isResendingEmail = false
                                authStep = AuthOverlayStep.Form
                            }
                        )
                    }

                    AuthOverlayStep.Form -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Instagram-style Saved Logins (ONLY accounts that actually logged in and saved!)
                            if (savedLogins.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(cardBg)
                                        .border(1.dp, cardBorder, RoundedCornerShape(22.dp))
                                        .padding(14.dp)
                                        .testTag("saved_logins_section"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "الحسابات المحفوظة" else "Saved Accounts",
                                        color = textMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )

                                    savedLogins.forEach { entry ->
                                        SavedLoginRowCard(
                                            entry = entry,
                                            isDark = isDark,
                                            isArabic = isArabic,
                                            onTap = {
                                                haptics.click()
                                                handleFinalResult(onLoginWithSaved(entry.username), false)
                                            },
                                            onRemove = {
                                                haptics.lightTick()
                                                onRemoveSaved(entry.username)
                                            }
                                        )
                                    }
                                }
                            }

                            // Frosted Liquid Glass Create Account / Log In Card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(cardBg)
                                    .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Segmented Mode Switcher
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isDark) Color(0xFF0A0A0B) else Color(0xFFD5D9E2))
                                        .padding(4.dp)
                                ) {
                                    listOf(
                                        false to (if (isArabic) "تسجيل الدخول" else "Log In"),
                                        true to (if (isArabic) "إنشاء حساب" else "Create Account")
                                    ).forEach { (createTab, label) ->
                                        val selected = isCreateMode == createTab
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(
                                                    if (selected) {
                                                        if (isDark) Color(0xFF232326) else Color.White
                                                    } else {
                                                        Color.Transparent
                                                    }
                                                )
                                                .clickable(enabled = !isSubmitting) {
                                                    haptics.lightTick()
                                                    isCreateMode = createTab
                                                    formError = null
                                                }
                                                .padding(vertical = 10.dp)
                                                .testTag(if (createTab) "auth_tab_create" else "auth_tab_login"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) textPrimary else textSecondary,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                if (isCreateMode) {
                                    // Mandatory Display Name
                                    OutlinedTextField(
                                        value = displayNameInput,
                                        onValueChange = {
                                            displayNameInput = it.take(32)
                                            formError = null
                                        },
                                        label = {
                                            Text(
                                                text = if (isArabic) "اسم العرض *" else "Display Name *",
                                                fontSize = 12.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Badge,
                                                contentDescription = "Display Name",
                                                tint = textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        singleLine = true,
                                        enabled = !isSubmitting,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Next
                                        ),
                                        colors = textFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_display_name_input")
                                    )

                                    // Real Email Address
                                    OutlinedTextField(
                                        value = emailInput,
                                        onValueChange = { raw ->
                                            emailInput = raw.replace(" ", "")
                                            formError = null
                                        },
                                        label = {
                                            Text(
                                                text = if (isArabic) "البريد الإلكتروني *" else "Email Address *",
                                                fontSize = 12.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Email,
                                                contentDescription = "Email Address",
                                                tint = textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        singleLine = true,
                                        enabled = !isSubmitting,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Next
                                        ),
                                        colors = textFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_email_input")
                                    )

                                    // Unique @username
                                    OutlinedTextField(
                                        value = usernameInput,
                                        onValueChange = { raw ->
                                            usernameInput = raw.replace(" ", "")
                                            formError = null
                                        },
                                        label = {
                                            Text(
                                                text = if (isArabic) "اسم المستخدم *" else "Username *",
                                                fontSize = 12.sp
                                            )
                                        },
                                        prefix = {
                                            Text(
                                                text = "@",
                                                color = ZynxCyanGlow,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        },
                                        singleLine = true,
                                        enabled = !isSubmitting,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Ascii,
                                            imeAction = ImeAction.Next
                                        ),
                                        colors = textFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_username_input")
                                    )
                                } else {
                                    // Optional Display Name shown in animated header (| By Mahmoud -> | Display Name)
                                    OutlinedTextField(
                                        value = loginDisplayNameInput,
                                        onValueChange = {
                                            loginDisplayNameInput = it.take(LocalAccountAuthManager.MAX_DISPLAY_NAME_LENGTH)
                                            formError = null
                                        },
                                        label = {
                                            Text(
                                                text = if (isArabic) "اسم العرض (اختياري)" else "Display Name (optional)",
                                                fontSize = 12.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Badge,
                                                contentDescription = "Display Name",
                                                tint = textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        singleLine = true,
                                        enabled = !isSubmitting,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Next
                                        ),
                                        colors = textFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_login_display_name_input")
                                    )

                                    // Log In by Email or linked @username
                                    OutlinedTextField(
                                        value = loginIdentifierInput,
                                        onValueChange = { raw ->
                                            loginIdentifierInput = raw.replace(" ", "")
                                            formError = null
                                        },
                                        label = {
                                            Text(
                                                text = if (isArabic) "البريد الإلكتروني أو @username" else "Email or @username",
                                                fontSize = 12.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.AlternateEmail,
                                                contentDescription = "Email or username",
                                                tint = ZynxCyanGlow,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        singleLine = true,
                                        enabled = !isSubmitting,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Next
                                        ),
                                        colors = textFieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_login_identifier_input")
                                    )
                                }

                                OutlinedTextField(
                                    value = passwordInput,
                                    onValueChange = {
                                        passwordInput = it
                                        formError = null
                                    },
                                    label = {
                                        Text(
                                            text = if (isCreateMode) {
                                                if (isArabic) "كلمة المرور (6 أحرف فأكثر)" else "Password (min 6 chars)"
                                            } else {
                                                if (isArabic) "كلمة المرور" else "Password"
                                            },
                                            fontSize = 12.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Password",
                                            tint = textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { passwordVisible = !passwordVisible },
                                            modifier = Modifier.testTag("auth_toggle_password_visibility")
                                        ) {
                                            Icon(
                                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                                tint = textSecondary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    },
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    enabled = !isSubmitting,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submitForm() }),
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_password_input")
                                )

                                AnimatedVisibility(visible = !formError.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0x26EF4444))
                                            .border(1.dp, Color(0x66EF4444), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                            .testTag("auth_error_banner")
                                    ) {
                                        Text(
                                            text = formError.orEmpty(),
                                            color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(accentGradient)
                                        .clickable(enabled = !isSubmitting) { submitForm() }
                                        .testTag("auth_submit_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSubmitting) {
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
                                                text = if (isCreateMode) {
                                                    if (isArabic) "جارٍ إرسال رابط التفعيل..." else "Sending Verification Email..."
                                                } else {
                                                    if (isArabic) "جارٍ تسجيل الدخول..." else "Signing In..."
                                                },
                                                color = Color(0xFF000000),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = if (isCreateMode) {
                                                if (isArabic) "إنشاء الحساب والتحقق" else "Create Account & Verify"
                                            } else {
                                                if (isArabic) "تسجيل الدخول" else "Log In"
                                            },
                                            color = Color(0xFF000000),
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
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
private fun SavedLoginRowCard(
    entry: SavedLoginEntry,
    isDark: Boolean,
    isArabic: Boolean,
    onTap: () -> Unit,
    onRemove: () -> Unit
) {
    val rowBg = if (isDark) Color(0xFF1A1A1D) else Color(0xFFF3F4F6)
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val avatarBrush = remember(entry.isVerifiedOwner) {
        if (entry.isVerifiedOwner) {
            Brush.linearGradient(listOf(ZynxCyanGlow, ZynxVioletGlow))
        } else {
            Brush.linearGradient(listOf(Color(0xFF2C2C30), Color(0xFF3F3F46)))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(rowBg)
            .border(
                width = 1.dp,
                color = if (entry.isVerifiedOwner) ZynxCyanGlow.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onTap() }
            .padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp)
            .testTag("saved_login_card_${entry.username}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(avatarBrush),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = entry.effectiveDisplayName.take(1).uppercase(),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.effectiveDisplayName,
                    color = textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.isVerifiedOwner) {
                    VerifiedOwnerBadge(compact = true)
                }
            }
            Text(
                text = if (isArabic) "${entry.handle} · اضغط للدخول" else "${entry.handle} · Saved",
                color = textSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier.testTag("remove_saved_login_${entry.username}")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove saved account",
                tint = textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SuspendedAccountCard(
    username: String,
    isDark: Boolean,
    isArabic: Boolean,
    onTryAnother: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "SuspendedShieldPulse")
    val shieldScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ShieldScale"
    )
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ShieldGlow"
    )
    val crimson = Color(0xFFDC2626)
    val crimsonBright = Color(0xFFF87171)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = crimson.copy(alpha = 0.45f),
                spotColor = crimson.copy(alpha = 0.55f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(if (isDark) Color(0xDF180A0C) else Color(0xEBFCEAEA))
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(crimsonBright.copy(alpha = 0.72f), crimson.copy(alpha = 0.28f))
                ),
                shape = RoundedCornerShape(26.dp)
            )
            .padding(24.dp)
            .testTag("account_suspended_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer {
                    scaleX = shieldScale
                    scaleY = shieldScale
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            crimson.copy(alpha = glowAlpha),
                            crimson.copy(alpha = 0.10f)
                        )
                    )
                )
                .border(1.dp, crimsonBright.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "Account Suspended",
                tint = crimsonBright,
                modifier = Modifier.size(34.dp)
            )
        }

        Text(
            text = if (isArabic) "الحساب موقوف" else "Account Suspended",
            color = if (isDark) Color(0xFFFEE2E2) else Color(0xFF7F1D1D),
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )

        Text(
            text = if (isArabic) {
                "تم حظر الوصول إلى الحساب @$username بسبب مخالفة سياسات الاستخدام."
            } else {
                "Access to @$username has been suspended. This account is blocked from signing in or registering."
            },
            color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onTryAnother,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = crimson,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .testTag("try_another_account_button")
        ) {
            Text(
                text = if (isArabic) "جرّب حساباً آخر" else "Try Another Account",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Instagram-style "Save login info?" frosted Liquid Glass prompt shown right after logging in or creating an account.
 */
@Composable
fun SaveLoginPromptDialog(
    account: LocalUserAccount,
    isDark: Boolean,
    isArabic: Boolean,
    onSave: () -> Unit,
    onNotNow: () -> Unit
) {
    val haptics = rememberLiquidHaptics()
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val accentGradient = remember {
        Brush.horizontalGradient(listOf(ZynxCyanGlow, ZynxElectricBlue, ZynxVioletGlow))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(enabled = true) { onNotNow() }
            .testTag("save_login_prompt_backdrop"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDark) Color(0xE0131314) else Color(0xECE4E7EC))
                .border(1.dp, if (isDark) Color(0x28FFFFFF) else Color(0x1F131314), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .padding(22.dp)
                .testTag("save_login_prompt_card"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RabbitBrandLogo(size = 40.dp, framed = false, animateGlow = false)
            Text(
                text = if (isArabic) "حفظ معلومات تسجيل الدخول؟" else "Save login info?",
                color = textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = account.effectiveDisplayName,
                    color = ZynxCyanGlow,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                if (account.isVerifiedOwner) {
                    VerifiedOwnerBadge(compact = true)
                }
            }
            Text(
                text = account.handle,
                color = textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (isArabic) {
                    "سنحفظ بيانات دخولك بشكل آمن على هذا الجهاز لتبديل الحساب بنقرة واحدة."
                } else {
                    "We'll securely remember your login on this device so you can switch back in one tap."
                },
                color = textSecondary,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentGradient)
                    .clickable {
                        haptics.successRipple()
                        onSave()
                    }
                    .testTag("save_login_confirm_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isArabic) "حفظ" else "Save",
                    color = Color(0xFF000000),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        haptics.lightTick()
                        onNotNow()
                    }
                    .testTag("save_login_not_now_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isArabic) "ليس الآن" else "Not Now",
                    color = textSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
