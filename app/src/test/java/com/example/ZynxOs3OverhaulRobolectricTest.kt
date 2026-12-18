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

        val vm = RabbitViewModel(app)
        assertFalse(vm.billingState.value.isProUser)
        assertFalse(vm.earlyAccessBetaEnabled.value)

        // Free user cannot enable Early Access
        assertFalse(vm.setEarlyAccessBetaEnabled(true))
        assertFalse(vm.earlyAccessBetaEnabled.value)

        vm.setTab(com.example.ui.RabbitNavTab.ABOUT_APP)
        assertEquals(com.example.ui.RabbitNavTab.ABOUT_APP, vm.currentTab.value)

        // Unlock Pro via valid Play purchase token -> unlocks Pro perks
        assertTrue(vm.onPurchaseSuccess("play_tok_pro_user_hide_ads"))
        assertTrue(vm.billingState.value.isProUser)
        assertTrue(vm.setEarlyAccessBetaEnabled(true))
        assertTrue(vm.earlyAccessBetaEnabled.value)

        // Verify OneOS GitHub Updater constants
        assertEquals(com.rabbitmobility.rabbitai.BuildConfig.VERSION_NAME, com.example.util.OneOsGitHubUpdater.CURRENT_VERSION)
        assertEquals("mahmoud-hooda-dev/Rabbit-AI", com.example.util.OneOsGitHubUpdater.GITHUB_REPO)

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

    @Test
    fun `markdown renderer parses headings bold bullets and avoids raw symbols`() {
        val markdownInput = """
            ### System Health Overview
            * **Battery**: RB-9000 is at 100% capacity
            * **Location**: AUC Gate
            - Ride cost is EGP 25
        """.trimIndent()

        val annotated = com.example.ui.screens.buildAiHighlightedAnnotatedText(markdownInput, isDark = true)
        val rendered = annotated.text

        // Verify raw # and ** are stripped and not visible to users
        assertFalse("Raw ### must be stripped", rendered.contains("###"))
        assertFalse("Raw ** must be stripped", rendered.contains("**"))
        assertFalse("Raw asterisk bullet must be replaced with neat bullet", rendered.contains("* "))

        // Verify clean headings and bullets are present
        assertTrue("Heading text must be preserved", rendered.contains("System Health Overview"))
        assertTrue("Bullet point must be formatted with •", rendered.contains("• Battery: RB-9000 is at 100% capacity"))
        assertTrue("Bullet point with dash must be formatted with •", rendered.contains("• Ride cost is EGP 25"))
        assertTrue("Spans must be applied for styling", annotated.spanStyles.isNotEmpty())
    }

    @Test
    fun `manifest has single launcher activity with no disambiguation dialog`() {
        val pm = app.packageManager
        val launchIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
            `package` = app.packageName
        }
        val resolveList = pm.queryIntentActivities(launchIntent, 0)
        assertEquals("Must have exactly one launcher activity to prevent 'Open with' dialog", 1, resolveList.size)
        assertEquals("com.example.MainActivity", resolveList[0].activityInfo.name)
    }

    @Test
    fun `drawer actions restore replay v21 entrance scene and opening splash`() {
        val vm = RabbitViewModel(app)

        // Dismiss intro and splash first
        vm.dismissVersion21Intro()
        vm.dismissSplashScreen()
        assertFalse(vm.showVersion21Intro.value)
        assertFalse(vm.showSplashScreen.value)

        // Replay Entrance Scene
        vm.replayVersion21Intro()
        assertTrue("showVersion21Intro should be true on replay", vm.showVersion21Intro.value)
        assertEquals(0, vm.introSlideIndex.value)

        // Replay Splash Animation
        vm.dismissVersion21Intro()
        vm.replaySplashScreen()
        assertTrue("showSplashScreen should be true on replay", vm.showSplashScreen.value)
    }

    @Test
    fun `oneos updater compares semantic versions and handles apk install safely`() {
        assertTrue(com.example.util.OneOsGitHubUpdater.isNewerVersion("3.1.0", "3.0.0"))
        assertTrue(com.example.util.OneOsGitHubUpdater.isNewerVersion("v4.0.0", "3.0.0"))
        assertTrue(com.example.util.OneOsGitHubUpdater.isNewerVersion("3.0.1", "3.0.0"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("3.0.0", "3.0.0"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("2.9.9", "3.0.0"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("v3.0.0-rc1", "3.0.0"))

        // Verify simulated release creation
        val simRelease = com.example.util.OneOsGitHubUpdater.createSimulatedRelease("v3.1.0")
        assertNotNull(simRelease)
        assertTrue(simRelease.isNewer)
        assertEquals("v3.1.0", simRelease.tagName)

        // Verify JSON release parsing selects first .apk asset and skips non-APK files
        val sampleJson = """
            {
              "tag_name": "v3.2.0",
              "name": "Rabbit AI 3.2.0",
              "body": "- Faster AI responses\n- Live auto-updater",
              "published_at": "2026-12-18T12:00:00Z",
              "assets": [
                {
                  "name": "SHA256SUMS.txt",
                  "size": 128,
                  "browser_download_url": "https://github.com/mahmoud-hooda-dev/Rabbit-AI/releases/download/v3.2.0/SHA256SUMS.txt"
                },
                {
                  "name": "Rabbit-AI-v3.2.0.apk",
                  "size": 25165824,
                  "browser_download_url": "https://github.com/mahmoud-hooda-dev/Rabbit-AI/releases/download/v3.2.0/Rabbit-AI-v3.2.0.apk"
                }
              ]
            }
        """.trimIndent()
        val parsed = com.example.util.OneOsGitHubUpdater.parseReleaseJson(sampleJson, currentVersion = "3.0")
        assertEquals("3.2.0", parsed.normalizedVersion)
        assertTrue(parsed.isNewer)
        assertEquals("Rabbit-AI-v3.2.0.apk", parsed.apkFileName)
        assertTrue(parsed.apkDownloadUrl!!.endsWith(".apk"))
        assertEquals("- Faster AI responses\n- Live auto-updater", parsed.changelog)

        // Safe install test with stub apk file
        val cacheDir = app.cacheDir
        val stubApk = java.io.File(cacheDir, "test_update_stub.apk").apply {
            writeBytes("PK\u0003\u0004StubApkContent".toByteArray())
        }
        // installApk should execute without crashing
        com.example.util.OneOsGitHubUpdater.installApk(app, stubApk)
    }
}
