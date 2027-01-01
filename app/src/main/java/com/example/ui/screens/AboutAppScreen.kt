package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.RabbitNavTab
import com.example.ui.RabbitViewModel
import com.example.ui.components.RabbitBrandLogo
import com.example.ui.components.springTouchBounce
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.RabbitMint
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.ZynxCyanGlow
import com.example.util.OneOsGitHubUpdater
import com.example.util.rememberLiquidHaptics

private data class AboutPropertySpec(
    val propertyLabel: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String
)

/**
 * Compact OLED Liquid Glass "About App" Screen:
 * - Pure OLED #000000 canvas in Dark Mode & Mist #ECEEF2 in Light Mode (zero blue tint).
 * - Top Hero Header with subtle translucent Rabbit emblem watermark, frosted "Rabbit AI App · V3.0" pill,
 *   and compact "powered by ZynxOS 3 | By Mahmoud" headline (5-tap Owner PIN unlock preserved).
 * - Clean 2-column "APP PROPERTIES" Bento Grid of 8 compact Liquid Glass cards.
 * - GitHub OTA Update checker & Pro Early Access toggle preserved in matching compact Liquid Glass cards.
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
    val downloadedUpdateVersion by viewModel.downloadedUpdateVersion.collectAsState()
    val userBucket by viewModel.userBucket.collectAsState()

    val haptics = rememberLiquidHaptics()
    var ownerTapCount by remember { mutableIntStateOf(0) }
    val installedVersion = remember { OneOsGitHubUpdater.installedVersionName() }
    var notificationsEnabled by remember(context) {
        mutableStateOf(com.example.util.UpdateNotificationHelper.canPostNotifications(context))
    }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = granted || com.example.util.UpdateNotificationHelper.canPostNotifications(context)
    }

    // Automatically refresh latest published GitHub release whenever About App is opened
    LaunchedEffect(Unit) {
        notificationsEnabled = com.example.util.UpdateNotificationHelper.canPostNotifications(context)
        viewModel.maybeAutoCheckForUpdates(context, minIntervalMs = 30_000L)
    }

    val canvasBg = if (isDark) Color(0xFF000000) else LightBackground
    val textPrimary = if (isDark) Color(0xFFF1F3F4) else LightTextPrimary
    val textSecondary = if (isDark) Color(0xFF9AA0A6) else LightTextSecondary
    val cardBorderColor = if (isDark) Color(0x1FFFFFFF) else Color(0x1F131314)
    val cardBgColor = if (isDark) Color(0xD1131314) else Color(0xD9E4E7EC)
    val mintAccent = if (isDark) RabbitMint else Color(0xFF0D9458)

    val propertySpecs = remember(isArabic, isDark, installedVersion) {
        listOf(
            AboutPropertySpec(
                propertyLabel = "VERSION",
                title = OneOsGitHubUpdater.formatDisplayVersion(installedVersion),
                subtitle = if (isArabic) "إصدار أندرويد المثبت" else "Installed Android Build",
                icon = Icons.Default.AutoAwesome,
                accent = Color(0xFF10D876),
                testTag = "about_card_version"
            ),
            AboutPropertySpec(
                propertyLabel = "SYSTEM CORE",
                title = "ZynxOS 3.1.1",
                subtitle = if (isArabic) "معمارية الزجاج السائل" else "Liquid Glass Architecture",
                icon = Icons.Default.Layers,
                accent = Color(0xFF38BDF8),
                testTag = "about_card_os_engine"
            ),
            AboutPropertySpec(
                propertyLabel = "AI ENGINE",
                title = "Rabbit Multi-Model",
                subtitle = if (isArabic) "الصوت العصبي والبحث" else "Neural Voice & Search",
                icon = Icons.Default.Memory,
                accent = Color(0xFFA855F7),
                testTag = "about_card_ai_engine"
            ),
            AboutPropertySpec(
                propertyLabel = "CROSS-DEVICE",
                title = "PWA & Android Sync",
                subtitle = if (isArabic) "هواتف · أجهزة لوحية · كمبيوتر" else "Phones · Tablets · PC",
                icon = Icons.Default.Devices,
                accent = Color(0xFF06B6D4),
                testTag = "about_card_cross_device"
            ),
            AboutPropertySpec(
                propertyLabel = "ANDROID APP",
                title = "Android 12 – 17",
                subtitle = if (isArabic) "الخرائط وحاسبة المسار" else "Native Maps & Smart Route",
                icon = Icons.Default.PhoneAndroid,
                accent = Color(0xFF10B981),
                testTag = "about_card_android_compat"
            ),
            AboutPropertySpec(
                propertyLabel = "VOICE ENGINE",
                title = "Hey Rabbit",
                subtitle = if (isArabic) "أمر صوتي بدون استخدام اليدين" else "Hands-Free Wake Word",
                icon = Icons.Default.Mic,
                accent = Color(0xFFF59E0B),
                testTag = "about_card_voice_engine"
            ),
            AboutPropertySpec(
                propertyLabel = "DISPLAY MODE",
                title = "OLED #000000",
                subtitle = if (isArabic) "واجهة خالية من الأزرق" else "Zero Blue Tint UI",
                icon = Icons.Default.Contrast,
                accent = if (isDark) Color(0xFFE5E7EB) else Color(0xFF374151),
                testTag = "about_card_display_mode"
            ),
            AboutPropertySpec(
                propertyLabel = "CREATOR",
                title = "Mahmoud",
                subtitle = if (isArabic) "النسخة الرسمية لـ Rabbit AI" else "Rabbit AI Official",
                icon = Icons.Default.VerifiedUser,
                accent = Color(0xFF2CEAA3),
                testTag = "about_card_developer"
            )
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(canvasBg)
                .testTag("about_app_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // =========================================================
                    // 1. TOP HERO HEADER (Translucent Watermark + Compact Pill)
                    // =========================================================
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(cardBgColor)
                            .border(1.dp, cardBorderColor, RoundedCornerShape(22.dp))
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .testTag("about_hero_banner_card"),
                        contentAlignment = Alignment.Center
                    ) {
                        RabbitBrandLogo(
                            size = 112.dp,
                            framed = false,
                            animateGlow = false,
                            modifier = Modifier.alpha(if (isDark) 0.12f else 0.08f)
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isDark) Color(0x20FFFFFF) else Color(0x14131314))
                                    .border(0.6.dp, cardBorderColor, CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Rabbit AI App · V3.1.0",
                                    color = mintAccent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.3.sp
                                )
                            }

                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = textPrimary, fontWeight = FontWeight.Bold)) {
                                        append("powered by ZynxOS 3.1.1 | ")
                                    }
                                    withStyle(SpanStyle(color = mintAccent, fontWeight = FontWeight.ExtraBold)) {
                                        append("By Mahmoud")
                                    }
                                },
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 19.sp,
                                lineHeight = 24.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.pointerInput(Unit) {
                                    detectTapGestures {
                                        ownerTapCount++
                                        if (ownerTapCount >= 5) {
                                            ownerTapCount = 0
                                            viewModel.openOwnerPinStudioModal()
                                        }
                                    }
                                }
                            )

                            Text(
                                text = if (isArabic) {
                                    "مساعد ذكي متكيف بتصميم الزجاج السائل OLED للهواتف والأجهزة اللوحية والقابلة للطي."
                                } else {
                                    "Adaptive pure OLED Liquid Glass AI assistant built for phones, tablets, and foldables."
                                },
                                color = textSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // =========================================================
                    // 2. "APP PROPERTIES" 2-COLUMN BENTO GRID (8 Compact Cards)
                    // =========================================================
                    Text(
                        text = if (isArabic) "خصائص التطبيق" else "APP PROPERTIES",
                        color = textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        propertySpecs.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                pair.forEach { spec ->
                                    AboutPropertyBentoCard(
                                        spec = spec,
                                        cardBg = cardBgColor,
                                        borderColor = cardBorderColor,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // =========================================================
                    // 3. COMPACT OTA GITHUB UPDATE CHECKER CARD
                    // =========================================================
                    RealLiquidGlassSurface(
                        isDark = isDark,
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = if (isDark) 2.dp else 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val effectiveRepo = OneOsGitHubUpdater.getEffectiveRepo(context)
                            val hasNewRelease = gitHubRelease?.isNewer == true
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (isArabic) "تحديثات النظام (GitHub OTA)" else "Software Updates (OTA)",
                                        color = textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${OneOsGitHubUpdater.formatDisplayVersion(OneOsGitHubUpdater.installedVersionName())} (Build ${OneOsGitHubUpdater.installedVersionCode()}) · Bucket #$userBucket · $effectiveRepo",
                                        color = textSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (hasNewRelease) RabbitMint.copy(alpha = 0.18f)
                                            else (if (isDark) Color(0x18FFFFFF) else Color(0x12131314))
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (hasNewRelease) "NEW UPDATE" else "OFFICIAL",
                                        color = if (hasNewRelease) mintAccent else textSecondary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            if (!gitHubStatusMsg.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isDark) Color(0x1600F0FF) else Color(0x140284C7))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = gitHubStatusMsg!!,
                                        color = if (isDark) ZynxCyanGlow else Color(0xFF0369A1),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            val newerRelease = gitHubRelease?.takeIf { it.isNewer }
                            if (newerRelease != null) {
                                val isAlreadyDownloaded = remember(newerRelease.updateKey, downloadedUpdateVersion) {
                                    downloadedUpdateVersion == newerRelease.updateKey ||
                                        OneOsGitHubUpdater.getDownloadedApkForVersion(
                                            context,
                                            newerRelease.updateKey
                                        ) != null
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(RabbitMint.copy(alpha = 0.14f))
                                        .clickable {
                                            haptics.click()
                                            viewModel.openUpdateDialog()
                                        }
                                        .padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = newerRelease.title,
                                            color = textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = newerRelease.tagName,
                                            color = mintAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isDark) Color(0x1FFFFFFF) else Color(0x14131314))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (isArabic) {
                                                    "إطلاق ${newerRelease.rolloutPercent}%"
                                                } else {
                                                    "Rollout ${newerRelease.rolloutPercent}%"
                                                },
                                                color = mintAccent,
                                                fontSize = 9.5.sp,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (!newerRelease.isEligibleForBucket(userBucket)) {
                                            Text(
                                                text = if (isArabic) {
                                                    "فحص يدوي يتجاوز التدرج"
                                                } else {
                                                    "Manual check bypasses rollout"
                                                },
                                                color = textSecondary,
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Text(
                                        text = newerRelease.changelog,
                                        color = textSecondary,
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (gitHubProgress != null) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            LinearProgressIndicator(
                                                progress = { gitHubProgress!! },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = mintAccent,
                                                trackColor = textSecondary.copy(alpha = 0.25f)
                                            )
                                            Text(
                                                text = "Downloading: ${String.format(java.util.Locale.US, "%.1f", gitHubDownloadedMb)} MB / ${String.format(java.util.Locale.US, "%.1f", gitHubTotalMb)} MB (${(gitHubProgress!! * 100).toInt()}%)",
                                                color = textSecondary,
                                                fontSize = 10.sp
                                            )
                                        }
                                    } else {
                                        val hasApkUrl = !newerRelease.apkDownloadUrl.isNullOrBlank()
                                        val hasHtmlUrl = !newerRelease.htmlUrl.isNullOrBlank()
                                        if (hasApkUrl || hasHtmlUrl) {
                                            Button(
                                                onClick = {
                                                    haptics.successRipple()
                                                    if (hasApkUrl) {
                                                        viewModel.downloadAndInstallGitHubApk(
                                                            context = context,
                                                            downloadUrl = newerRelease.apkDownloadUrl
                                                        )
                                                    } else if (hasHtmlUrl) {
                                                        runCatching {
                                                            context.startActivity(
                                                                Intent(Intent.ACTION_VIEW, newerRelease.htmlUrl!!.toUri())
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .heightIn(min = 42.dp)
                                                    .testTag("about_download_install_apk_button"),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RabbitMint,
                                                    contentColor = Color(0xFF042F1A)
                                                )
                                            ) {
                                                Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = when {
                                                        !hasApkUrl -> if (isArabic) "فتح صفحة الإصدار على GitHub" else "Open Release on GitHub"
                                                        isAlreadyDownloaded -> if (isArabic) "تثبيت التحديث" else "Install Update"
                                                        else -> if (isArabic) "تحديث الآن (APK)" else "Update Now"
                                                    },
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (!notificationsEnabled) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isDark) Color(0x18F59E0B) else Color(0x16D97706))
                                        .clickable {
                                            haptics.click()
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                com.example.util.AppBackgroundResetGuard.suppressNextReset()
                                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                runCatching {
                                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                    }
                                                    context.startActivity(intent)
                                                }
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("about_enable_update_notifications_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Enable update notifications",
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isArabic) {
                                            "تفعيل إشعارات التحديثات التلقائية"
                                        } else {
                                            "Enable automatic update notifications"
                                        },
                                        color = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    haptics.click()
                                    viewModel.checkForGitHubUpdates(context, silent = false)
                                },
                                enabled = !isCheckingGitHub,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 42.dp)
                                    .testTag("about_check_for_updates_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color(0xFF282A2C) else Color(0xFF1F1F1F),
                                    contentColor = Color.White
                                )
                            ) {
                                if (isCheckingGitHub) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isArabic) "جارٍ الاتصال بـ GitHub..." else "Checking GitHub...",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isArabic) "التحقق من وجود تحديثات" else "Check for Updates",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // =========================================================
                    // 4. PRO-LOCKED "EARLY ACCESS BETA CHANNEL" TOGGLE
                    // =========================================================
                    val isPro = billingState.isProEffective
                    RealLiquidGlassSurface(
                        isDark = isDark,
                        shape = RoundedCornerShape(18.dp),
                        isHighlighted = isPro && earlyAccessEnabled,
                        shadowElevation = if (isDark) 2.dp else 6.dp,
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
                            .testTag("about_early_access_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        .background(if (isPro) RabbitMint.copy(alpha = 0.16f) else Color(0x24F59E0B)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPro) Icons.Default.AutoAwesome else Icons.Default.Lock,
                                        contentDescription = "Early Access Beta Channel",
                                        tint = if (isPro) mintAccent else Color(0xFFFBBF24),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "قناة الوصول التجريبي" else "Early Access Beta",
                                            color = textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!isPro) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(Color(0x30F59E0B))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = "PRO",
                                                    color = Color(0xFFFBBF24),
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (isPro) {
                                            if (isArabic) "معاينات ZynxOS القادمة" else "Priority ZynxOS preview builds"
                                        } else {
                                            if (isArabic) "ميزة حصرية لمشتركي Pro" else "Included with Rabbit AI Pro"
                                        },
                                        color = textSecondary,
                                        fontSize = 10.sp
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
                                    checkedThumbColor = Color(0xFF131314),
                                    checkedTrackColor = RabbitMint,
                                    uncheckedThumbColor = if (isPro) Color.White else Color(0xFFFBBF24),
                                    uncheckedTrackColor = if (isDark) Color(0xFF282A2C) else Color(0xFFE4E7EC)
                                ),
                                modifier = Modifier.testTag("about_early_access_toggle")
                            )
                        }
                    }

                    // Replay Launch Intro Card
                    RealLiquidGlassSurface(
                        isDark = isDark,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.click()
                                viewModel.setTab(RabbitNavTab.ADVISOR)
                                viewModel.replayVersion21Intro()
                            }
                            .testTag("about_replay_intro_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        .background(Color(0xFF00E5FF).copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Replay Intro",
                                        tint = Color(0xFF00E5FF),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (isArabic) "إعادة تشغيل المقدمة" else "Replay Intro",
                                        color = textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isArabic) "معاينة حركة اكتمال التحديث · ZynxOS 3.1.1" else "Preview Update Complete · ZynxOS 3.1.1 animation",
                                        color = textSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun AboutPropertyBentoCard(
    spec: AboutPropertySpec,
    cardBg: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(12.dp)
            .testTag(spec.testTag),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(spec.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.propertyLabel,
                    tint = spec.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = spec.propertyLabel,
                color = textSecondary,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                maxLines = 1
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = spec.title,
                color = textPrimary,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = spec.subtitle,
                color = textSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
