package com.example.ui.screens

import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.rabbitmobility.rabbitai.R
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.RabbitNavTab
import com.example.ui.RabbitViewModel
import com.example.ui.components.ByMahmoudHeroSpotlight
import com.example.ui.components.springTouchBounce
import com.example.ui.theme.ColorOs17LiquidWaveBackground
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.OneOsGitHubUpdater
import com.example.util.rememberLiquidHaptics

/**
 * ColorOS 17-Style "About App" Page & Real OneOS-Style GitHub APK Updater.
 *
 * 1. Top Hero Banner Card:
 *    - Liquid-glass wave background image
 *    - "ZynxOS 3" in glowing futuristic liquid-glass font
 *    - "By Mahmoud" underneath (unboxed, clean)
 *    - "Check for Updates" fetching https://api.github.com/repos/${GITHUB_REPO}/releases/latest
 *    - "Download & Install Update" with live progress bar and package installer trigger
 * 2. Info Grid Cards:
 *    - App Name ("Rabbit AI")
 *    - Made For ("Rabbit Mobility")
 *    - OS Engine ("ZynxOS 3.0.0")
 *    - Developer ("Mahmoud")
 *    - Android Compatibility ("Supports Android 11+")
 *    - Pro-locked "Early Access Beta Channel" toggle
 */
@Composable
fun AboutAppScreen(
    viewModel: RabbitViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val isArabic by viewModel.isArabic.collectAsState()
    val billingState by viewModel.billingState.collectAsState()
    val earlyAccessEnabled by viewModel.earlyAccessBetaEnabled.collectAsState()

    val gitHubRelease by viewModel.gitHubRelease.collectAsState()
    val isCheckingGitHub by viewModel.isCheckingGitHub.collectAsState()
    val gitHubProgress by viewModel.gitHubDownloadProgress.collectAsState()
    val gitHubDownloadedMb by viewModel.gitHubDownloadedMb.collectAsState()
    val gitHubTotalMb by viewModel.gitHubTotalMb.collectAsState()
    val gitHubStatusMsg by viewModel.gitHubUpdateStatusMessage.collectAsState()

    val haptics = rememberLiquidHaptics()

    val textPrimary = if (isDark) Color.White else LightTextPrimary
    val textSecondary = if (isDark) Color(0xFF94A3B8) else LightTextSecondary
    val cardBg = if (isDark) Color(0xEB070E22) else LightSurface
    val cardBorder = if (isDark) Color(0x3D00F0FF) else LightBorder

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("about_app_screen")
        ) {
            ColorOs17LiquidWaveBackground(isDark = isDark, intensity = 0.9f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // =========================================================
                    // 1. TOP HERO BANNER CARD (Liquid-Glass Wave + ZynxOS 3)
                    // =========================================================
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(0xFF070B14))
                            .border(
                                width = 1.6.dp,
                                brush = Brush.horizontalGradient(
                                    listOf(ZynxCyanGlow, ZynxElectricBlue, ZynxVioletGlow)
                                ),
                                shape = RoundedCornerShape(26.dp)
                            )
                            .testTag("about_hero_banner_card")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_zynxos3_liquid_banner),
                            contentDescription = "ZynxOS 3 Liquid Wave Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0.40f)
                        )

                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x80040814), Color(0xF0070B14))
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x2800F0FF))
                                        .border(1.dp, ZynxCyanGlow.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "CURRENT v${OneOsGitHubUpdater.CURRENT_VERSION}",
                                        color = ZynxCyanGlow,
                                        fontFamily = OrbitronFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val hasNewRelease = gitHubRelease?.isNewer == true
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (hasNewRelease) Color(0x3310D876) else Color(0x283B82F6))
                                        .border(
                                            1.dp,
                                            if (hasNewRelease) Color(0xFF10D876) else Color(0xFF60A5FA),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (hasNewRelease) "NEW UPDATE AVAILABLE ✨" else "OFFICIAL CHANNEL ✓",
                                        color = if (hasNewRelease) Color(0xFF10D876) else Color(0xFF93C5FD),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            // Glowing futuristic "ZynxOS 3" font + "By Mahmoud"
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "ZynxOS 3",
                                    style = TextStyle(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.White,
                                                ZynxCyanGlow,
                                                ZynxVioletGlow
                                            )
                                        ),
                                        fontFamily = OrbitronFontFamily,
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.2.sp
                                    )
                                )

                                ByMahmoudHeroSpotlight(
                                    revealProgress = 1f,
                                    underlineProgress = 1f,
                                    isDark = true,
                                    fontSize = 13.sp,
                                    compactMode = true,
                                    badgeText = "By Mahmoud",
                                    onFiveTaps = {
                                        viewModel.openOwnerPinStudioModal()
                                    }
                                )
                            }

                            Text(
                                text = if (isArabic) {
                                    "واجهة الجيل القادم المبنية على فلسفة ColorOS 17 مع محرك التحديثات OneOS عبر GitHub."
                                } else {
                                    "Next-generation shell built on ColorOS 17 liquid glass with real OneOS OTA GitHub delivery."
                                },
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )

                            // Active GitHub Repository indicator
                            val effectiveRepo = OneOsGitHubUpdater.getEffectiveRepo(context)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x200D1424))
                                    .border(1.dp, Color(0x3500F0FF), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Memory,
                                    null,
                                    tint = ZynxCyanGlow,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "REPO: $effectiveRepo",
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            // Status Banner
                            if (!gitHubStatusMsg.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x2200F0FF))
                                        .border(1.dp, ZynxCyanGlow.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = gitHubStatusMsg!!,
                                        color = ZynxCyanGlow,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Real OTA APK Update Action Area
                            val newerRelease = gitHubRelease?.takeIf { it.isNewer }
                            if (newerRelease != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0x3010D876))
                                        .border(1.dp, Color(0xFF10D876), RoundedCornerShape(16.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = newerRelease.title,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = newerRelease.tagName,
                                            color = Color(0xFF10D876),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }

                                    Text(
                                        text = newerRelease.changelog,
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp
                                    )

                                    if (gitHubProgress != null) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            LinearProgressIndicator(
                                                progress = { gitHubProgress!! },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = Color(0xFF10D876),
                                                trackColor = Color(0xFF1E293B)
                                            )
                                            Text(
                                                text = "Downloading: ${String.format("%.1f", gitHubDownloadedMb)} MB / ${String.format("%.1f", gitHubTotalMb)} MB (${(gitHubProgress!! * 100).toInt()}%)",
                                                color = Color(0xFF94A3B8),
                                                fontSize = 10.5.sp
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                haptics.successRipple()
                                                viewModel.downloadAndInstallGitHubApk(
                                                    context = context,
                                                    downloadUrl = newerRelease.apkDownloadUrl
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .heightIn(min = 46.dp)
                                                .testTag("about_download_install_apk_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF10D876),
                                                contentColor = Color(0xFF040814)
                                            )
                                        ) {
                                            Icon(Icons.Default.Download, null, modifier = Modifier.size(17.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isArabic) "تحميل وتثبيت التحديث (APK)" else "Download & Install Update",
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }

                            // Primary "Check for Updates" Button
                            Button(
                                onClick = {
                                    haptics.click()
                                    viewModel.checkForGitHubUpdates(context)
                                },
                                enabled = !isCheckingGitHub,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 46.dp)
                                    .testTag("about_check_for_updates_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ZynxCyanGlow,
                                    contentColor = Color(0xFF040814)
                                )
                            ) {
                                if (isCheckingGitHub) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color(0xFF040814),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isArabic) "جارٍ الاتصال بـ GitHub..." else "Connecting to GitHub...",
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isArabic) "التحقق من وجود تحديثات" else "Check for Updates",
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }

                    // Section Title
                    Text(
                        text = if (isArabic) "معلومات التطبيق والنظام" else "APP & SYSTEM SPECIFICATIONS",
                        color = ZynxCyanGlow,
                        fontFamily = OrbitronFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // =========================================================
                    // 2. INFO GRID CARDS (Exact 6 cards requested)
                    // =========================================================
                    // Row 1: App Name & Made For
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AboutAppInfoCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.AutoAwesome,
                            accent = ZynxCyanGlow,
                            label = if (isArabic) "اسم التطبيق" else "App Name",
                            value = "Rabbit AI",
                            subtitle = if (isArabic) "المساعد الذكي المتكامل" else "Flagship AI Copilot",
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "about_card_app_name"
                        )
                        AboutAppInfoCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Star,
                            accent = Color(0xFFFBBF24),
                            label = if (isArabic) "صُنع لـ" else "Made For",
                            value = "Rabbit Mobility",
                            subtitle = if (isArabic) "التنقل الذكي بمصر" else "Cairo Smart Mobility",
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "about_card_made_for"
                        )
                    }

                    // Row 2: OS Engine & Developer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AboutAppInfoCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Memory,
                            accent = ZynxVioletGlow,
                            label = if (isArabic) "محرك النظام" else "OS Engine",
                            value = "ZynxOS 3.0.0",
                            subtitle = "ColorOS 17 Liquid Glass",
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "about_card_os_engine"
                        )
                        AboutAppInfoCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Person,
                            accent = Color(0xFF10D876),
                            label = if (isArabic) "المطور" else "Developer",
                            value = "Mahmoud",
                            subtitle = if (isArabic) "مهندس النظام والمالك" else "Lead Architect & Owner",
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            testTag = "about_card_developer"
                        )
                    }

                    // Row 3: Android Compatibility ("Supports Android 11+")
                    AboutAppInfoCard(
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Default.Android,
                        accent = Color(0xFF10D876),
                        label = if (isArabic) "توافق أندرويد" else "Android Compatibility",
                        value = "Supports Android 11+",
                        subtitle = "Runtime API 30 to 36+ with Desugaring & Backward Fallbacks",
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        testTag = "about_card_android_compat"
                    )

                    // Row 4: Pro-locked "Early Access Beta Channel" Toggle
                    val isPro = billingState.isProEffective
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .springTouchBounce()
                            .clickable {
                                haptics.click()
                                if (isPro) {
                                    viewModel.setEarlyAccessBetaEnabled(!earlyAccessEnabled)
                                } else {
                                    viewModel.setTab(RabbitNavTab.PRO_SUBSCRIPTION)
                                }
                            }
                            .testTag("about_early_access_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = cardBg,
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.2.dp,
                            color = when {
                                isPro && earlyAccessEnabled -> Color(0xFF10D876)
                                isPro -> ZynxCyanGlow.copy(alpha = 0.55f)
                                else -> Color(0x55F59E0B)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isPro) Color(0x2200F0FF) else Color(0x24F59E0B)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPro) Icons.Default.AutoAwesome else Icons.Default.Lock,
                                        contentDescription = "Early Access Beta Channel",
                                        tint = if (isPro) ZynxCyanGlow else Color(0xFFFBBF24),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "قناة الوصول التجريبي المبكر" else "Early Access Beta Channel",
                                            color = textPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!isPro) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0x33F59E0B))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "PRO 🔒",
                                                    color = Color(0xFFFBBF24),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (isPro) {
                                            if (isArabic) "معاينات ZynxOS 4 التجريبية قبل الإطلاق الرسمي"
                                            else "Priority access to upcoming ZynxOS 4 updates"
                                        } else {
                                            if (isArabic) "ميزة حصرية لمشتركي Rabbit Mobility AI Pro"
                                            else "Included with Rabbit Mobility AI Pro"
                                        },
                                        color = textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Switch(
                                checked = isPro && earlyAccessEnabled,
                                onCheckedChange = { checked ->
                                    haptics.click()
                                    if (!viewModel.setEarlyAccessBetaEnabled(checked)) {
                                        viewModel.setTab(RabbitNavTab.PRO_SUBSCRIPTION)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF040814),
                                    checkedTrackColor = Color(0xFF10D876),
                                    uncheckedThumbColor = if (isPro) Color.White else Color(0xFFFBBF24),
                                    uncheckedTrackColor = Color(0xFF1E293B)
                                ),
                                modifier = Modifier.testTag("about_early_access_toggle")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun AboutAppInfoCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    subtitle: String,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    testTag: String
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(cardBg)
            .border(1.dp, accent.copy(alpha = 0.35f).let { if (cardBg == LightSurface) cardBorder else it }, RoundedCornerShape(22.dp))
            .padding(14.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
        }
        Text(
            text = label,
            color = textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = textPrimary,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = accent,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
