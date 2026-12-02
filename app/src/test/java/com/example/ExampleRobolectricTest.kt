package com.example

import android.content.Context
import com.rabbitmobility.rabbitai.R
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.RabbitEnterpriseAiEngine
import com.example.data.mobility.RabbitZoneCatalog
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun readStringFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Rabbit AI", appName)
    }

    @Test
    fun rabbitZoneCatalogContainsCairoAndGizaHubs() {
        val hubs = RabbitZoneCatalog.hubs
        assertTrue("Should have registered Cairo & Giza hubs", hubs.isNotEmpty())
        assertTrue("Should have AUC New Cairo Hub", hubs.any { it.name.contains("AUC") })
        assertTrue("Should have Sheikh Zayed Hub", hubs.any { it.name.contains("Arkan") })
    }

    @Test
    fun rabbitAiEngineExposesGemini4HydrogenAndDisplayNames() {
        assertEquals("Gemini 4.0 Hydrogen", RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_HYDROGEN_40))
        assertEquals("Gemini 3.8 Flash", RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_FLASH_38))
        assertEquals("Gemini 4.0 Argon", RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_ARGON_40))
        assertEquals("Gemini 3.5 Flash Lite", RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_FLASH_LITE_35))
        assertEquals("Nano Banana 2.1 Image", RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_IMAGE_NANO_BANANA))
        assertEquals("FLUX.1 HD Studio", RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_IMAGE_FLUX_SCHNELL))
    }

    @Test
    fun imageGenerationIntentDetectionAndToggleWork() {
        val engine = RabbitEnterpriseAiEngine()
        assertTrue(engine.isImageGenerationIntent("Generate an image of a neon scooter in Cairo"))
        assertTrue(engine.isImageGenerationIntent("Make a pic of a futuristic city"))
        assertTrue(engine.isImageGenerationIntent("صمم صورة لسكوتر رابيت في القاهرة"))
        org.junit.Assert.assertFalse(engine.isImageGenerationIntent("What is the current scooter battery health?"))

        assertEquals(
            "Error 404: Head to the Instagram Rabbit AI account and report.. Use code: 2514.",
            RabbitEnterpriseAiEngine.IMAGE_ERROR_REPORT_MESSAGE
        )
        assertTrue(RabbitEnterpriseAiEngine.isQuotaOrBillingError(IllegalStateException("Quota exceeded for free_tier limit: 0")))
        assertTrue(RabbitEnterpriseAiEngine.isQuotaOrBillingError(IllegalStateException("HTTP 429 RESOURCE_EXHAUSTED")))
        org.junit.Assert.assertFalse(RabbitEnterpriseAiEngine.isQuotaOrBillingError(IllegalStateException("Socket closed")))

        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.RabbitViewModel(context)
        org.junit.Assert.assertFalse(vm.isImageGenMode.value)
        vm.toggleImageGenMode()
        assertTrue(vm.isImageGenMode.value)
        vm.setImageGenMode(false)
        org.junit.Assert.assertFalse(vm.isImageGenMode.value)
    }

    @Test
    fun ownerMasterCredentialsVerification() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.RabbitViewModel(context)

        // Owner password should reject wrong passwords and accept 2882011Mm
        assertTrue("Password '2882011Mm' should unlock owner credentials", vm.verifyOwnerPassword("2882011Mm"))
        org.junit.Assert.assertFalse("Old or wrong password should be denied", vm.verifyOwnerPassword("2514"))
        org.junit.Assert.assertFalse("Wrong password should be denied", vm.verifyOwnerPassword("123456"))
        assertEquals("mahmouddodda2011mm@gmail.com", vm.googleAccount.value.email)
        assertTrue(vm.googleAccount.value.isOwner)
    }

    @Test
    fun firstInstallIntroTransitionsToSplashAndSlidesBoundsWork() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val gatePrefs = context.getSharedPreferences("rabbit_install_gate", Context.MODE_PRIVATE)
        gatePrefs.edit().clear().commit()

        val vm = com.example.ui.RabbitViewModel(context)

        // Fresh install shows v3.0 intro first, then launches splash on dismissal ("Home")
        assertTrue("First install should display v3.0 intro", vm.showVersion21Intro.value)
        org.junit.Assert.assertFalse("Splash should wait until v3.0 intro finishes on first install", vm.showSplashScreen.value)
        assertEquals("v3.0", vm.appConfig.value.version)
        assertEquals(0, vm.introSlideIndex.value)
        vm.setIntroSlideIndex(99)
        assertEquals(5, vm.introSlideIndex.value)
        org.junit.Assert.assertFalse(vm.nextIntroSlide())

        vm.dismissVersion21Intro(launchSplash = true)
        org.junit.Assert.assertFalse(vm.showVersion21Intro.value)
        assertTrue(vm.isVersion21IntroShown.value)
        assertTrue("Pressing Home should launch the Rabbit line splash animation", vm.showSplashScreen.value)

        // Subsequent launch on same install skips v3.0 intro and plays opening splash directly
        val relaunchVm = com.example.ui.RabbitViewModel(context)
        org.junit.Assert.assertFalse("Relaunch on same install must not re-show one-time intro", relaunchVm.showVersion21Intro.value)
        assertTrue("Relaunch should always play the app opening animation", relaunchVm.showSplashScreen.value)

        // Simulating a new APK installation/update (updated lastUpdateTime) auto-launches v3.0 intro once again
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)
        @Suppress("DEPRECATION")
        val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        pkgInfo.lastUpdateTime = 1799999999000L
        shadowPm.installPackage(pkgInfo)

        val updatedInstallVm = com.example.ui.RabbitViewModel(context)
        assertTrue("New APK install/update must auto-launch V3.0 Changes once", updatedInstallVm.showVersion21Intro.value)
        org.junit.Assert.assertFalse(updatedInstallVm.showSplashScreen.value)

        // Default model should be upgraded frontier model (not deprecated 1.5/2.x)
        assertEquals(RabbitEnterpriseAiEngine.MODEL_FLASH_38, vm.appConfig.value.aiModel)
    }

    @Test
    fun aiTextHighlightingEngineGeneratesAnnotatedHighlights() {
        val sampleText = "Unit RB-8492 is at AUC Gate with 100% battery and EGP 20 referral credit."
        val annotated = com.example.ui.screens.buildAiHighlightedAnnotatedText(sampleText, isDark = true)
        assertNotNull(annotated)
        assertTrue("Annotated string should contain base text", annotated.text == sampleText)
        assertTrue("Annotated string should contain span styles for highlights", annotated.spanStyles.isNotEmpty())
    }

    @Test
    fun v30HomeScreenStyleAndEdgeAuroraPersist() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefs = context.getSharedPreferences("rabbit_app_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val vm = com.example.ui.RabbitViewModel(context)
        assertEquals(com.example.ui.HomeScreenStyle.COMMAND_GRID, vm.homeScreenStyle.value)
        assertTrue(vm.edgeLightingEnabled.value)

        vm.setHomeScreenStyle(com.example.ui.HomeScreenStyle.EXECUTIVE)
        vm.setEdgeLighting(false)

        // Reload and verify SharedPreferences persistence
        val reloaded = com.example.ui.RabbitViewModel(context)
        assertEquals(com.example.ui.HomeScreenStyle.EXECUTIVE, reloaded.homeScreenStyle.value)
        org.junit.Assert.assertFalse(reloaded.edgeLightingEnabled.value)
    }

    @Test
    fun v30CustomerSupportFaqSearchZeroLatencyAndTabsWork() {
        val allFaqs = com.example.ui.screens.SupportFaqCatalog.filter("", isArabic = false)
        assertTrue("Expected non-empty Support FAQ catalog", allFaqs.size >= 4)

        val code2514Results = com.example.ui.screens.SupportFaqCatalog.filter("2514", isArabic = false)
        assertEquals(1, code2514Results.size)
        assertEquals("faq_image_404", code2514Results.first().id)

        val arabicVoiceResults = com.example.ui.screens.SupportFaqCatalog.filter("الصوتي", isArabic = true)
        assertTrue(arabicVoiceResults.any { it.id == "faq_voice_mic" })

        val gpsResults = com.example.ui.screens.SupportFaqCatalog.filter("GPS", isArabic = false)
        assertTrue(gpsResults.any { it.id == "faq_gps_end_ride" })

        val noneResults = com.example.ui.screens.SupportFaqCatalog.filter("zzzz_nonexistent_topic", isArabic = false)
        assertTrue(noneResults.isEmpty())

        assertTrue(com.example.ui.RabbitNavTab.entries.contains(com.example.ui.RabbitNavTab.SUPPORT))
    }

    @Test
    fun v30ImageStudioControlsAndRemixWork() {
        assertEquals("Nano Banana Pro 4K", RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_IMAGE_PRO))
        assertEquals(8, com.example.data.ai.ImageArtStyle.entries.size)
        assertEquals(5, com.example.data.ai.ImageAspectRatio.entries.size)
        assertEquals(2, com.example.data.ai.ImageQualityTier.entries.size)

        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.RabbitViewModel(context)

        assertEquals(com.example.data.ai.ImageArtStyle.AUTO, vm.imageArtStyle.value)
        assertEquals(com.example.data.ai.ImageAspectRatio.SQUARE_1_1, vm.imageAspectRatio.value)
        assertEquals(com.example.data.ai.ImageQualityTier.FAST, vm.imageQualityTier.value)

        vm.setImageArtStyle(com.example.data.ai.ImageArtStyle.CYBERPUNK)
        vm.setImageAspectRatio(com.example.data.ai.ImageAspectRatio.WIDE_16_9)
        vm.setImageQualityTier(com.example.data.ai.ImageQualityTier.PRO)

        assertEquals(com.example.data.ai.ImageArtStyle.CYBERPUNK, vm.imageArtStyle.value)
        assertEquals(1280, vm.imageAspectRatio.value.fluxWidth)
        assertEquals(720, vm.imageAspectRatio.value.fluxHeight)
        assertTrue(vm.imageQualityTier.value.useProModel)

        val sampleBmp = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        vm.attachBitmapForRemix(sampleBmp)
        assertTrue(vm.isImageGenMode.value)
        assertEquals(1, vm.attachedImages.value.size)
    }

    @Test
    fun v30LiveTelemetryAndDiagnosisOptimizationWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.RabbitViewModel(context)

        val beforeCost = vm.analyticsState.value.costSavedUsd
        val beforeTokens = vm.analyticsState.value.tokensProcessed
        vm.tickLiveAnalytics()
        val afterAnalytics = vm.analyticsState.value
        assertTrue("Cost saved should increase during live ticks", afterAnalytics.costSavedUsd >= beforeCost)
        assertTrue("Tokens processed should increase during live ticks", afterAnalytics.tokensProcessed > beforeTokens)

        // Verify diagnosis & optimization transition cleanly through to Complete
        org.junit.Assert.assertFalse(vm.diagnosisState.value.isComplete)
        vm.startAppOptimizationDiagnosis(durationSeconds = 4, tickMs = 10L)

        val mainLooperShadow = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        var attempts = 0
        while (!vm.diagnosisState.value.isComplete && attempts < 60) {
            mainLooperShadow.idleFor(java.time.Duration.ofMillis(20))
            kotlinx.coroutines.delay(10L)
            mainLooperShadow.idle()
            attempts++
        }

        val finalDiag = vm.diagnosisState.value
        assertTrue("Diagnosis should reach Complete state", finalDiag.isComplete)
        org.junit.Assert.assertFalse("Diagnosis should no longer be running after completion", finalDiag.isRunning)
        assertEquals(1f, finalDiag.progress)
        assertEquals(0, finalDiag.remainingSeconds)
        assertEquals("Complete", finalDiag.statusEn)
    }

    @Test
    fun sideButtonLocatorDetectsOemAndRotatesCoordinates() {
        val samsungPortrait = com.example.util.SideButtonLocator.detectPortraitPlacement("Samsung", "SM-S928B")
        assertEquals(com.example.util.ScreenEdge.RIGHT, samsungPortrait.edge)
        assertTrue(samsungPortrait.edgeFraction > 0.35f)

        val pixelPortrait = com.example.util.SideButtonLocator.detectPortraitPlacement("Google", "Pixel 9 Pro")
        assertEquals(com.example.util.ScreenEdge.RIGHT, pixelPortrait.edge)
        assertTrue("Pixel power button is positioned higher than Samsung", pixelPortrait.edgeFraction < samsungPortrait.edgeFraction)

        val landscape90 = com.example.util.SideButtonLocator.rotatePlacement(samsungPortrait, android.view.Surface.ROTATION_90)
        assertEquals(com.example.util.ScreenEdge.TOP, landscape90.edge)
        assertEquals(samsungPortrait.edgeFraction, landscape90.edgeFraction, 0.001f)

        val portrait180 = com.example.util.SideButtonLocator.rotatePlacement(samsungPortrait, android.view.Surface.ROTATION_180)
        assertEquals(com.example.util.ScreenEdge.LEFT, portrait180.edge)
        assertEquals(1f - samsungPortrait.edgeFraction, portrait180.edgeFraction, 0.001f)

        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.util.SideButtonLocator.saveCalibration(context, com.example.util.ScreenEdge.LEFT, 0.55f)
        val resolved = com.example.util.SideButtonLocator.resolvePlacement(context)
        assertEquals(com.example.util.ScreenEdge.LEFT, resolved.edge)
        assertEquals(0.55f, resolved.edgeFraction, 0.001f)
        com.example.util.SideButtonLocator.resetCalibration(context)
    }

    @Test
    fun assistantRoleHelperAndVoiceSanitizationWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("rabbit_assistant_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        assertTrue(com.example.util.AssistantRoleHelper.shouldShowDownloadAssistantPrompt(context))
        com.example.util.AssistantRoleHelper.markAssistantPromptHandled(context)
        org.junit.Assert.assertFalse(com.example.util.AssistantRoleHelper.shouldShowDownloadAssistantPrompt(context))

        val guide = com.example.util.AssistantRoleHelper.getSideButtonGuideText(isArabic = false, manufacturer = "samsung")
        assertTrue(guide.contains("Side button"))

        val tts = com.example.util.GamingTtsManager(context)
        val spoken = tts.cleanMarkdownForHumanSpeech("### **Hello!** 🚀 Speed is `25 km/h` and cost is 20 EGP.", isArabic = false)
        assertEquals("Hello! Speed is 25 kilometers per hour and cost is 20 Egyptian pounds.", spoken)
        tts.shutdown()

        assertTrue(com.example.util.AiVoiceProfile.ECHO.pitch < com.example.util.AiVoiceProfile.SHIMMER.pitch)

        val samsungIntents = com.example.util.AssistantRoleHelper.createDefaultAssistantSettingsIntents(
            manufacturer = "samsung",
            newTask = false
        )
        assertEquals(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS, samsungIntents.first().action)

        val pixelIntents = com.example.util.AssistantRoleHelper.createDefaultAssistantSettingsIntents(
            manufacturer = "Google",
            newTask = false
        )
        assertEquals(android.provider.Settings.ACTION_VOICE_INPUT_SETTINGS, pixelIntents.first().action)

        var launchedAction: String? = null
        val opened = com.example.util.AssistantRoleHelper.openDefaultAssistantSettingsPage(context) { intent ->
            launchedAction = intent.action
        }
        assertTrue(opened)
        assertTrue(
            launchedAction == android.provider.Settings.ACTION_VOICE_INPUT_SETTINGS ||
                launchedAction == android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS ||
                launchedAction == android.provider.Settings.ACTION_SETTINGS
        )

        val recognitionServices = context.packageManager.queryIntentServices(
            android.content.Intent("android.speech.RecognitionService"),
            0
        )
        assertTrue(
            "RabbitRecognitionService must be registered for Default Digital Assistant picker",
            recognitionServices.any { it.serviceInfo.name.contains("RabbitRecognitionService") }
        )
    }

    @Test
    fun deviceActionExecutorLaunchesAppsAndParsesActionTags() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)

        // Register a mock WhatsApp launcher activity with Robolectric ShadowPackageManager
        val waComponent = android.content.ComponentName("com.whatsapp", "com.whatsapp.Main")
        val waIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
            component = waComponent
            `package` = "com.whatsapp"
        }
        shadowPm.addActivityIfNotPresent(waComponent)
        shadowPm.addIntentFilterForActivity(
            waComponent,
            android.content.IntentFilter(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_LAUNCHER)
            }
        )

        val enResult = com.example.util.RabbitDeviceActionExecutor.tryExecuteQuickCommand(context, "Open WhatsApp")
        assertNotNull(enResult)
        assertTrue(enResult!!.handled)
        assertTrue(enResult.succeeded)
        assertEquals("com.whatsapp", enResult.launchedPackage)

        val arResult = com.example.util.RabbitDeviceActionExecutor.tryExecuteQuickCommand(context, "افتح واتساب")
        assertNotNull(arResult)
        assertTrue(arResult!!.handled)
        assertTrue(arResult.succeeded)
        assertEquals("com.whatsapp", arResult.launchedPackage)

        val parsed = com.example.util.RabbitDeviceActionExecutor.executeGeminiActionTags(
            context,
            "Sure! Launching WhatsApp for you now. [[ACTION:OPEN_APP:WhatsApp]]"
        )
        assertEquals("Sure! Launching WhatsApp for you now.", parsed.cleanedText)
        assertEquals(1, parsed.executedActions.size)
        assertTrue(parsed.executedActions.first().succeeded)

        val nonAction = com.example.util.RabbitDeviceActionExecutor.tryExecuteQuickCommand(
            context,
            "Explain quantum computing in simple words"
        )
        assertEquals(null, nonAction)
    }

    @Test
    fun chatPersistenceHelperSavesWholeChatAndGeminiVoiceRateIsNatural() = runBlocking {
        // Verify Gemini-style natural cadence & un-warped pitch
        assertTrue(com.example.util.AiVoiceProfile.NOVA.speechRate >= 1.08f)
        assertEquals(1.00f, com.example.util.AiVoiceProfile.NOVA.pitch, 0.01f)
        assertTrue(com.example.util.AiVoiceProfile.ECHO.pitch >= 0.94f)

        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = com.example.data.local.RabbitDatabase.getDatabase(context)
        db.rabbitDao().clearAllChatSessions()

        val msgs = listOf(
            com.example.ui.RabbitChatMessage(isUser = true, text = "Open WhatsApp"),
            com.example.ui.RabbitChatMessage(
                isUser = false,
                text = "⚡ Opened WhatsApp\n\nOpening WhatsApp...",
                diagnosticResult = com.example.data.ai.ExecutiveDiagnosticResult(
                    query = "Open WhatsApp",
                    issueCategory = "Device Action",
                    executiveSummary = "Opening WhatsApp...",
                    fullMarkdownResponse = "⚡ Opened WhatsApp\n\nOpening WhatsApp...",
                    isFromAi = true,
                    isGeneralChat = true
                )
            )
        )
        val sessionId = "wake_session_test_1"
        com.example.util.ChatPersistenceHelper.upsertChatSession(
            context = context,
            sessionId = sessionId,
            messages = msgs,
            userEmail = "test@rabbit.eg",
            titlePrefix = "🎙️ "
        )

        val stored = db.rabbitDao().getAllChatSessions().firstOrNull()
        // Wait briefly via Room DAO
        assertNotNull(stored)
        val found = stored!!.firstOrNull { it.id == sessionId }
        assertNotNull(found)
        assertTrue(found!!.title.startsWith("🎙️ "))
        val restoredMsgs = com.example.util.ChatPersistenceHelper.parseStoredMessages(found.messagesJson)
        assertEquals(2, restoredMsgs.size)
        assertEquals("Open WhatsApp", restoredMsgs[0].text)
        assertEquals("Opening WhatsApp...", restoredMsgs[1].diagnosticResult?.executiveSummary)
    }

    @Test
    fun neuralTtsSentenceStreamingWavWrapAndOfflineCategoryWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()

        // 1. Neural TTS profile mapping & offline TTS strict cadence parameters
        assertEquals("gemini-3.1-flash-tts-preview", com.example.util.GamingTtsManager.GEMINI_TTS_MODEL)
        assertEquals("Aoede", com.example.util.AiVoiceProfile.NOVA.neuralVoiceName)
        assertEquals("Puck", com.example.util.AiVoiceProfile.ECHO.neuralVoiceName)
        assertEquals(1.0f, com.example.util.GamingTtsManager.OFFLINE_FALLBACK_PITCH, 0.001f)
        assertEquals(1.05f, com.example.util.GamingTtsManager.OFFLINE_FALLBACK_SPEECH_RATE, 0.001f)

        val tts = com.example.util.GamingTtsManager(context)
        val sentences = tts.splitIntoSentencesForStreaming(
            "Welcome back to Rabbit AI. Today your battery is at 96 percent! Would you like to check Cairo hubs?"
        )
        assertEquals(3, sentences.size)
        assertEquals("Welcome back to Rabbit AI.", sentences[0])

        val rawPcm = ByteArray(100) { (it % 127).toByte() }
        val (wavBytes, ext) = tts.ensureWavPlayableBytes(rawPcm, "audio/L16;codec=pcm;rate=24000")
        assertEquals("wav", ext)
        assertEquals(144, wavBytes.size)
        assertEquals('R'.code.toByte(), wavBytes[0])
        assertEquals('I'.code.toByte(), wavBytes[1])
        assertEquals('F'.code.toByte(), wavBytes[2])
        assertEquals('F'.code.toByte(), wavBytes[3])
        assertEquals('W'.code.toByte(), wavBytes[8])
        tts.shutdown()

        // 2. Offline Category filter & ViewModel state
        val sampleSessions = listOf(
            com.example.ui.ChatSession(
                id = "s1",
                title = "AUC Hub Parking",
                messages = listOf(
                    com.example.ui.RabbitChatMessage(isUser = true, text = "How do I end ride at AUC Gate 4?")
                )
            ),
            com.example.ui.ChatSession(
                id = "s2",
                title = "Open WhatsApp",
                messages = listOf(
                    com.example.ui.RabbitChatMessage(isUser = false, text = "Opening WhatsApp now.")
                )
            )
        )
        val filtered = com.example.ui.components.filterOfflineSessions(sampleSessions, "gate 4")
        assertEquals(1, filtered.size)
        assertEquals("s1", filtered.first().id)

        val vm = com.example.ui.RabbitViewModel(context)
        org.junit.Assert.assertFalse(vm.isOfflineServiceOpen.value)
        vm.openOfflineService()
        assertTrue(vm.isOfflineServiceOpen.value)
        vm.closeOfflineService()
        org.junit.Assert.assertFalse(vm.isOfflineServiceOpen.value)
    }

    @Test
    fun coOwnerAccountThreeSectionHeaderAndMultiTaskingWork() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)

        // Register mock WhatsApp launcher and Camera capture activities
        val waComponent = android.content.ComponentName("com.whatsapp", "com.whatsapp.Main")
        shadowPm.addActivityIfNotPresent(waComponent)
        shadowPm.addIntentFilterForActivity(
            waComponent,
            android.content.IntentFilter(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_LAUNCHER)
            }
        )
        val camComponent = android.content.ComponentName("com.android.camera", "com.android.camera.Camera")
        shadowPm.addActivityIfNotPresent(camComponent)
        shadowPm.addIntentFilterForActivity(
            camComponent,
            android.content.IntentFilter(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                addCategory(android.content.Intent.CATEGORY_DEFAULT)
            }
        )

        // 1. Verify ronzaaboelkhair2012@gmail.com owner privileges + 3-section header cycling labels
        assertTrue(com.example.ui.isOwnerEmailAddress("ronzaaboelkhair2012@gmail.com"))
        assertTrue(com.example.ui.isOwnerEmailAddress("mahmouddodda2011mm@gmail.com"))
        org.junit.Assert.assertFalse(com.example.ui.isOwnerEmailAddress("rider@gmail.com"))

        val ronzaAccount = com.example.ui.GoogleUserAccount(
            email = "ronzaaboelkhair2012@gmail.com",
            displayName = "Ronza",
            isSignedIn = true,
            isVerified = true
        )
        assertTrue(ronzaAccount.isOwner)
        assertEquals(
            listOf("| By Mahmoud", "| Ronza", "| Owner"),
            com.example.ui.components.buildHeaderSignatureLabels(ronzaAccount)
        )

        val guestAccount = com.example.ui.GoogleUserAccount()
        assertEquals(
            listOf("| By Mahmoud", "| User"),
            com.example.ui.components.buildHeaderSignatureLabels(guestAccount)
        )

        val vm = com.example.ui.RabbitViewModel(context)
        vm.switchProfile("owner_secondary")
        assertTrue(vm.googleAccount.value.isOwner)
        assertEquals("ronzaaboelkhair2012@gmail.com", vm.googleAccount.value.email)

        // 2. Verify multi-step natural workflow splitting & execution
        val multiResult = com.example.util.RabbitDeviceActionExecutor.tryExecuteQuickCommand(
            context,
            "Open camera take a pic and then open whatsapp and search Ahmed"
        )
        assertNotNull(multiResult)
        assertTrue(multiResult!!.handled)
        assertEquals(2, multiResult.steps.size)
        assertTrue(multiResult.actionBadge.contains("Camera"))
        assertTrue(multiResult.actionBadge.contains("WhatsApp Search: Ahmed"))

        // 3. Verify chained [[ACTION:...]] Gemini tags
        val chainedParsed = com.example.util.RabbitDeviceActionExecutor.executeGeminiActionTags(
            context,
            "I've launched the camera and prepared WhatsApp search for you! [[ACTION:TAKE_PHOTO]][[ACTION:WHATSAPP_SEARCH:Mahmoud]]"
        )
        assertEquals("I've launched the camera and prepared WhatsApp search for you!", chainedParsed.cleanedText)
        assertEquals(2, chainedParsed.executedActions.size)

        // 4. Verify Arabic auto-detection & incremental streaming sentence extraction
        val engine = RabbitEnterpriseAiEngine()
        assertTrue(engine.detectEffectiveArabic(isArabicFlag = false, userQuery = "اكتب كود بايثون لحساب الأعداد الأولية"))
        org.junit.Assert.assertFalse(engine.detectEffectiveArabic(isArabicFlag = false, userQuery = "Write a Kotlin coroutine helper"))

        val tts = com.example.util.GamingTtsManager(context)
        val (firstReady, nextOffset) = tts.extractCompletedSentencesForLiveTts(
            rawText = "Here is a clean Kotlin function! ```kotlin\nfun greet()",
            alreadySentOffset = 0,
            flushAll = false
        )
        assertEquals(1, firstReady.size)
        assertEquals("Here is a clean Kotlin function!", firstReady.first())
        assertTrue(nextOffset > 0)
        tts.shutdown()
    }
}
