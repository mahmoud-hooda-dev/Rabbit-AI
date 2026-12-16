package com.example.ads

import android.content.Context
import android.os.Build
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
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

import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextMuted
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighlight
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.compose.runtime.collectAsState

object RabbitAdMobConfig {
    const val APP_ID = "ca-app-pub-7279547113594480~3271363182"
    const val PROD_BANNER_UNIT_ID = "ca-app-pub-7279547113594480/2241121033"
    const val TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

    @Volatile
    private var initialized = false

    private val _isSdkReady = MutableStateFlow(false)
    val isSdkReady: StateFlow<Boolean> = _isSdkReady.asStateFlow()

    fun resolveBannerAdUnitId(isDebug: Boolean = BuildConfig.DEBUG): String =
        if (isDebug) TEST_BANNER_UNIT_ID else PROD_BANNER_UNIT_ID

    fun ensureInitialized(context: Context) {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            initialized = true
            runCatching {
                MobileAds.initialize(context.applicationContext) {
                    _isSdkReady.value = true
                }
            }.onFailure {
                initialized = false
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
    isDrawerOpen: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (isProUser) return

    val context = LocalContext.current
    val isPreviewOrTest = LocalInspectionMode.current ||
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    val isSdkReady by RabbitAdMobConfig.isSdkReady.collectAsState()
    val adUnitId = remember { RabbitAdMobConfig.resolveBannerAdUnitId() }
    var isAdLoaded by remember { mutableStateOf(false) }

    var hasDrawerOpenedOnce by remember { mutableStateOf(isDrawerOpen) }
    LaunchedEffect(isDrawerOpen) {
        if (isDrawerOpen) hasDrawerOpenedOnce = true
    }

    LaunchedEffect(context, isPreviewOrTest, hasDrawerOpenedOnce) {
        if (!isPreviewOrTest && hasDrawerOpenedOnce) {
            RabbitAdMobConfig.ensureInitialized(context)
        }
    }

    val shouldMountAdView = !isPreviewOrTest && hasDrawerOpenedOnce && isSdkReady
    val adView = remember(context, adUnitId, shouldMountAdView) {
        if (!shouldMountAdView) {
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

    LaunchedEffect(adView, isDrawerOpen) {
        adView?.let { view ->
            runCatching {
                if (isDrawerOpen) view.resume() else view.pause()
            }
        }
    }

    DisposableEffect(adView) {
        onDispose {
            adView?.let { view ->
                runCatching {
                    view.adListener = object : AdListener() {}
                    view.pause()
                    (view.parent as? ViewGroup)?.removeView(view)
                    view.destroy()
                }
            }
        }
    }

    val slotBg = if (isDark) SurfaceElevated else LightSurfaceElevated
    val mutedColor = if (isDark) TextMuted else LightTextMuted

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
                .background(slotBg),
            contentAlignment = Alignment.Center
        ) {
            if (!isAdLoaded) {
                Text(
                    text = "Ad • Google AdMob (320×50)",
                    color = mutedColor,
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

/**
 * Clean, subtle, dismissible banner ad container for News & Community and Eco Audit screens ONLY.
 * Hidden when [isProUser] is true or once the user taps the dismiss button.
 */
@Composable
fun DismissibleScreenAdBanner(
    isProUser: Boolean,
    isDark: Boolean,
    testTag: String = "screen_dismissible_ad_banner",
    modifier: Modifier = Modifier
) {
    if (isProUser) return
    var isDismissed by remember { mutableStateOf(false) }
    if (isDismissed) return

    val context = LocalContext.current
    val isPreviewOrTest = LocalInspectionMode.current ||
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    val isSdkReady by RabbitAdMobConfig.isSdkReady.collectAsState()
    val adUnitId = remember { RabbitAdMobConfig.resolveBannerAdUnitId() }
    var isAdLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(context, isPreviewOrTest) {
        if (!isPreviewOrTest) {
            RabbitAdMobConfig.ensureInitialized(context)
        }
    }

    val shouldMountAdView = !isPreviewOrTest && isSdkReady
    val adView = remember(context, adUnitId, shouldMountAdView) {
        if (!shouldMountAdView) {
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
            adView?.let { view ->
                runCatching {
                    view.adListener = object : AdListener() {}
                    view.pause()
                    (view.parent as? ViewGroup)?.removeView(view)
                    view.destroy()
                }
            }
        }
    }

    val mutedColor = if (isDark) TextMuted else LightTextMuted

    RealLiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        isDark = isDark,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sponsored • Google AdMob",
                    color = mutedColor,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                androidx.compose.material3.TextButton(
                    onClick = { isDismissed = true },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("${testTag}_dismiss")
                ) {
                    Text(
                        text = "Dismiss ✕",
                        color = mutedColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(320.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDark) SurfaceHighlight else LightSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!isAdLoaded) {
                    Text(
                        text = "Ad • Rabbit Mobility Partner Slot (320×50)",
                        color = mutedColor,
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
}

