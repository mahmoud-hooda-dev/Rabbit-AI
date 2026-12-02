package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.billing.AndroidBillingBridge
import com.example.billing.RABBIT_PRO_PLANS
import com.example.data.ai.RabbitEnterpriseAiEngine
import com.example.data.remote.ZynxRemoteFeedService
import com.example.ui.RabbitViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ZynxOs3OverhaulRobolectricTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("zynx_pro_billing_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        app.getSharedPreferences("zynx_remote_feed_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        app.getSharedPreferences("rabbit_app_prefs", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun `pro subscription catalog matches exact 5 plans and prices`() {
        assertEquals(5, RABBIT_PRO_PLANS.size)

        val p1 = RABBIT_PRO_PLANS[0]
        assertEquals("rabbit_pro_1m", p1.id)
        assertEquals("29.99 EGP / month", p1.priceDisplayEn)

        val p3 = RABBIT_PRO_PLANS[1]
        assertEquals("rabbit_pro_3m", p3.id)
        assertEquals("60 EGP / 3 months", p3.priceDisplayEn)
        assertTrue(p3.breakdownEn.contains("20 EGP/mo"))
        assertTrue(p3.breakdownEn.contains("Save 33%"))

        val p6 = RABBIT_PRO_PLANS[2]
        assertEquals("rabbit_pro_6m", p6.id)
        assertEquals("114 EGP / 6 months", p6.priceDisplayEn)
        assertTrue(p6.breakdownEn.contains("19 EGP/mo"))
        assertTrue(p6.breakdownEn.contains("Save 37%"))

        val p12 = RABBIT_PRO_PLANS[3]
        assertEquals("rabbit_pro_12m", p12.id)
        assertEquals("252 EGP / 12 months", p12.priceDisplayEn)
        assertTrue(p12.breakdownEn.contains("21 EGP/mo"))
        assertTrue(p12.breakdownEn.contains("Save 30%"))

        val p24 = RABBIT_PRO_PLANS[4]
        assertEquals("rabbit_pro_24m", p24.id)
        assertEquals("300 EGP / 2 years", p24.priceDisplayEn)
        assertTrue(p24.breakdownEn.contains("12.50 EGP/mo"))
        assertTrue(p24.breakdownEn.contains("Save 58% Best Value"))
        assertTrue(p24.isBestValue)
    }

    @Test
    fun `billing bridge never fake-unlocks on click and gates Gemini 4 Carbon Hydrogen Oxygen`() {
        val vm = RabbitViewModel(app)
        assertFalse(vm.billingState.value.isProEffective)

        // Clicking a plan calls Samsung IAP startPayment -> remains locked until valid purchase confirmation
        val result = vm.purchaseProSubscription("rabbit_pro_24m")
        assertFalse(result.unlocked)
        assertTrue(result.launchedPlayBilling)
        assertTrue(result.messageEn.contains("Samsung Galaxy Store IAP"))
        assertFalse(vm.billingState.value.isProEffective)

        // Pro models remain locked for free users
        assertFalse(vm.selectAiModel(RabbitEnterpriseAiEngine.MODEL_CARBON_40))
        assertFalse(vm.selectAiModel(RabbitEnterpriseAiEngine.MODEL_HYDROGEN_40))
        assertFalse(vm.selectAiModel(RabbitEnterpriseAiEngine.MODEL_OXYGEN_40))

        // Standard Flash models remain unlocked for free users
        assertTrue(vm.selectAiModel(RabbitEnterpriseAiEngine.MODEL_FLASH_38))
        assertTrue(vm.selectAiModel(RabbitEnterpriseAiEngine.MODEL_FLASH_LITE_35))

        // Invalid token must not unlock
        assertFalse(vm.onPurchaseSuccess("bad"))
        assertFalse(vm.billingState.value.isProEffective)

        // Valid Google Play purchase token unlocks Pro and all 3 Gemini 4 tiers
        assertTrue(vm.onPurchaseSuccess("play_tok_valid_zynxos3_9988"))
        assertTrue(vm.billingState.value.isProEffective)
        assertTrue(vm.selectAiModel(RabbitEnterpriseAiEngine.MODEL_CARBON_40))
        assertTrue(vm.selectAiModel(RabbitEnterpriseAiEngine.MODEL_HYDROGEN_40))
        assertTrue(vm.selectAiModel(RabbitEnterpriseAiEngine.MODEL_OXYGEN_40))
    }

    @Test
    fun `owner pin 2514 modal and preview pro mode toggle work accurately`() {
        val vm = RabbitViewModel(app)
        assertFalse(vm.isOwnerPinUnlocked.value)
        assertFalse(vm.verifyOwnerStudioPin("0000"))
        assertFalse(vm.verifyOwnerStudioPin("2026"))
        assertFalse(vm.isOwnerPinUnlocked.value)

        assertTrue(vm.verifyOwnerStudioPin("2514"))
        assertTrue(vm.isOwnerPinUnlocked.value)

        // Preview Pro Mode temporarily unlocks Gemini 4 tiers for Owner testing
        vm.setOwnerPreviewProMode(true)
        assertTrue(vm.billingState.value.isProEffective)
        assertTrue(vm.selectAiModel(RabbitEnterpriseAiEngine.MODEL_HYDROGEN_40))

        // Disabling Preview Pro Mode re-locks Pro when there is no Play Store token
        vm.setOwnerPreviewProMode(false)
        assertFalse(vm.billingState.value.isProEffective)
        assertFalse(vm.selectAiModel(RabbitEnterpriseAiEngine.MODEL_CARBON_40))
    }

    @Test
    fun `remote feed json round-trip version check and owner publishing work offline`() {
        assertEquals("3.0.0", ZynxRemoteFeedService.CURRENT_VERSION)
        assertFalse(ZynxRemoteFeedService.isNewerVersion("3.0.0"))
        assertTrue(ZynxRemoteFeedService.isNewerVersion("4.0.0"))
        assertEquals("New Version Available: ZynxOS 4", ZynxRemoteFeedService.formatMajorOsTitle("4.0.0"))

        val vm = RabbitViewModel(app)
        val initialNewsCount = vm.remoteFeed.value.newsPosts.size
        val initialAdsCount = vm.remoteFeed.value.adBanners.size

        // Owner publishes a News post and an Online Ad
        vm.publishOwnerNewsPost(
            title = "ZynxOS 4 Early Preview Roadmap",
            body = "Testing dynamic HTTP news delivery without Firebase.",
            category = "Official News"
        )
        assertEquals(initialNewsCount + 1, vm.remoteFeed.value.newsPosts.size)
        assertEquals("Mahmoud • Owner", vm.remoteFeed.value.newsPosts.first().author)

        vm.publishOwnerOnlineAd(
            title = "Cairo Electric Fleet Promo",
            subtitle = "Get 20% off monthly scooters",
            imageUrl = "https://example.com/banner.jpg",
            targetUrl = "https://rabbitmobility.com",
            ctaLabel = "Ride Now"
        )
        assertEquals(initialAdsCount + 1, vm.remoteFeed.value.adBanners.size)

        // Before bumping version, no new update alert dialog
        assertNull(vm.updateAlertDialogFeed.value)

        // Owner updates bannerImageUrl and bumps latestVersion to 4.0.0
        vm.updateOwnerBannerAndVersion(
            bannerImageUrl = "https://example.com/zynxos4_liquid.png",
            latestVersion = "4.0.0",
            changelog = "ZynxOS 4 Liquid Glass Core & Faster Gemini 4 Carbon"
        )

        val gistJson = vm.buildCurrentGistJson()
        val reparsed = ZynxRemoteFeedService.parseFeedJson(gistJson)
        assertNotNull(reparsed)
        assertEquals("4.0.0", reparsed!!.latestVersion)
        assertEquals("https://example.com/zynxos4_liquid.png", reparsed.bannerImageUrl)
        assertEquals("ZynxOS 4 Early Preview Roadmap", reparsed.newsPosts.first().title)
        assertEquals("Cairo Electric Fleet Promo", reparsed.adBanners.first().title)

        // Check for Updates compares against CURRENT_VERSION (3.0.0) and raises update alert dialog
        assertTrue(vm.checkLocalOrRemoteUpdateNow())
        assertNotNull(vm.updateAlertDialogFeed.value)
        assertEquals("4.0.0", vm.updateAlertDialogFeed.value!!.latestVersion)
        assertEquals("New Version Available: ZynxOS 4", vm.updateCheckStatusBanner.value)

        vm.dismissUpdateAlertDialog()
        assertNull(vm.updateAlertDialogFeed.value)
    }

    @Test
    fun `about app route admob live banner id and all 4 pro perks are enforced`() {
        assertEquals("ca-app-pub-7279547113594480~3271363182", com.example.ads.RabbitAdMobConfig.APP_ID)
        assertEquals(
            "ca-app-pub-3940256099942544/6300978111",
            com.example.ads.RabbitAdMobConfig.resolveBannerAdUnitId(isDebug = true)
        )
        assertEquals(
            "ca-app-pub-7279547113594480/2241121033",
            com.example.ads.RabbitAdMobConfig.resolveBannerAdUnitId(isDebug = false)
        )

        val appInfo = app.packageManager.getApplicationInfo(
            app.packageName,
            android.content.pm.PackageManager.GET_META_DATA
        )
        assertEquals(
            "ca-app-pub-7279547113594480~3271363182",
            appInfo.metaData?.getString("com.google.android.gms.ads.APPLICATION_ID")
        )

        // Verify all 5 exclusive Edge Lighting Pro styles exist
        assertEquals(5, com.example.ui.components.EdgeLightingStyle.EXCLUSIVE_PRO_STYLES.size)

        val vm = RabbitViewModel(app)
        assertFalse(vm.billingState.value.isProUser)
        assertEquals(com.example.ui.components.EdgeLightingStyle.CLASSIC_CYAN, vm.edgeLightingStyle.value)
        assertFalse(vm.earlyAccessBetaEnabled.value)

        // Free user cannot select exclusive Pro Edge Lighting styles or enable Early Access
        assertFalse(vm.selectEdgeLightingStyle(com.example.ui.components.EdgeLightingStyle.AURORA_WAVE))
        assertEquals(com.example.ui.components.EdgeLightingStyle.CLASSIC_CYAN, vm.edgeLightingStyle.value)
        assertFalse(vm.setEarlyAccessBetaEnabled(true))
        assertFalse(vm.earlyAccessBetaEnabled.value)

        vm.setTab(com.example.ui.RabbitNavTab.ABOUT_APP)
        assertEquals(com.example.ui.RabbitNavTab.ABOUT_APP, vm.currentTab.value)

        // Unlock Pro via valid Play purchase token -> unlocks all 4 perks
        assertTrue(vm.onPurchaseSuccess("play_tok_pro_user_hide_ads"))
        assertTrue(vm.billingState.value.isProUser)
        assertTrue(vm.selectEdgeLightingStyle(com.example.ui.components.EdgeLightingStyle.CYBER_GOLD))
        assertEquals(com.example.ui.components.EdgeLightingStyle.CYBER_GOLD, vm.edgeLightingStyle.value)
        assertTrue(vm.setEarlyAccessBetaEnabled(true))
        assertTrue(vm.earlyAccessBetaEnabled.value)

        // Verify OneOS GitHub Updater constants
        assertEquals("3.0.0", com.example.util.OneOsGitHubUpdater.CURRENT_VERSION)
        assertEquals("YOUR_GITHUB_USERNAME/YOUR_REPO_NAME", com.example.util.OneOsGitHubUpdater.GITHUB_REPO)

        // Verify News & Community Likes and Comments
        val post = vm.remoteFeed.value.newsPosts.first()
        val initialLikes = post.likesCount
        vm.toggleLikePost(post.id)
        val updatedPost = vm.remoteFeed.value.newsPosts.first { it.id == post.id }
        assertEquals(initialLikes + 1, updatedPost.likesCount)
        assertTrue(updatedPost.isLikedByMe)

        val commentText = "Great launch for ZynxOS 3!"
        vm.addCommentToPost(post.id, commentText)
        val postWithComment = vm.remoteFeed.value.newsPosts.first { it.id == post.id }
        assertTrue(postWithComment.comments.any { it.text == commentText })
    }
}
