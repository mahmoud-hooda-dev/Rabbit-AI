package com.example.ui.screens

import com.rabbitmobility.rabbitai.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding
import com.example.billing.RABBIT_PRO_PLANS
import com.example.billing.RabbitProPlan
import com.example.ui.RabbitViewModel
import com.example.ui.components.ByMahmoudHeroSpotlight
import com.example.ui.components.springTouchBounce
import com.example.ui.theme.ColorOs17LiquidWaveBackground
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.ui.theme.ZynxVioletGlow
import com.example.util.rememberLiquidHaptics

@Composable
fun RabbitProSubscriptionScreen(
    viewModel: RabbitViewModel,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val isArabic by viewModel.isArabic.collectAsState()
    val billingState by viewModel.billingState.collectAsState()
    val billingNotice by viewModel.billingNoticeBanner.collectAsState()
    val haptics = rememberLiquidHaptics()

    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary
    val accentCyan = if (isDark) ZynxCyanGlow else ZynxElectricBlue

    Box(modifier = modifier.fillMaxSize()) {
        ColorOs17LiquidWaveBackground(isDark = isDark, intensity = 0.95f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Liquid-Glass Pro Banner
                RealLiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    isDark = true,
                    shape = RoundedCornerShape(26.dp),
                    isHighlighted = true,
                    shadowElevation = 10.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceElevated)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_rabbit_pro_banner),
                            contentDescription = "Rabbit Mobility AI Pro",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .alpha(0.38f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xA6000000),
                                            Color(0xCC131314)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "ZYNXOS 3 • AI PRO",
                                        color = ZynxCyanGlow,
                                        fontFamily = OrbitronFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (billingState.isProEffective) Color(0x3310D876) else Color(0x33F59E0B)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("pro_status_pill")
                                ) {
                                    Text(
                                        text = if (billingState.isProEffective) {
                                            if (billingState.ownerPreviewProMode) "OWNER PREVIEW PRO ✓" else "PRO ACTIVE ✓"
                                        } else {
                                            if (isArabic) "الخطة المجانية" else "FREE TIER"
                                        },
                                        color = if (billingState.isProEffective) Color(0xFF10D876) else Color(0xFFFBBF24),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Text(
                                text = "Rabbit Mobility AI Pro",
                                color = Color.White,
                                fontFamily = OrbitronFontFamily,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Black
                            )

                            Text(
                                text = if (isArabic)
                                    "ذكاء أقوى مع نماذج Rabbit 4 و Rabbit Pro Max، تأثيرات الضبابية السائلة وموجة الماء الحية، بدون إعلانات Google Ads، ووصول مبكر لتحديثات ZynxOS."
                                else
                                    "Smarter Rabbit 4 & Rabbit Pro Max intelligence, live Liquid Blurry & Water Wave FX, zero Google Ads, and Early Access to ZynxOS updates.",
                                color = Color(0xFFE2E8F0),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )

                            ByMahmoudHeroSpotlight(
                                revealProgress = 1f,
                                underlineProgress = 1f,
                                isDark = true,
                                fontSize = 12.sp,
                                compactMode = true,
                                badgeText = "Made for Rabbit Mobility • By Mahmoud",
                                onFiveTaps = { viewModel.openOwnerPinStudioModal() }
                            )
                        }
                    }
                }

                // Live Google Play / Preview Billing Notice Banner
                AnimatedVisibility(visible = !billingNotice.isNullOrBlank()) {
                    RealLiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_billing_notice_banner"),
                        isDark = isDark,
                        shape = RoundedCornerShape(16.dp),
                        isHighlighted = true
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = accentCyan,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = billingNotice ?: "",
                                    color = textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "✕",
                                color = textSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .clickable { viewModel.clearBillingNoticeBanner() }
                                    .padding(6.dp)
                            )
                        }
                    }
                }

                // All 4 Rabbit Mobility AI Pro Perks & Flagship Models
                RealLiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    isDark = isDark,
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "مزايا ونماذج Rabbit Mobility AI Pro (4 مزايا حصرية)" else "All 4 Rabbit Mobility AI Pro Perks Included",
                            color = textPrimary,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )

                    listOf(
                        Triple(
                            "Rabbit 4 Helium / Carbon / Hydrogen • Pro Max",
                            if (isArabic) "تشمل جميع نماذج Rabbit 4 و Rabbit 3.5 Flash و Rabbit Pro Max (مجانية لفترة محدودة)" else "All 5 Rabbit AI models unlocked (free for a limited time)",
                            ZynxCyanGlow
                        ),
                        Triple(
                            if (isArabic) "تأثيرات الضبابية السائلة وموجة الماء الحية" else "Live Liquid Blurry & Water Wave FX",
                            if (isArabic) "ضبابية سائلة حية عالية السلاسة مع موجات مائية تفاعلية عند الإرسال" else "Deep frosted Liquid Blurry depth with app-native water wave ripples on every prompt",
                            ZynxElectricBlue
                        ),
                        Triple(
                            if (isArabic) "تجربة خالية تماماً من إعلانات Google Ads" else "Zero Google Ads",
                            if (isArabic) "إزالة وإخفاء شريط إعلانات AdMob من القائمة الجانبية بالكامل" else "Removes and destroys the side-menu AdMob banner completely",
                            Color(0xFF10D876)
                        ),
                        Triple(
                            if (isArabic) "وصول مبكر لتحديثات ZynxOS" else "Early Access to ZynxOS Updates",
                            if (isArabic) "معاينات ZynxOS 4 والمزايا التجريبية قبل الإطلاق العام" else "Beta channel priority previews for upcoming ZynxOS 4 releases",
                            ZynxVioletGlow
                        )
                    ).forEach { (perkTitle, desc, accent) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDark) SurfaceHighlight else LightSurfaceElevated)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        .background(accent.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (billingState.isProEffective) Icons.Default.CheckCircle else Icons.Default.Lock,
                                        contentDescription = perkTitle,
                                        tint = if (billingState.isProEffective) Color(0xFF10D876) else Color(0xFFF59E0B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = perkTitle,
                                        color = textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = desc,
                                        color = textSecondary,
                                        fontSize = 10.5.sp,
                                        maxLines = 2
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (billingState.isProEffective) Color(0x2810D876) else Color(0x28F59E0B)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (billingState.isProEffective) "ACTIVE ✓" else "PRO 🔒",
                                    color = if (billingState.isProEffective) Color(0xFF10D876) else Color(0xFFF59E0B),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    }
                }

                // Exact 5 Subscription Plans (EGP)
                Text(
                    text = if (isArabic) "اختر خطة الاشتراك (Google Play)" else "Choose Your Plan (Google Play Billing)",
                    color = textPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 2.dp)
                )

                RABBIT_PRO_PLANS.forEach { plan ->
                    ProPlanCard(
                        plan = plan,
                        isDark = isDark,
                        isArabic = isArabic,
                        isProUnlocked = billingState.isProEffective,
                        onSelectPlan = {
                            haptics.click()
                            viewModel.purchaseProSubscription(plan.id)
                        }
                    )
                }

                Text(
                    text = if (isArabic)
                        "تتم معالجة المدفوعات بأمان عبر Google Play Billing. لن يتم فتح ميزات Pro مجاناً إلا بعد تأكيد الشراء الفعلي."
                    else
                        "Payments are verified securely via Google Play Billing. Pro features unlock only upon verified purchase token confirmation.",
                    color = textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun ProPlanCard(
    plan: RabbitProPlan,
    isDark: Boolean,
    isArabic: Boolean,
    isProUnlocked: Boolean,
    onSelectPlan: () -> Unit
) {
    val badgeLabel = if (isArabic) plan.savingsBadgeAr else plan.savingsBadgeEn
    val priceDisplay = if (isArabic) plan.priceDisplayAr else plan.priceDisplayEn
    val breakdownText = if (isArabic) plan.breakdownAr else plan.breakdownEn
    val accentCyan = if (isDark) ZynxCyanGlow else ZynxElectricBlue

    RealLiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .springTouchBounce()
            .testTag("pro_plan_${plan.id}"),
        isDark = isDark,
        shape = RoundedCornerShape(22.dp),
        isHighlighted = plan.isBestValue,
        shadowElevation = if (plan.isBestValue) 10.dp else 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isArabic) plan.titleAr else plan.titleEn,
                            color = if (isDark) TextPrimary else LightTextPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Black
                        )
                        if (!badgeLabel.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (plan.isBestValue) accentCyan.copy(alpha = 0.20f)
                                        else Color(0x288B5CF6)
                                    )
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = badgeLabel,
                                    color = if (plan.isBestValue) accentCyan else if (isDark) Color(0xFFC084FC) else Color(0xFF7C3AED),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = priceDisplay,
                        color = accentCyan,
                        fontFamily = OrbitronFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (breakdownText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = breakdownText,
                            color = if (isDark) TextSecondary else LightTextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Button(
                    onClick = onSelectPlan,
                    enabled = !isProUnlocked,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (plan.isBestValue) accentCyan else ZynxElectricBlue,
                        contentColor = if (plan.isBestValue && isDark) Color(0xFF000000) else Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (isProUnlocked) Icons.Default.Verified else Icons.Default.RocketLaunch,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isProUnlocked -> if (isArabic) "مفعّل" else "Pro Active"
                            isArabic -> "اشترك"
                            else -> "Subscribe"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
