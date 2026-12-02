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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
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
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextMuted
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalCustomFontColor
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.SolidDrawerCardDark
import com.example.ui.theme.SolidDrawerCardLight
import com.example.ui.theme.SolidDrawerDark
import com.example.ui.theme.SolidDrawerLight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.rememberLiquidHaptics

/**
 * Solid Dark-Navy Side Menu Drawer (#070B14) with zero transparent bleed-through.
 * Keep menu clean — includes ONLY:
 * 1. "New Chat"
 * 2. "Edge Lighting Studio" (PRO badge)
 * 3. "News & Community"
 * 4. "About App"
 * 5. "Rabbit Mobility AI Pro" Card
 * 6. Bottom Google AdMob 320x50 Banner Slot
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
            .fillMaxWidth(0.90f)
            .widthIn(max = 352.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(vertical = 8.dp, horizontal = 6.dp)
            .graphicsLayer {
                cameraDistance = 14f * density.density
                scaleX = drawerScale
                scaleY = drawerScale
                rotationY = drawerTiltDeg
            }
            .clip(RoundedCornerShape(28.dp))
            .background(drawerBg) // Solid, opaque deep dark-navy #070B14
            .border(
                width = 1.4.dp,
                brush = frostedBorderBrush,
                shape = RoundedCornerShape(28.dp)
            )
            .padding(14.dp)
            .testTag("gemini_right_drawer")
    ) {
        // --- DRAWER HEADER: Rabbit AI + clean unboxed "| By Mahmoud" ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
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
                        fontSize = 10.sp,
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
                    .size(36.dp)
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

        HorizontalDivider(color = borderColor.copy(alpha = 0.5f), thickness = 1.dp)
        Spacer(modifier = Modifier.height(10.dp))

        // --- CLEAN MENU LIST (ONLY 5 CORE SECTIONS) ---
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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

            // 2. Edge Lighting Studio (PRO badge)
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

            // 3. News & Community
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

            // 4. About App (ColorOS 17 style + Real OneOS updater)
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

            // 5. "Rabbit Mobility AI Pro" Card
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

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = borderColor.copy(alpha = 0.5f), thickness = 1.dp)
        Spacer(modifier = Modifier.height(6.dp))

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
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            ByMahmoudHeroSpotlight(
                revealProgress = 1f,
                underlineProgress = 1f,
                isDark = isDark,
                fontSize = 11.5.sp,
                compactMode = true,
                badgeText = "Made for Rabbit Mobility • By Mahmoud",
                onFiveTaps = {
                    onCloseDrawer()
                    viewModel.openOwnerPinStudioModal()
                }
            )

            // 6. Bottom Google AdMob 320x50 Banner Slot (Hidden when isProUser == true)
            DrawerAdMobBannerSlot(
                isProUser = billingState.isProUser,
                isDark = isDark
            )
        }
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
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(1.dp, animatedBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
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
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.16f))
                        .border(1.dp, iconTint.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            color = textPrimary,
                            fontSize = 13.sp,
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
                        fontSize = 10.5.sp,
                        maxLines = 1
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = if (isSelected) ZynxCyanGlow else textSecondary.copy(alpha = 0.5f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
