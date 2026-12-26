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
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Publish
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.RabbitViewModel
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextMuted
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.rememberLiquidHaptics

/**
 * Clean Owner Studio Window & Navigation Tab Content.
 * Keeps ONLY two sections:
 * 1. News & Ads Editor
 * 2. ZynxOS System Update (Deploy & Publish Locally + Copy Full JSON for GitHub Gist)
 */
@Composable
fun OwnerStudioWindow(
    viewModel: RabbitViewModel,
    onClose: () -> Unit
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
            .testTag("owner_studio_window"),
        color = Color.Transparent
    ) {
        OwnerStudioContent(viewModel = viewModel, onClose = onClose)
    }
}

@Composable
fun OwnerStudioContent(
    viewModel: RabbitViewModel,
    onClose: (() -> Unit)? = null
) {
    val isArabic by viewModel.isArabic.collectAsState()
    val billingState by viewModel.billingState.collectAsState()
    val remoteFeed by viewModel.remoteFeed.collectAsState()
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberLiquidHaptics()
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val bgGradient = if (isDark) listOf(SurfaceDark, Color(0xFF0A0A0B), SurfaceElevated)
    else listOf(LightBackground, LightSurfaceElevated, Color(0xFFDCE0E6))

    val cardBg = if (isDark) SurfaceElevated else LightSurfaceElevated
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val textMuted = if (isDark) TextMuted else LightTextMuted
    val borderColor = if (isDark) Color(0x28FFFFFF) else LightBorder

    // Section 1: News & Ads Editor
    var newsTitle by remember { mutableStateOf("") }
    var newsBody by remember { mutableStateOf("") }
    var newsCategory by remember { mutableStateOf("Official News") }

    var adTitle by remember { mutableStateOf("") }
    var adSubtitle by remember { mutableStateOf("") }
    var adImageUrl by remember { mutableStateOf("") }
    var adTargetUrl by remember { mutableStateOf("zynxos://pro-plans") }
    var adCtaLabel by remember { mutableStateOf("Explore") }

    // Section 2: ZynxOS System Update
    var bannerImageUrlInput by remember(remoteFeed.bannerImageUrl) { mutableStateOf(remoteFeed.bannerImageUrl) }
    var latestVersionInput by remember(remoteFeed.latestVersion) { mutableStateOf(remoteFeed.latestVersion) }
    var changelogInput by remember(remoteFeed.changelog) { mutableStateOf(remoteFeed.changelog) }

    var actionFeedback by remember { mutableStateOf<String?>(null) }

    BackHandler { onClose?.invoke() }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(bgGradient))
                .then(
                    if (onClose != null) Modifier.statusBarsPadding().displayCutoutPadding().navigationBarsPadding().imePadding()
                    else Modifier.imePadding()
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        RabbitBrandLogo(
                            size = 38.dp,
                            framed = true,
                            animateGlow = true
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isArabic) "استوديو المالك" else "Owner Studio",
                                    color = textPrimary,
                                    fontFamily = OrbitronFontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFBBF24))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "ZynxOS 3",
                                        color = Color(0xFF111111),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = if (isArabic) {
                                    "محرر الأخبار والإعلانات وتحديثات ZynxOS العالمية"
                                } else {
                                    "News & Ads Editor + Global ZynxOS System Update"
                                },
                                color = textMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (onClose != null) {
                        IconButton(
                            onClick = {
                                haptics.lightTick()
                                onClose()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(cardBg)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isArabic) "إغلاق" else "Close",
                                tint = textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!actionFeedback.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x2810D876))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = actionFeedback!!,
                                color = if (isDark) Color(0xFF10D876) else Color(0xFF047857),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // =========================================================
                    // SECTION 1: News & Ads Editor
                    // =========================================================
                    RealLiquidGlassSurface(
                        isDark = isDark,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_window_section_news_ads")
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "1. محرر الأخبار والإعلانات" else "1. News & Ads Editor",
                            color = Color(0xFFFBBF24),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            text = if (isArabic) "نشر خبر رسمي" else "Official News Post",
                            color = textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        OwnerInputField(
                            value = newsTitle,
                            onValueChange = { newsTitle = it },
                            label = if (isArabic) "عنوان الخبر" else "News Headline",
                            placeholder = if (isArabic) "مثال: إطلاق ZynxOS 4" else "e.g. ZynxOS 4 Neural Preview",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor
                        )
                        OwnerInputField(
                            value = newsBody,
                            onValueChange = { newsBody = it },
                            label = if (isArabic) "محتوى الخبر" else "News Body",
                            placeholder = if (isArabic) "اكتب الخبر باسم محمود • المالك..." else "Write announcement for Mahmoud • Owner...",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor,
                            singleLine = false
                        )
                        OwnerInputField(
                            value = newsCategory,
                            onValueChange = { newsCategory = it },
                            label = if (isArabic) "التصنيف" else "Category Tag",
                            placeholder = "Official News",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor
                        )
                        Button(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                haptics.successRipple()
                                viewModel.publishOwnerNewsPost(newsTitle, newsBody, newsCategory)
                                actionFeedback = if (isArabic) {
                                    "تم نشر الخبر محلياً ✓"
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
                                .heightIn(min = 46.dp),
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

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(borderColor)
                        )

                        Text(
                            text = if (isArabic) "إعلان ترويجي أونلاين" else "Online Promo Ad Banner",
                            color = textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        OwnerInputField(
                            value = adTitle,
                            onValueChange = { adTitle = it },
                            label = if (isArabic) "عنوان الإعلان" else "Ad Title",
                            placeholder = if (isArabic) "مثال: عرض Pro لمدة سنتين — 12.50 ج.م/شهرياً" else "e.g. 2-Year Pro Bundle — 12.50 EGP/mo",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor
                        )
                        OwnerInputField(
                            value = adSubtitle,
                            onValueChange = { adSubtitle = it },
                            label = if (isArabic) "الوصف المختصر" else "Ad Subtitle",
                            placeholder = if (isArabic) "وفر 58% مع Rabbit Mobility AI Pro" else "Save 58% with Rabbit Mobility AI Pro",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor
                        )
                        OwnerInputField(
                            value = adImageUrl,
                            onValueChange = { adImageUrl = it },
                            label = if (isArabic) "رابط صورة الإعلان (اختياري)" else "Ad Banner Image URL (Optional)",
                            placeholder = "https://...",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor
                        )
                        OwnerInputField(
                            value = adTargetUrl,
                            onValueChange = { adTargetUrl = it },
                            label = if (isArabic) "رابط التوجيه" else "Click Target URL",
                            placeholder = "zynxos://pro-plans or https://...",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor
                        )
                        OwnerInputField(
                            value = adCtaLabel,
                            onValueChange = { adCtaLabel = it },
                            label = if (isArabic) "نص الزر" else "CTA Button Text",
                            placeholder = "Explore",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor
                        )
                        Button(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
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
                                .heightIn(min = 46.dp),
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
                    }

                    // =========================================================
                    // SECTION 2: ZynxOS System Update
                    // =========================================================
                    RealLiquidGlassSurface(
                        isDark = isDark,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_window_section_system_update")
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "2. تحديث نظام ZynxOS" else "2. ZynxOS System Update",
                            color = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDark) SurfaceHighlight else Color(0x140284C7))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "وضع معاينة Pro للمالك" else "Preview Pro Mode",
                                    color = textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isArabic) {
                                        "تجربة Rabbit Pro Max والزجاج السائل وموجات الماء وإخفاء الإعلانات"
                                    } else {
                                        "Test all 4 Rabbit Mobility AI Pro perks as Owner"
                                    },
                                    color = textSecondary,
                                    fontSize = 10.5.sp
                                )
                            }
                            Switch(
                                checked = billingState.ownerPreviewProMode,
                                onCheckedChange = { enabled ->
                                    haptics.click()
                                    viewModel.setOwnerPreviewProMode(enabled)
                                    actionFeedback = if (enabled) {
                                        if (isArabic) "تم تفعيل وضع معاينة Pro ✓" else "Preview Pro Mode ON ✓"
                                    } else {
                                        if (isArabic) "تم إيقاف وضع معاينة Pro" else "Preview Pro Mode OFF"
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF000000),
                                    checkedTrackColor = ZynxCyanGlow
                                )
                            )
                        }

                        OwnerInputField(
                            value = bannerImageUrlInput,
                            onValueChange = { bannerImageUrlInput = it },
                            label = if (isArabic) "رابط صورة بانر التحديث" else "Update Banner Image URL",
                            placeholder = "https://.../banner.png",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor
                        )
                        OwnerInputField(
                            value = latestVersionInput,
                            onValueChange = { latestVersionInput = it },
                            label = if (isArabic) "أحدث إصدار ZynxOS" else "Remote Latest Version",
                            placeholder = "4.0.0",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor
                        )
                        OwnerInputField(
                            value = changelogInput,
                            onValueChange = { changelogInput = it },
                            label = if (isArabic) "سجل التغييرات والتحديثات" else "Release Changelog",
                            placeholder = if (isArabic) "ما الجديد في هذا الإصدار..." else "What's new in this update...",
                            textPrimary = textPrimary,
                            textMuted = textMuted,
                            borderColor = borderColor,
                            singleLine = false
                        )

                        Button(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                haptics.click()
                                latestVersionInput = "4.0.0"
                                changelogInput = if (isArabic) {
                                    "تحديث ZynxOS 4 Liquid Glass + Rabbit 4 Helium, Carbon, Hydrogen & Rabbit Pro Max."
                                } else {
                                    "ZynxOS 4 Next-Gen Liquid Glass + Rabbit 4 Helium, Carbon, Hydrogen & Rabbit Pro Max."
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
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0x2200F0FF),
                                contentColor = ZynxCyanGlow
                            )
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

                        Button(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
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
                                .testTag("owner_window_deploy_local_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF10D876),
                                contentColor = Color(0xFF042F1A)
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

                        Button(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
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
                                .testTag("owner_window_copy_json_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZynxCyanGlow,
                                contentColor = Color(0xFF1F1F1F)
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
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun OwnerInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    textPrimary: Color,
    textMuted: Color,
    borderColor: Color,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { Text(placeholder, color = textMuted, fontSize = 12.sp) },
        singleLine = singleLine,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZynxCyanGlow,
            unfocusedBorderColor = borderColor,
            focusedTextColor = textPrimary,
            unfocusedTextColor = textPrimary
        )
    )
}
