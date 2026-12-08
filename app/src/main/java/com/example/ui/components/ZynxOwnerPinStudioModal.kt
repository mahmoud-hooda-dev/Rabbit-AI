package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.RabbitViewModel
import com.example.ui.theme.ColorOs17LiquidWaveBackground
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.rememberLiquidHaptics

/**
 * Clean PIN-Protected Owner Studio Modal (PIN: 2514, opened via 5 taps on "By Mahmoud").
 * Features ONLY two focused sections:
 * 1. News & Ads Editor
 * 2. ZynxOS System Update (with Deploy & Publish Locally + Copy Full JSON for GitHub Gist)
 */
@Composable
fun ZynxOwnerPinStudioModal(
    viewModel: RabbitViewModel,
    onClose: () -> Unit
) {
    val haptics = rememberLiquidHaptics()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val isArabic by viewModel.isArabic.collectAsState()
    val isUnlocked by viewModel.isOwnerPinUnlocked.collectAsState()
    val billingState by viewModel.billingState.collectAsState()
    val remoteFeed by viewModel.remoteFeed.collectAsState()

    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    // Section 1: News & Ads Editor state
    var newsTitle by remember { mutableStateOf("") }
    var newsBody by remember { mutableStateOf("") }
    var newsCategory by remember { mutableStateOf("Official News") }

    var adTitle by remember { mutableStateOf("") }
    var adSubtitle by remember { mutableStateOf("") }
    var adImageUrl by remember { mutableStateOf("") }
    var adTargetUrl by remember { mutableStateOf("zynxos://pro-plans") }
    var adCtaLabel by remember { mutableStateOf("Explore") }

    // Section 2: ZynxOS System Update state
    var bannerImageUrlInput by remember(remoteFeed.bannerImageUrl) { mutableStateOf(remoteFeed.bannerImageUrl) }
    var latestVersionInput by remember(remoteFeed.latestVersion) { mutableStateOf(remoteFeed.latestVersion) }
    var changelogInput by remember(remoteFeed.changelog) { mutableStateOf(remoteFeed.changelog) }
    var githubRepoInput by remember { mutableStateOf(com.example.util.OneOsGitHubUpdater.getEffectiveRepo(context)) }

    var actionFeedback by remember { mutableStateOf<String?>(null) }

    BackHandler { onClose() }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
                }
                .testTag("owner_pin_studio_modal"),
            color = Color(0xFF040814)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ColorOs17LiquidWaveBackground(isDark = true, intensity = 0.85f)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .imePadding()
                        .widthIn(max = 640.dp)
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    // Top Header Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x28FBBF24))
                                    .border(1.dp, Color(0xFFFBBF24), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = if (isArabic) "استوديو المالك" else "Owner Studio",
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isArabic) "استوديو المالك" else "Owner Studio",
                                    color = Color.White,
                                    fontFamily = OrbitronFontFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = if (isArabic) {
                                        "ZynxOS 3 • الأخبار والإعلانات وتحديثات النظام"
                                    } else {
                                        "ZynxOS 3 • Live News, Ads & System Updates"
                                    },
                                    color = ZynxCyanGlow,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("owner_pin_modal_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isArabic) "إغلاق استوديو المالك" else "Close Owner Studio",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (!isUnlocked) {
                        // PIN Gate View (PIN: 2514)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xEB0B142A))
                                .border(
                                    1.3.dp,
                                    Brush.horizontalGradient(listOf(ZynxCyanGlow, ZynxVioletGlow)),
                                    RoundedCornerShape(22.dp)
                                )
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = if (isArabic) "رمز التحقق مطلوب" else "PIN Required",
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isArabic) "أدخل رمز المالك السري" else "Enter Owner PIN",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (isArabic) {
                                    "إدارة محرر الأخبار والإعلانات وتحديثات نظام ZynxOS وتصدير ملف JSON لـ GitHub Gist."
                                } else {
                                    "Access News & Ads Editor, ZynxOS System Update publishing, and GitHub Gist JSON export."
                                },
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp
                            )

                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = {
                                    pinInput = it
                                    pinError = null
                                },
                                label = { Text(if (isArabic) "رمز المالك" else "Owner PIN") },
                                placeholder = { Text(if (isArabic) "أدخل الرمز المكون من 4 أرقام" else "Enter 4-digit PIN") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("owner_pin_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ZynxCyanGlow,
                                    unfocusedBorderColor = Color(0xFF334155),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            if (pinError != null) {
                                Text(
                                    text = pinError!!,
                                    color = Color(0xFFEF4444),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Button(
                                onClick = {
                                    haptics.click()
                                    if (viewModel.verifyOwnerStudioPin(pinInput)) {
                                        pinInput = ""
                                        pinError = null
                                    } else {
                                        pinError = if (isArabic) {
                                            "رمز PIN غير صحيح. تم رفض الدخول."
                                        } else {
                                            "Incorrect PIN. Access denied."
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("owner_pin_unlock_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ZynxCyanGlow,
                                    contentColor = Color(0xFF040814)
                                )
                            ) {
                                Text(
                                    text = if (isArabic) "فتح استوديو المالك" else "Unlock Owner Studio",
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    } else {
                        // Unlocked Owner Studio Controls — ONLY TWO SECTIONS
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (!actionFeedback.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x2810D876))
                                        .border(1.dp, Color(0xFF10D876), RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = actionFeedback!!,
                                        color = Color(0xFF10D876),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // =========================================================
                            // SECTION 1: News & Ads Editor
                            // =========================================================
                            OwnerSectionShell(
                                title = if (isArabic) "1. محرر الأخبار والإعلانات" else "1. News & Ads Editor",
                                testTag = "owner_section_news_ads"
                            ) {
                                Text(
                                    text = if (isArabic) "نشر خبر رسمي" else "Official News Post",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                StudioTextField(
                                    value = newsTitle,
                                    onValueChange = { newsTitle = it },
                                    label = if (isArabic) "عنوان الخبر" else "News Headline",
                                    placeholder = if (isArabic) "مثال: إطلاق ZynxOS 4" else "e.g. ZynxOS 4 Neural Preview"
                                )
                                StudioTextField(
                                    value = newsBody,
                                    onValueChange = { newsBody = it },
                                    label = if (isArabic) "محتوى الخبر" else "News Body",
                                    placeholder = if (isArabic) "اكتب الخبر باسم محمود • المالك..." else "Write announcement for Mahmoud • Owner...",
                                    singleLine = false
                                )
                                StudioTextField(
                                    value = newsCategory,
                                    onValueChange = { newsCategory = it },
                                    label = if (isArabic) "التصنيف" else "Category Tag",
                                    placeholder = "Official News"
                                )
                                Button(
                                    onClick = {
                                        haptics.successRipple()
                                        viewModel.publishOwnerNewsPost(newsTitle, newsBody, newsCategory)
                                        actionFeedback = if (isArabic) {
                                            "تم نشر الخبر في مركز الأخبار محلياً ✓"
                                        } else {
                                            "Published News Post to Local Feed ✓"
                                        }
                                        newsTitle = ""
                                        newsBody = ""
                                    },
                                    enabled = newsTitle.isNotBlank() && newsBody.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 46.dp)
                                        .testTag("owner_publish_news_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ZynxElectricBlue,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.Newspaper, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isArabic) "نشر الخبر الآن" else "Publish News Post",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(Color(0x2400F0FF))
                                )
                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = if (isArabic) "إعلان ترويجي أونلاين" else "Online Promo Ad Banner",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                StudioTextField(
                                    value = adTitle,
                                    onValueChange = { adTitle = it },
                                    label = if (isArabic) "عنوان الإعلان" else "Ad Title",
                                    placeholder = if (isArabic) "مثال: عرض Pro لمدة سنتين — 12.50 ج.م/شهرياً" else "e.g. 2-Year Pro Bundle — 12.50 EGP/mo"
                                )
                                StudioTextField(
                                    value = adSubtitle,
                                    onValueChange = { adSubtitle = it },
                                    label = if (isArabic) "الوصف المختصر" else "Ad Subtitle",
                                    placeholder = if (isArabic) "وفر 58% مع Rabbit Mobility AI Pro" else "Save 58% with Rabbit Mobility AI Pro"
                                )
                                StudioTextField(
                                    value = adImageUrl,
                                    onValueChange = { adImageUrl = it },
                                    label = if (isArabic) "رابط صورة الإعلان (اختياري)" else "Ad Banner Image URL (Optional)",
                                    placeholder = "https://..."
                                )
                                StudioTextField(
                                    value = adTargetUrl,
                                    onValueChange = { adTargetUrl = it },
                                    label = if (isArabic) "رابط التوجيه" else "Click Target URL",
                                    placeholder = "zynxos://pro-plans or https://..."
                                )
                                StudioTextField(
                                    value = adCtaLabel,
                                    onValueChange = { adCtaLabel = it },
                                    label = if (isArabic) "نص الزر" else "CTA Button Text",
                                    placeholder = "Explore"
                                )
                                Button(
                                    onClick = {
                                        haptics.successRipple()
                                        viewModel.publishOwnerOnlineAd(
                                            title = adTitle,
                                            subtitle = adSubtitle,
                                            imageUrl = adImageUrl,
                                            targetUrl = adTargetUrl,
                                            ctaLabel = adCtaLabel
                                        )
                                        actionFeedback = if (isArabic) {
                                            "تم نشر الإعلان في التغذية المحلية ✓"
                                        } else {
                                            "Published Online Ad Banner to Local Feed ✓"
                                        }
                                        adTitle = ""
                                        adSubtitle = ""
                                    },
                                    enabled = adTitle.isNotBlank() && adSubtitle.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 46.dp)
                                        .testTag("owner_publish_ad_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ZynxVioletGlow,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.Campaign, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isArabic) "نشر الإعلان" else "Publish Online Ad",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // =========================================================
                            // SECTION 2: ZynxOS System Update
                            // =========================================================
                            OwnerSectionShell(
                                title = if (isArabic) "2. تحديث نظام ZynxOS" else "2. ZynxOS System Update",
                                testTag = "owner_section_system_update"
                            ) {
                                // Inline Owner Pro Preview Testing Toggle
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x1600F0FF))
                                        .border(1.dp, Color(0x3300F0FF), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isArabic) "وضع معاينة Pro للمالك" else "Preview Pro Mode",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isArabic) {
                                                "تفعيل جميع مزايا Rabbit Mobility AI Pro لاختبار المالك"
                                            } else {
                                                "Test Gemini 4 Carbon/Hydrogen/Oxygen, 5 Edge styles & ad-free UI"
                                            },
                                            color = Color(0xFF94A3B8),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    Switch(
                                        checked = billingState.ownerPreviewProMode,
                                        onCheckedChange = { enabled ->
                                            haptics.click()
                                            viewModel.setOwnerPreviewProMode(enabled)
                                            actionFeedback = if (enabled) {
                                                if (isArabic) "تم تفعيل وضع معاينة Pro ✓" else "Preview Pro Mode ON — Pro perks unlocked"
                                            } else {
                                                if (isArabic) "تم إيقاف وضع معاينة Pro" else "Preview Pro Mode OFF — Standard Free gating restored"
                                            }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color(0xFF040814),
                                            checkedTrackColor = ZynxCyanGlow
                                        ),
                                        modifier = Modifier.testTag("owner_preview_pro_switch")
                                    )
                                }

                                StudioTextField(
                                    value = bannerImageUrlInput,
                                    onValueChange = { bannerImageUrlInput = it },
                                    label = if (isArabic) "رابط صورة بانر التحديث" else "Update Banner Image URL",
                                    placeholder = "https://.../banner.png"
                                )
                                StudioTextField(
                                    value = latestVersionInput,
                                    onValueChange = { latestVersionInput = it },
                                    label = if (isArabic) "أحدث إصدار ZynxOS" else "Remote Latest Version",
                                    placeholder = "4.0.0"
                                )
                                StudioTextField(
                                    value = githubRepoInput,
                                    onValueChange = { githubRepoInput = it },
                                    label = if (isArabic) "مستودع GitHub للتحديثات (OTA Repo)" else "GitHub OTA Repository (owner/repo)",
                                    placeholder = "YOUR_GITHUB_USERNAME/YOUR_REPO_NAME"
                                )
                                StudioTextField(
                                    value = changelogInput,
                                    onValueChange = { changelogInput = it },
                                    label = if (isArabic) "سجل التغييرات والتحديثات" else "Release Changelog",
                                    placeholder = if (isArabic) "ما الجديد في هذا الإصدار..." else "What's new in this update...",
                                    singleLine = false
                                )

                                OutlinedButton(
                                    onClick = {
                                        haptics.click()
                                        latestVersionInput = "4.0.0"
                                        changelogInput = if (isArabic) {
                                            "تحديث ZynxOS 4 Liquid Glass + Gemini 4 Carbon & Oxygen Turbo وأنماط إضاءة حواف Pro."
                                        } else {
                                            "ZynxOS 4 Next-Gen Liquid Glass + Gemini 4 Carbon & Oxygen Turbo."
                                        }
                                        viewModel.updateOwnerBannerAndVersion(
                                            bannerImageUrl = bannerImageUrlInput,
                                            latestVersion = "4.0.0",
                                            changelog = changelogInput
                                        )
                                        actionFeedback = if (isArabic) {
                                            "تم تجهيز الإصدار 4.0.0 (ZynxOS 4) ✓"
                                        } else {
                                            "Version bumped to 4.0.0 (ZynxOS 4) ✓"
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 44.dp)
                                        .testTag("owner_bump_v4_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ZynxCyanGlow)
                                ) {
                                    Icon(Icons.Default.SystemUpdate, null, tint = ZynxCyanGlow, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isArabic) "ترقية سريعة إلى 4.0.0" else "Prepare ZynxOS 4.0.0 Update",
                                        color = ZynxCyanGlow,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        haptics.successRipple()
                                        viewModel.simulateGitHubUpdate("v3.1.0")
                                        actionFeedback = if (isArabic) {
                                            "تمت محاكاة تحديث v3.1.0 بنجاح! راجع شاشة 'حول التطبيق' لتجربة التحميل والتثبيت ✓"
                                        } else {
                                            "Simulated v3.1.0 OTA release ready in About App screen ✓"
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 44.dp)
                                        .testTag("owner_simulate_ota_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFF10D876))
                                ) {
                                    Icon(Icons.Default.Download, null, tint = Color(0xFF10D876), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isArabic) "تجربة محاكاة التحديث (v3.1.0 OTA)" else "Test OTA Update Flow (Simulate v3.1.0)",
                                        color = Color(0xFF10D876),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Primary Local Deploy & Publish Button
                                Button(
                                    onClick = {
                                        haptics.successRipple()
                                        if (newsTitle.isNotBlank() && newsBody.isNotBlank()) {
                                            viewModel.publishOwnerNewsPost(newsTitle, newsBody, newsCategory)
                                            newsTitle = ""
                                            newsBody = ""
                                        }
                                        if (adTitle.isNotBlank()) {
                                            viewModel.publishOwnerOnlineAd(
                                                title = adTitle,
                                                subtitle = adSubtitle,
                                                imageUrl = adImageUrl,
                                                targetUrl = adTargetUrl,
                                                ctaLabel = adCtaLabel
                                            )
                                            adTitle = ""
                                            adSubtitle = ""
                                        }
                                        viewModel.setCustomGitHubRepo(context, githubRepoInput)
                                        viewModel.updateOwnerBannerAndVersion(
                                            bannerImageUrl = bannerImageUrlInput,
                                            latestVersion = latestVersionInput,
                                            changelog = changelogInput
                                        )
                                        viewModel.publishNewUpdate(latestVersionInput, changelogInput)
                                        actionFeedback = if (isArabic) {
                                            "تم النشر محلياً وتحديث الإصدار v$latestVersionInput ✓"
                                        } else {
                                            "Deployed & Published Locally (v$latestVersionInput) ✓"
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .testTag("owner_deploy_local_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF10D876),
                                        contentColor = Color(0xFF040814)
                                    )
                                ) {
                                    Icon(Icons.Default.Publish, null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isArabic) "نشر وتطبيق التغييرات محلياً" else "Deploy & Publish Locally",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }

                                Text(
                                    text = if (isArabic) {
                                        "ينسخ ملف JSON الكامل لتحديث الأخبار والإعلانات وإصدار ZynxOS 4 عالمياً عبر GitHub Gist (REMOTE_FEED_URL)."
                                    } else {
                                        "Copies the complete JSON feed so you can paste it into your public GitHub Gist (REMOTE_FEED_URL) to push live news, ads, and ZynxOS 4 updates worldwide."
                                    },
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )

                                // Copy Full JSON for GitHub Gist Button
                                Button(
                                    onClick = {
                                        haptics.successRipple()
                                        viewModel.updateOwnerBannerAndVersion(
                                            bannerImageUrl = bannerImageUrlInput,
                                            latestVersion = latestVersionInput,
                                            changelog = changelogInput
                                        )
                                        val json = viewModel.buildCurrentGistJson()
                                        clipboard.setText(AnnotatedString(json))
                                        actionFeedback = if (isArabic) {
                                            "تم نسخ JSON الكامل لـ GitHub Gist (${json.length} حرف) ✓"
                                        } else {
                                            "Copied Full JSON for GitHub Gist (${json.length} chars) ✓"
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .testTag("owner_copy_json_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ZynxCyanGlow,
                                        contentColor = Color(0xFF040814)
                                    )
                                ) {
                                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isArabic) "نسخ JSON الكامل لـ GitHub Gist" else "Copy Full JSON for GitHub Gist",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerSectionShell(
    title: String,
    testTag: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xEB0B142A))
            .border(1.dp, Color(0x3800F0FF), RoundedCornerShape(18.dp))
            .padding(14.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            color = ZynxCyanGlow,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
        content()
    }
}

@Composable
private fun StudioTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { Text(placeholder, color = Color(0xFF64748B), fontSize = 12.sp) },
        singleLine = singleLine,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZynxCyanGlow,
            unfocusedBorderColor = Color(0xFF334155),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        )
    )
}
