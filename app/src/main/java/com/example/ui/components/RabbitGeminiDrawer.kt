package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.DrawerAdMobBannerSlot
import com.example.ui.RabbitNavTab
import com.example.ui.RabbitViewModel
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalCustomFontColor
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.SolidDrawerCardDark
import com.example.ui.theme.SolidDrawerCardLight
import com.example.ui.theme.SolidDrawerDark
import com.example.ui.theme.SolidDrawerLight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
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
    isDefaultAssistantHeld: Boolean = false,
    onOpenAssistantSetup: () -> Unit = {},
    onTestSideButtonWake: () -> Unit = {},
    onCloseDrawer: () -> Unit
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val isArabic by viewModel.isArabic.collectAsState()
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberLiquidHaptics()
    val density = LocalDensity.current

    val drawerBg = if (isDark) SolidDrawerDark else SolidDrawerLight // Color(0xFF070B14) in dark
    val cardBg = if (isDark) SolidDrawerCardDark else SolidDrawerCardLight
    val customFont = LocalCustomFontColor.current
    val textPrimaryColor = if (customFont != Color.Unspecified) customFont else (if (isDark) TextPrimary else LightTextPrimary)
    val textSecondaryColor = if (customFont != Color.Unspecified) customFont.copy(alpha = 0.78f) else (if (isDark) TextSecondary else LightTextSecondary)
    val borderColor = if (isDark) BorderSubtle else LightBorder
    val billingState by viewModel.billingState.collectAsState()

    val drawerScale by animateFloatAsState(
        targetValue = if (isDrawerOpen) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "DrawerPanelScale"
    )
    val drawerTiltDeg by animateFloatAsState(
        targetValue = if (isDrawerOpen) 0f else -8f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        label = "DrawerPanelTilt"
    )
    val closeIconRotation by animateFloatAsState(
        targetValue = if (isDrawerOpen) 0f else -90f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "CloseIconSpin"
    )
    val frostedBorderBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(Color(0x5500F0FF), Color(0x308B5CF6), Color(0x2010D876))
            } else {
                listOf(Color(0x880284C7), Color(0x448B5CF6), Color(0x3310B981))
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(0.92f)
            .widthIn(max = 356.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .graphicsLayer {
                cameraDistance = 14f * density.density
                scaleX = drawerScale
                scaleY = drawerScale
                rotationY = drawerTiltDeg
            }
            .clip(RoundedCornerShape(26.dp))
            .background(drawerBg)
            .border(
                width = 1.3.dp,
                brush = frostedBorderBrush,
                shape = RoundedCornerShape(26.dp)
            )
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
                                onCloseDrawer()
                                viewModel.openOwnerPinStudioModal()
                            }
                        )
                    }
                    Text(
                        text = if (isArabic) "صُنع لـ Rabbit Mobility • By Mahmoud" else "Made for Rabbit Mobility • By Mahmoud",
                        color = textSecondaryColor,
                        fontSize = 9.8.sp,
                        letterSpacing = 0.1.sp
                    )
                }
            }

            IconButton(
                onClick = {
                    haptics.lightTick()
                    onCloseDrawer()
                },
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(cardBg)
                    .border(1.dp, borderColor, CircleShape)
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

        HorizontalDivider(color = borderColor.copy(alpha = 0.45f), thickness = 1.dp)
        Spacer(modifier = Modifier.height(8.dp))

        // --- SCROLLABLE COMPREHENSIVE MENU LIST ---
        Column(
            modifier = Modifier
                .weight(1f)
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

            // 7. Edge Lighting Studio (PRO badge)
            CleanDrawerMenuItem(
                title = if (isArabic) "استوديو إضاءة الحواف" else "Edge Lighting Studio",
                subtitle = if (isArabic) "تخصيص الشفق المحيطي والأنماط" else "Aurora waves & screen ambient glow",
                icon = Icons.Default.Tune,
                iconTint = ZynxCyanGlow,
                badge = "PRO",
                badgeColor = Color(0xFFFBBF24),
                isDark = isDark,
                cardBg = cardBg,
                borderColor = borderColor,
                textPrimary = textPrimaryColor,
                textSecondary = textSecondaryColor,
                testTag = "drawer_edge_lighting_button",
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
                icon = Icons.Default.HelpOutline,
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
                subtitle = if (isArabic) "ZynxOS 3 وفحص التحديثات عبر GitHub" else "ZynxOS 3 & GitHub OTA updater",
                icon = Icons.Default.Info,
                iconTint = Color(0xFFA855F7),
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF0F1A30),
                                Color(0xFF1E1435)
                            )
                        )
                    )
                    .border(
                        width = 1.3.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(0xFFFBBF24),
                                ZynxCyanGlow,
                                ZynxVioletGlow
                            )
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        haptics.click()
                        viewModel.setTab(RabbitNavTab.PRO_SUBSCRIPTION)
                        onCloseDrawer()
                    }
                    .padding(13.dp)
                    .testTag("drawer_pro_subscription_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                color = Color(0xFFFBBF24),
                                fontFamily = OrbitronFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFFBBF24))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (billingState.isProUser) (if (isArabic) "مُفعل ✓" else "ACTIVE") else (if (isArabic) "ترقية ↗" else "UPGRADE"),
                                color = Color(0xFF040814),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Text(
                        text = if (isArabic) {
                            "Gemini 4 و5 أنماط إضاءة حواف حصرية وبدون إعلانات"
                        } else {
                            "Gemini 4 Carbon/Hydrogen/Oxygen, 5 Edge styles, and zero ads"
                        },
                        color = Color(0xFFCBD5E1),
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = borderColor.copy(alpha = 0.45f), thickness = 1.dp)
        Spacer(modifier = Modifier.height(4.dp))

        // --- FOOTER: Clean Unboxed Subtitle & 320x50 Google AdMob Banner Slot ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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

            // Bottom Google AdMob 320x50 Banner Slot (Hidden when isProUser == true)
            DrawerAdMobBannerSlot(
                isProUser = billingState.isProUser,
                isDark = isDark
            )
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
    val animatedBorder by animateColorAsState(
        targetValue = if (isSelected) ZynxCyanGlow else borderColor,
        animationSpec = tween(200),
        label = "itemBorder"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(cardBg)
            .border(1.dp, animatedBorder, RoundedCornerShape(13.dp))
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
                        .background(iconTint.copy(alpha = 0.16f))
                        .border(1.dp, iconTint.copy(alpha = 0.35f), CircleShape),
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
                                    .border(0.8.dp, badgeColor, RoundedCornerShape(6.dp))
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
                tint = if (isSelected) ZynxCyanGlow else textSecondary.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
