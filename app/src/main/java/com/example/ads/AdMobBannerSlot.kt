package com.example.ads

import android.content.Context
import android.os.Build
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rabbitmobility.rabbitai.BuildConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds

object RabbitAdMobConfig {
    const val APP_ID = "ca-app-pub-7279547113594480~3271363182"
    const val PROD_BANNER_UNIT_ID = "ca-app-pub-7279547113594480/2241121033"
    const val TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

    @Volatile
    private var initialized = false

    fun resolveBannerAdUnitId(isDebug: Boolean = BuildConfig.DEBUG): String =
        if (isDebug) TEST_BANNER_UNIT_ID else PROD_BANNER_UNIT_ID

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            runCatching {
                MobileAds.initialize(context.applicationContext)
                initialized = true
            }
        }
    }
}

/**
 * Compact 320x50 Google AdMob banner slot for the bottom of the side drawer.
 * Completely hidden and destroyed when [isProUser] is true ("Rabbit Mobility AI Pro" removes all Google Ads).
 */
@Composable
fun DrawerAdMobBannerSlot(
    isProUser: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    if (isProUser) return

    val context = LocalContext.current
    val isPreviewOrTest = LocalInspectionMode.current ||
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    val adUnitId = remember { RabbitAdMobConfig.resolveBannerAdUnitId() }
    var isAdLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(context, isPreviewOrTest) {
        if (!isPreviewOrTest) {
            RabbitAdMobConfig.ensureInitialized(context)
        }
    }

    val adView = remember(context, adUnitId, isPreviewOrTest) {
        if (isPreviewOrTest) {
            null
        } else {
            runCatching {
                AdView(context).apply {
                    setAdSize(AdSize.BANNER)
                    this.adUnitId = adUnitId
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            isAdLoaded = true
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isAdLoaded = false
                        }
                    }
                    loadAd(AdRequest.Builder().build())
                }
            }.getOrNull()
        }
    }

    DisposableEffect(adView) {
        adView?.let { runCatching { it.resume() } }
        onDispose {
            adView?.let {
                runCatching {
                    it.adListener = object : AdListener() {}
                    it.pause()
                    it.destroy()
                }
            }
        }
    }

    val slotBg = if (isDark) Color(0xFF0A1224) else Color(0xFFEFF4FB)
    val slotBorder = if (isDark) Color(0x3338BDF8) else Color(0x440284C7)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .testTag("drawer_admob_banner_slot"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(320.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(slotBg)
                .border(0.8.dp, slotBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!isAdLoaded) {
                Text(
                    text = "Ad • Google AdMob (320×50)",
                    color = Color(0xFF64748B),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (adView != null) {
                AndroidView(
                    factory = { adView },
                    modifier = Modifier
                        .width(320.dp)
                        .height(50.dp)
                )
            }
        }
    }
}
