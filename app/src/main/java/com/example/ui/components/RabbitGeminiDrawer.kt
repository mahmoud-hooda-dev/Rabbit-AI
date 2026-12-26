package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.util.GoogleSignInOutcome
import com.example.ads.DrawerAdMobBannerSlot
import com.example.ui.RabbitNavTab
import com.example.ui.RabbitViewModel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalAccentColor
import com.example.ui.theme.LocalCustomFontColor
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.SolidDrawerCardDark
import com.example.ui.theme.SolidDrawerCardLight
import com.example.ui.theme.SolidDrawerDark
import com.example.ui.theme.SolidDrawerLight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.AppBackgroundResetGuard
import com.example.util.rememberLiquidHaptics

/**
 * Solid Dark-Navy Side Menu Drawer (#070B14) with zero transparent bleed-through.
 * All navigation choices restored and neatly categorized:
 * - AI Conversation & Prompts
 * - Mobility & Fleet Intelligence
 * - ZynxOS System & Utilities
 * - Interactive Experience & Replays (v2.1 entrance scene & opening splash)
 * - Rabbit Mobility AI Pro Subscription Card
 * - Compact Google AdMob 320x50 Banner Slot
 */
@Composable
fun RabbitGeminiDrawer(
    viewModel: RabbitViewModel,
    isDrawerOpen: Boolean = true,
    isSplitClusterMode: Boolean = false,
    isDefaultAssistantHeld: Boolean = false,
    onOpenAssistantSetup: () -> Unit = {},
    onTestSideButtonWake: () -> Unit = {},
    onOpenRouteEstimator: () -> Unit = {},
    onCloseDrawer: () -> Unit
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val isArabic by viewModel.isArabic.collectAsState()
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberLiquidHaptics()

    val drawerBg = if (isDark) SolidDrawerDark else SolidDrawerLight
    val cardBg = if (isDark) SolidDrawerCardDark else SolidDrawerCardLight
    val customFont = LocalCustomFontColor.current
    val textPrimaryColor = if (customFont != Color.Unspecified) customFont else (if (isDark) TextPrimary else LightTextPrimary)
    val textSecondaryColor = if (customFont != Color.Unspecified) customFont.copy(alpha = 0.78f) else (if (isDark) TextSecondary else LightTextSecondary)
    val borderColor = if (isDark) BorderSubtle else LightBorder
    val billingState by viewModel.billingState.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val gitHubRelease by viewModel.gitHubRelease.collectAsState()
    val hasAvailableUpdate = gitHubRelease?.let {
        it.isNewer && !it.apkDownloadUrl.isNullOrBlank()
    } == true
    val updateBadgeLabel = if (hasAvailableUpdate) {
        val ver = gitHubRelease?.normalizedVersion.orEmpty()
        if (ver.isNotBlank()) "v$ver" else "NEW"
    } else {
        null
    }

    val drawerContext = LocalContext.current
    val drawerDensity = LocalDensity.current.density

    val dockPopProgress by animateFloatAsState(
        targetValue = if (isDrawerOpen || isSplitClusterMode) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "DrawerDockPop"
    )
    val drawerScaleX = if (isSplitClusterMode) 1f else (0.86f + 0.14f * dockPopProgress)
    val drawerScaleY = if (isSplitClusterMode) 1f else (0.93f + 0.07f * dockPopProgress)
    val drawerSlideX = if (isSplitClusterMode) 0f else ((1f - dockPopProgress) * 96f)
    val drawerTiltY = if (isSplitClusterMode) 0f else ((1f - dockPopProgress) * -7f)
    val closeIconRotation by animateFloatAsState(
        targetValue = if (isDrawerOpen) 0f else -90f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "CloseIconSpin"
    )
    val drawerAmbientTint = if (isDark) Color.Black.copy(alpha = 0.50f) else Color(0x281F2937)

    fun Modifier.drawerDockWave(waveIndex: Int): Modifier {
        if (isSplitClusterMode) return this
        val offsetX = (1f - dockPopProgress) * (24f + waveIndex * 18f)
        val itemAlpha = (0.35f + 0.65f * dockPopProgress).coerceIn(0f, 1f)
        return this.graphicsLayer {
            translationX = offsetX
            alpha = itemAlpha
        }
    }

    val drawerHairline = if (isDark) Color(0x1FFFFFFF) else Color(0x1F131314)

    Column(
        modifier = (if (isSplitClusterMode) {
            Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = 6.dp, horizontal = 6.dp)
        } else {
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.92f)
                .widthIn(max = 356.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .displayCutoutPadding()
                .padding(vertical = 6.dp, horizontal = 4.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(1f, 0.5f)
                    scaleX = drawerScaleX
                    scaleY = drawerScaleY
                    translationX = drawerSlideX
                    rotationY = drawerTiltY
                    cameraDistance = 16f * drawerDensity
                    alpha = dockPopProgress.coerceIn(0f, 1f)
                }
        })
            .shadow(
                elevation = if (isDark) 8.dp else 12.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = drawerAmbientTint,
                spotColor = drawerAmbientTint
            )
            .clip(RoundedCornerShape(28.dp))
            .background(drawerBg)
            .border(1.dp, drawerHairline, RoundedCornerShape(28.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("gemini_right_drawer")
    ) {
        // --- DRAWER HEADER: Rabbit AI + clean unboxed "| By Mahmoud" ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                RabbitBrandLogo(
                    size = 36.dp,
                    framed = false,
                    animateGlow = false
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isArabic) "رابيت AI" else "Rabbit AI",
                            color = textPrimaryColor,
                            fontFamily = OrbitronFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.4.sp,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        ByMahmoudCompactLiveBadge(
                            text = "| By Mahmoud",
                            isDark = isDark,
                            fontSize = 10.sp,
                            showSparkle = false,
                            onFiveTaps = {
                                if (!isSplitClusterMode) onCloseDrawer()
                                viewModel.openOwnerPinStudioModal()
                            }
                        )
                    }
                    Text(
                        text = if (isArabic) "صُنع لـ Rabbit Mobility • By Mahmoud" else "Made for Rabbit Mobility • By Mahmoud",
                        color = textSecondaryColor,
                        fontSize = 9.8.sp,
                        letterSpacing = 0.1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isSplitClusterMode) {
                IconButton(
                    onClick = {
                        haptics.lightTick()
                        onCloseDrawer()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(cardBg)
                        .testTag("drawer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Drawer",
                        tint = textPrimaryColor,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = closeIconRotation }
                    )
                }
            }
        }

        val activeLocalAccount by viewModel.activeLocalAccount.collectAsState()
        val googleAccount by viewModel.googleAccount.collectAsState()
        var showGoogleDialog by remember { mutableStateOf(false) }
        val isGoogleChooserBusy by viewModel.isGoogleAuthBusy.collectAsState()

        // Rabbit @username Profile Card (with glowing cyan-to-purple Verified Owner badge for @hooda) & Switch Account
        if (activeLocalAccount != null) {
            val localAcct = activeLocalAccount!!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawerDockWave(1)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(
                        width = if (localAcct.isVerifiedOwner) 1.dp else 0.6.dp,
                        brush = if (localAcct.isVerifiedOwner) {
                            Brush.horizontalGradient(listOf(ZynxCyanGlow, ZynxVioletGlow))
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    if (isDark) Color(0x18FFFFFF) else Color(0x52FFFFFF),
                                    if (isDark) Color(0x18FFFFFF) else Color(0x52FFFFFF)
                                )
                            )
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        haptics.click()
                        viewModel.openSwitchAccountOverlay()
                        onCloseDrawer()
                    }
                    .padding(11.dp)
                    .testTag("drawer_local_account_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (localAcct.isVerifiedOwner) {
                                    Brush.linearGradient(listOf(ZynxCyanGlow, ZynxVioletGlow))
                                } else {
                                    Brush.linearGradient(listOf(Color(0xFF27272A), Color(0xFF3F3F46)))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = localAcct.username.take(1).uppercase(),
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = localAcct.handle,
                                color = textPrimaryColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (localAcct.isVerifiedOwner) {
                                VerifiedOwnerBadge(compact = true)
                            }
                        }
                        Text(
                            text = if (isArabic) "اضغط لتبديل الحساب" else "Tap to switch account",
                            color = textSecondaryColor,
                            fontSize = 10.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ZynxCyanGlow.copy(alpha = 0.16f))
                            .clickable {
                                haptics.click()
                                viewModel.openSwitchAccountOverlay()
                                onCloseDrawer()
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("drawer_switch_account_button")
                    ) {
                        Text(
                            text = if (isArabic) "تبديل" else "Switch",
                            color = ZynxCyanGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawerDockWave(1)
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .border(0.6.dp, if (isDark) Color(0x14FFFFFF) else Color(0x52FFFFFF), RoundedCornerShape(16.dp))
                .clickable(enabled = !isGoogleChooserBusy) {
                    haptics.click()
                    if (googleAccount.isSignedIn) {
                        showGoogleDialog = true
                    } else {
                        viewModel.signInWithGoogleChooser(drawerContext) { outcome ->
                            when (outcome) {
                                is GoogleSignInOutcome.Success -> haptics.messageDelivered()
                                is GoogleSignInOutcome.Cancelled -> Unit
                                is GoogleSignInOutcome.Failure -> showGoogleDialog = true
                            }
                        }
                    }
                }
                .padding(12.dp)
                .testTag("drawer_google_account_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (googleAccount.isSignedIn && googleAccount.photoUrl.isNotBlank()) {
                    AsyncImage(
                        model = googleAccount.photoUrl,
                        contentDescription = googleAccount.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                    )
                } else {
                    GoogleGIcon(size = 32)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (googleAccount.isSignedIn) {
                                googleAccount.displayName
                            } else {
                                if (isArabic) "المتابعة باستخدام Google" else "Continue with Google"
                            },
                            color = textPrimaryColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        val isRonza = googleAccount.email.trim().equals("ronzaaboelkhair2012@gmail.com", ignoreCase = true)
                        if (googleAccount.isOwner || isRonza) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isRonza) "(Partial Owner)" else "| Owner",
                                color = Color(0xFFFBBF24),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = if (googleAccount.isSignedIn) {
                            googleAccount.email
                        } else if (isGoogleChooserBusy) {
                            if (isArabic) "جارٍ فتح حسابات Google..." else "Opening Google accounts..."
                        } else {
                            if (isArabic) "اختر حساب Google للمزامنة" else "Choose a Google account"
                        },
                        color = textSecondaryColor,
                        fontSize = 10.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (googleAccount.isSignedIn) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x1EEF4444))
                            .clickable {
                                haptics.click()
                                val credMgr = runCatching { CredentialManager.create(drawerContext) }.getOrNull()
                                viewModel.signOutGoogle(credMgr)
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("drawer_google_sign_out_button")
                    ) {
                        Text(
                            text = if (isArabic) "خروج" else "Sign Out",
                            color = Color(0xFFEF4444),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (showGoogleDialog) {
            GoogleAccountDialog(
                viewModel = viewModel,
                onDismiss = { showGoogleDialog = false }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Spacer(modifier = Modifier.height(6.dp))

        // --- SCROLLABLE COMPREHENSIVE MENU LIST ---
        Column(
            modifier = Modifier
                .weight(1f)
                .drawerDockWave(2)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ==========================================
            // Section 1: AI CONVERSATION & TOOLS
            // ==========================================
            DrawerSectionHeader(
                title = if (isArabic) "المحادثة والذكاء الاصطناعي" else "AI CONVERSATION & TOOLS",
                accentColor = Color(0xFF10D876)
            )

            // 1. New Chat
            CleanDrawerMenuItem(
                title = if (isArabic) "محادثة جديدة" else "New Chat",
                subtitle = if (isArabic) "بدء جلسة جديدة مع Gemini" else "Start fresh diagnostic session",
                icon = Icons.Default.Add,
                iconTint = Color(0xFF10D876),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_new_chat_button",
                onClick = {
                    haptics.successRipple()
                    viewModel.startNewChat()
                    viewModel.setTab(RabbitNavTab.ADVISOR)
                    onCloseDrawer()
                }
            )

            // 2. Active AI Conversation
            CleanDrawerMenuItem(
                title = if (isArabic) "المستشار الذكي (Ask AI)" else "Ask AI & Diagnostics",
                subtitle = if (isArabic) "التشخيص الذكي والمساعد الصوتي" else "Active chat & voice briefing",
                icon = Icons.AutoMirrored.Filled.Chat,
                iconTint = Color(0xFF38BDF8),
                isSelected = currentTab == RabbitNavTab.ADVISOR,
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_ask_ai_button",
                onClick = {
                    haptics.click()
                    viewModel.setTab(RabbitNavTab.ADVISOR)
                    onCloseDrawer()
                }
            )

            // 3. AI Prompts & Suggestions
            CleanDrawerMenuItem(
                title = if (isArabic) "نماذج واقتراحات الذكاء الاصطناعي" else "Quick Suggestions",
                subtitle = if (isArabic) "قوالب سريعة للأسطول والرحلات" else "Ready prompts & diagnostic templates",
                icon = Icons.Default.Lightbulb,
                iconTint = Color(0xFFFBBF24),
                isSelected = currentTab == RabbitNavTab.SUGGESTIONS,
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_suggestions_button",
                onClick = {
                    haptics.click()
                    viewModel.setTab(RabbitNavTab.SUGGESTIONS)
                    onCloseDrawer()
                }
            )

            Spacer(modifier = Modifier.height(2.dp))

            // ==========================================
            // Section 2: MOBILITY & FLEET INTELLIGENCE
            // ==========================================
            DrawerSectionHeader(
                title = if (isArabic) "أسطول رابيت والمحطات" else "MOBILITY & FLEET INTELLIGENCE",
                accentColor = ZynxCyanGlow
            )

            // 4. Fleet Telematics
            CleanDrawerMenuItem(
                title = if (isArabic) "بيانات الأسطول والتشخيص" else "Fleet Telematics",
                subtitle = if (isArabic) "حالة السكوترات والبطاريات والـ BLE" else "Live telemetry & vehicle metrics",
                icon = Icons.Default.Speed,
                iconTint = Color(0xFF00F0FF),
                isSelected = currentTab == RabbitNavTab.TELEMATICS,
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_telematics_button",
                onClick = {
                    haptics.click()
                    viewModel.setTab(RabbitNavTab.TELEMATICS)
                    onCloseDrawer()
                }
            )

            // 5. Cairo & Giza Hubs
            CleanDrawerMenuItem(
                title = if (isArabic) "محطات القاهرة والجيزة" else "Cairo & Giza Hubs",
                subtitle = if (isArabic) "الجامعة الأمريكية، زايد، الزمالك" else "AUC, Zayed, Zamalek, Arkan stations",
                icon = Icons.Default.LocationOn,
                iconTint = Color(0xFFF43F5E),
                isSelected = currentTab == RabbitNavTab.ZONES,
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_zones_button",
                onClick = {
                    haptics.click()
                    viewModel.setTab(RabbitNavTab.ZONES)
                    onCloseDrawer()
                }
            )

            // 6. Eco Sustainability Audit
            CleanDrawerMenuItem(
                title = if (isArabic) "التدقيق البيئي والاستدامة" else "Eco & Carbon Audit",
                subtitle = if (isArabic) "وفورات الكربون وانبعاثات CO2" else "Green trips & sustainability index",
                icon = Icons.Default.Eco,
                iconTint = Color(0xFF10B981),
                isSelected = currentTab == RabbitNavTab.AUDIT,
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_audit_button",
                onClick = {
                    haptics.click()
                    viewModel.setTab(RabbitNavTab.AUDIT)
                    onCloseDrawer()
                }
            )

            Spacer(modifier = Modifier.height(2.dp))

            // ==========================================
            // Section 3: SYSTEM & UTILITIES
            // ==========================================
            DrawerSectionHeader(
                title = if (isArabic) "النظام والأدوات" else "SYSTEM & UTILITIES",
                accentColor = ZynxVioletGlow
            )

            // Appearance Theme Toggle (System / Light / Dark)
            DrawerThemeModeSelector(
                currentMode = themeMode,
                isArabic = isArabic,
                isDark = isDark,
                cardBg = cardBg,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                onSelectMode = { mode ->
                    haptics.lightTick()
                    viewModel.setThemeMode(mode)
                }
            )

            // 7. Personalization Studio (PRO badge)
            CleanDrawerMenuItem(
                title = if (isArabic) "استوديو التخصيص والمظهر" else "Personalization Studio",
                subtitle = if (isArabic) "الزجاج السائل وموجات الماء وتنسيق الواجهة" else "Liquid Glass, Water Wave FX & layout",
                icon = Icons.Default.Tune,
                iconTint = Color(0xFF10D876),
                badge = "PRO",
                badgeColor = Color(0xFFFBBF24),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_user_studio_button",
                onClick = {
                    haptics.click()
                    onCloseDrawer()
                    viewModel.openUserStudioWindow()
                }
            )

            // 8. News & Community
            CleanDrawerMenuItem(
                title = if (isArabic) "الأخبار والمجتمع" else "News & Community",
                subtitle = if (isArabic) "منشورات محمود الرسمية والتعليقات الحية" else "Official Owner posts & real discussions",
                icon = Icons.Default.Campaign,
                iconTint = ZynxElectricBlue,
                isSelected = currentTab == RabbitNavTab.NEWS_CENTER,
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_news_community_button",
                onClick = {
                    haptics.click()
                    viewModel.setTab(RabbitNavTab.NEWS_CENTER)
                    onCloseDrawer()
                }
            )

            // 9. Customer Support & FAQs
            CleanDrawerMenuItem(
                title = if (isArabic) "الدعم الفني والأسئلة الشائعة" else "Customer Support & FAQs",
                subtitle = if (isArabic) "حل مشكلات الرحلات والرمز 2514" else "Instant FAQ search & safety reporting",
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                iconTint = Color(0xFFFB7185),
                isSelected = currentTab == RabbitNavTab.SUPPORT,
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_support_button",
                onClick = {
                    haptics.click()
                    viewModel.setTab(RabbitNavTab.SUPPORT)
                    onCloseDrawer()
                }
            )

            // 10. About App (ColorOS 17 style + Real OneOS updater)
            CleanDrawerMenuItem(
                title = if (isArabic) "حول التطبيق" else "About App",
                subtitle = if (hasAvailableUpdate) {
                    if (isArabic) "تحديث جديد متاح · اضغط للتثبيت" else "Update ready · Tap to install"
                } else {
                    if (isArabic) "ZynxOS 3.1 وفحص التحديثات عبر GitHub" else "ZynxOS 3.1 & GitHub OTA updater"
                },
                icon = Icons.Default.Info,
                iconTint = if (hasAvailableUpdate) Color(0xFF10D876) else Color(0xFFA855F7),
                badge = updateBadgeLabel,
                badgeColor = Color(0xFF10D876),
                isSelected = currentTab == RabbitNavTab.ABOUT_APP,
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_about_app_button",
                onClick = {
                    haptics.click()
                    viewModel.setTab(RabbitNavTab.ABOUT_APP)
                    onCloseDrawer()
                }
            )

            Spacer(modifier = Modifier.height(2.dp))

            // ==========================================
            // Section 3A: WEB PLATFORMS
            // ==========================================
            DrawerSectionHeader(
                title = if (isArabic) "منصات الويب" else "WEB PLATFORMS",
                accentColor = Color(0xFF38BDF8)
            )

            CleanDrawerMenuItem(
                title = "ZynxOS",
                subtitle = if (isArabic) "فتح موقع ZynxOS الرسمي" else "zynx-os-web.vercel.app",
                icon = Icons.Default.Language,
                iconTint = Color(0xFF38BDF8),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_zynxos_web_button",
                onClick = {
                    haptics.click()
                    AppBackgroundResetGuard.suppressNextReset()
                    runCatching {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            "https://zynx-os-web.vercel.app/".toUri()
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        drawerContext.startActivity(intent)
                    }.onFailure {
                        Toast.makeText(
                            drawerContext,
                            if (isArabic) "تعذر فتح المتصفح لـ ZynxOS" else "Unable to open browser for ZynxOS",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    onCloseDrawer()
                }
            )

            CleanDrawerMenuItem(
                title = "Rabbit AI Web",
                subtitle = if (isArabic) "فتح منصة Rabbit AI على الويب" else "rabbit-ai-web.vercel.app",
                icon = Icons.Default.OpenInBrowser,
                iconTint = Color(0xFF10D876),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_rabbit_ai_web_button",
                onClick = {
                    haptics.click()
                    AppBackgroundResetGuard.suppressNextReset()
                    runCatching {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            "https://rabbit-ai-web.vercel.app/".toUri()
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        drawerContext.startActivity(intent)
                    }.onFailure {
                        Toast.makeText(
                            drawerContext,
                            if (isArabic) "تعذر فتح المتصفح لـ Rabbit AI Web" else "Unable to open browser for Rabbit AI Web",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    onCloseDrawer()
                }
            )

            Spacer(modifier = Modifier.height(2.dp))

            // ==========================================
            // Section 3B: OFFLINE CATEGORY (Cached Hubs, Safety, Saved AI)
            // ==========================================
            DrawerSectionHeader(
                title = if (isArabic) "القسم بدون إنترنت (Offline Category)" else "OFFLINE CATEGORY",
                accentColor = Color(0xFFF59E0B)
            )

            // Cached Cairo & Giza Hub Locations
            CleanDrawerMenuItem(
                title = if (isArabic) "محطات القاهرة والجيزة المخزنة" else "Cached Cairo & Giza Hubs",
                subtitle = if (isArabic) "خريطة المواقع والبطاريات بدون نت" else "Offline hub locations & station directory",
                icon = Icons.Default.LocationOn,
                iconTint = Color(0xFF10D876),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_offline_hubs_button",
                onClick = {
                    haptics.click()
                    onCloseDrawer()
                    viewModel.openOfflineService(2)
                }
            )

            // Scooter Safety Rules & Troubleshooting Guides
            CleanDrawerMenuItem(
                title = if (isArabic) "قواعد الأمان واستكشاف الأعطال" else "Scooter Safety & Troubleshooting",
                subtitle = if (isArabic) "السرعة القصوى والركن وحلول القفل" else "Safety rules, QR & GPS repair guides",
                icon = Icons.Default.Shield,
                iconTint = Color(0xFF38BDF8),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_offline_safety_button",
                onClick = {
                    haptics.click()
                    onCloseDrawer()
                    viewModel.openOfflineService(2)
                }
            )

            // Saved AI Responses
            CleanDrawerMenuItem(
                title = if (isArabic) "ردود الذكاء الاصطناعي المحفوظة" else "Saved AI Responses",
                subtitle = if (isArabic) "كل المحادثات المخزنة في Room" else "Read cached Gemini answers offline",
                icon = Icons.Default.History,
                iconTint = Color(0xFFC084FC),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_offline_saved_chats_button",
                onClick = {
                    haptics.click()
                    onCloseDrawer()
                    viewModel.openOfflineService(0)
                }
            )

            // Offline Emergency & Device Actions
            CleanDrawerMenuItem(
                title = if (isArabic) "وضع الطوارئ وأوامر الجهاز" else "Offline Emergency & Actions",
                subtitle = if (isArabic) "تشغيل الكاميرا والكشاف والمحطات" else "Local device triggers & saved audits",
                icon = Icons.Default.WifiOff,
                iconTint = Color(0xFFF59E0B),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_offline_mode_button",
                onClick = {
                    haptics.click()
                    onCloseDrawer()
                    viewModel.openOfflineService(1)
                }
            )

            Spacer(modifier = Modifier.height(2.dp))

            // ==========================================
            // Section 4: EXPERIENCE & SHORTCUTS (Replay V2.1 scene!)
            // ==========================================
            DrawerSectionHeader(
                title = if (isArabic) "التجارب والمساعد" else "EXPERIENCE & SHORTCUTS",
                accentColor = Color(0xFFEC4899)
            )

            // 12. Replay Version 2.1 / 3.0 Entrance Scene
            CleanDrawerMenuItem(
                title = if (isArabic) "إعادة عرض مقدمة الإصدار" else "Replay V2.1/3.0 Entrance Scene",
                subtitle = if (isArabic) "مشاهدة البطاقات والخصائص التفاعلية" else "Explore interactive feature intro cards",
                icon = Icons.Default.PlayCircle,
                iconTint = Color(0xFFEC4899),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_replay_intro_button",
                onClick = {
                    haptics.successRipple()
                    onCloseDrawer()
                    viewModel.replayVersion21Intro()
                }
            )

            // 13. Replay App Opening Splash Animation
            CleanDrawerMenuItem(
                title = if (isArabic) "إعادة حركة البداية (Splash)" else "Replay Splash Animation",
                subtitle = if (isArabic) "رسم شعار رابيت التفاعلي" else "Animated logo line drawing & glow",
                icon = Icons.Default.Animation,
                iconTint = Color(0xFF06B6D4),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_replay_splash_button",
                onClick = {
                    haptics.click()
                    onCloseDrawer()
                    viewModel.replaySplashScreen()
                }
            )

            // 14. Default Digital Assistant Setup
            CleanDrawerMenuItem(
                title = if (isArabic) "إعدادات المساعد الرقمي" else "Default Assistant Setup",
                subtitle = if (isArabic) "تفعيل الزر الجانبي والأمر الصوتي" else "Configure side button & default assist",
                icon = Icons.Default.Mic,
                iconTint = if (isDefaultAssistantHeld) Color(0xFF10D876) else Color(0xFF8B5CF6),
                badge = if (isDefaultAssistantHeld) (if (isArabic) "نشط" else "READY") else null,
                badgeColor = Color(0xFF10D876),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_assistant_setup_button",
                onClick = {
                    haptics.click()
                    onCloseDrawer()
                    onOpenAssistantSetup()
                }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ==========================================
            // Section 5: "Rabbit Mobility AI Pro" Card
            // ==========================================
            RealLiquidGlassSurface(
                isDark = isDark,
                shape = RoundedCornerShape(20.dp),
                isHighlighted = true,
                shadowElevation = if (isDark) 4.dp else 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.click()
                        viewModel.setTab(RabbitNavTab.PRO_SUBSCRIPTION)
                        onCloseDrawer()
                    }
                    .testTag("drawer_pro_subscription_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Rabbit Mobility AI Pro",
                                color = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                                fontFamily = OrbitronFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFBBF24))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (billingState.isProUser) (if (isArabic) "مُفعل ✓" else "ACTIVE") else (if (isArabic) "ترقية ↗" else "UPGRADE"),
                                color = Color(0xFF131314),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Text(
                        text = if (isArabic) {
                            "نماذج Rabbit 4 و Pro Max والزجاج السائل وتأثير موجات الماء وبدون إعلانات"
                        } else {
                            "Rabbit 4 Helium/Carbon/Hydrogen, Rabbit 3.5 Flash, Rabbit Pro Max & zero ads"
                        },
                        color = if (isDark) Color(0xFFDADCE0) else LightTextSecondary,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // --- QUICK ACTION CONTROLS BOTTOM BAR (Always prominent in Split-Cluster Landscape / Tablet / Foldable Mode) ---
        if (isSplitClusterMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("split_cluster_quick_actions_bar"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SplitQuickActionPill(
                    icon = Icons.Default.Add,
                    label = if (isArabic) "جديد" else "New",
                    tint = Color(0xFF10D876),
                    textColor = textPrimaryColor,
                    modifier = Modifier.weight(1f).testTag("split_quick_new_chat"),
                    onClick = {
                        haptics.successRipple()
                        viewModel.startNewChat()
                        viewModel.setTab(RabbitNavTab.ADVISOR)
                    }
                )
                SplitQuickActionPill(
                    icon = Icons.Default.Mic,
                    label = if (isArabic) "صوت" else "Wake",
                    tint = Color(0xFF00F0FF),
                    textColor = textPrimaryColor,
                    modifier = Modifier.weight(1f).testTag("split_quick_voice_wake"),
                    onClick = {
                        haptics.click()
                        onTestSideButtonWake()
                    }
                )
                SplitQuickActionPill(
                    icon = Icons.Default.Route,
                    label = if (isArabic) "مسار" else "Route",
                    tint = Color(0xFF38BDF8),
                    textColor = textPrimaryColor,
                    modifier = Modifier.weight(1f).testTag("split_quick_route_map"),
                    onClick = {
                        haptics.click()
                        onOpenRouteEstimator()
                    }
                )
                SplitQuickActionPill(
                    icon = Icons.Default.Tune,
                    label = if (isArabic) "استوديو" else "Studio",
                    tint = Color(0xFFA855F7),
                    textColor = textPrimaryColor,
                    modifier = Modifier.weight(1f).testTag("split_quick_user_studio"),
                    onClick = {
                        haptics.click()
                        viewModel.openUserStudioWindow()
                    }
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        // --- FOOTER: Clean Unboxed Subtitle & 320x50 Google AdMob Banner Slot ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawerDockWave(4)
                .padding(top = 2.dp, bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!isSplitClusterMode) {
                Text(
                    text = "Rabbit AI",
                    color = textSecondaryColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                ByMahmoudHeroSpotlight(
                    revealProgress = 1f,
                    underlineProgress = 1f,
                    isDark = isDark,
                    fontSize = 11.sp,
                    compactMode = true,
                    badgeText = "Made for Rabbit Mobility • By Mahmoud",
                    onFiveTaps = {
                        onCloseDrawer()
                        viewModel.openOwnerPinStudioModal()
                    }
                )
            }

            // Bottom Google AdMob 320x50 Banner Slot (Hidden when isProUser == true)
            DrawerAdMobBannerSlot(
                isProUser = billingState.isProUser,
                isDark = isDark,
                isDrawerOpen = isDrawerOpen || isSplitClusterMode
            )
        }
    }
}

@Composable
private fun SplitQuickActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.12f))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerThemeModeSelector(
    currentMode: AppThemeMode,
    isArabic: Boolean,
    isDark: Boolean,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    onSelectMode: (AppThemeMode) -> Unit
) {
    val cardHairline = if (isDark) Color(0x1FFFFFFF) else Color(0x1F131314)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 2.dp else 6.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = if (isDark) Color.Black.copy(alpha = 0.4f) else Color(0x1E1F2937)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, cardHairline, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("drawer_theme_mode_selector"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (isArabic) "مظهر التطبيق" else "Appearance Theme",
            color = textSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(if (isDark) Color(0xFF09090A) else LightSurfaceElevated)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple(AppThemeMode.SYSTEM, "System", "النظام"),
                Triple(AppThemeMode.LIGHT, "Light", "فاتح"),
                Triple(AppThemeMode.DARK, "Dark", "داكن")
            ).forEach { (mode, labelEn, labelAr) ->
                val selected = currentMode == mode
                val chipBg = if (selected) {
                    if (isDark) Color(0xFF28292C) else Color.White.copy(alpha = 0.88f)
                } else {
                    Color.Transparent
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(chipBg)
                        .clickable { onSelectMode(mode) }
                        .padding(vertical = 6.dp)
                        .testTag("drawer_theme_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isArabic) labelAr else labelEn,
                        color = if (selected) textPrimary else textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionHeader(
    title: String,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 10.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            color = accentColor.copy(alpha = 0.9f),
            fontFamily = OrbitronFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
private fun CleanDrawerMenuItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    badge: String? = null,
    badgeColor: Color = ZynxCyanGlow,
    isSelected: Boolean = false,
    isDark: Boolean,
    cardBg: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val activeAccent = LocalAccentColor.current
    val itemHairline = if (isDark) Color(0x1FFFFFFF) else Color(0x1F131314)
    val selectedTint by animateColorAsState(
        targetValue = if (isSelected) {
            if (isDark) Color(0xDD1E1F20) else Color(0xE8ECEEF2)
        } else {
            cardBg
        },
        animationSpec = tween(200),
        label = "itemBgTint"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isSelected) (if (isDark) 4.dp else 8.dp) else (if (isDark) 1.dp else 4.dp),
                shape = RoundedCornerShape(16.dp),
                ambientColor = if (isDark) Color.Black.copy(alpha = 0.35f) else Color(0x1C1F2937)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(selectedTint)
            .border(1.dp, if (isSelected) activeAccent.copy(alpha = 0.42f) else itemHairline, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 9.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            color = textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (badge != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeColor.copy(alpha = 0.22f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = badge,
                                    color = badgeColor,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                    Text(
                        text = subtitle,
                        color = textSecondary,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = if (isSelected) activeAccent else textSecondary.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
