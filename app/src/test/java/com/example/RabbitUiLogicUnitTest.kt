package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.ai.RabbitEnterpriseAiEngine
import com.example.data.mobility.GoogleMapsRouteService
import com.example.data.mobility.ScooterRideMode
import com.example.ui.GoogleUserAccount
import com.example.ui.components.EstimatorMapStyle
import com.example.ui.isPrimaryOwnerEmail
import com.example.ui.theme.ensureReadableFontColor
import com.example.util.AiVoiceProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RabbitUiLogicUnitTest {

    @Test
    fun splitClusterLayout_matchesResponsiveBreakpoints() {
        // Standard vertical phone -> portrait drawer layout
        assertFalse(isSplitClusterLayoutSize(maxWidthDp = 390f, maxHeightDp = 844f))
        assertFalse(isSplitClusterLayoutSize(maxWidthDp = 412f, maxHeightDp = 915f))

        // Tilted landscape phone -> split-cluster two-pane layout
        assertTrue(isSplitClusterLayoutSize(maxWidthDp = 844f, maxHeightDp = 390f))
        assertTrue(isSplitClusterLayoutSize(maxWidthDp = 520f, maxHeightDp = 360f))

        // Foldable / tablet -> split-cluster two-pane layout
        assertTrue(isSplitClusterLayoutSize(maxWidthDp = 640f, maxHeightDp = 800f))
        assertTrue(isSplitClusterLayoutSize(maxWidthDp = 1024f, maxHeightDp = 768f))
    }

    @Test
    fun nominatimSearchUrl_allowsGlobalByDefaultAndRestrictsWhenRequested() {
        val globalUrl = GoogleMapsRouteService.buildNominatimSearchUrl(
            query = "Times Square",
            biasLat = 40.758,
            biasLng = -73.9855
        )
        assertFalse(globalUrl.contains("countrycodes=eg"))
        assertTrue(globalUrl.contains("nominatim.openstreetmap.org/search"))
        assertTrue(globalUrl.contains("Times+Square"))

        val egyptOnlyUrl = GoogleMapsRouteService.buildNominatimSearchUrl(
            query = "Stanley Bridge",
            biasLat = 31.2336,
            biasLng = 29.9489,
            restrictToEgypt = true
        )
        assertTrue(egyptOnlyUrl.contains("&countrycodes=eg"))
    }

    @Test
    fun detectCityForCoordinates_resolvesEgyptHubsAndGlobalLocalArea() {
        val alex = GoogleMapsRouteService.detectCityForCoordinates(31.2336, 29.9489)
        assertEquals("Alexandria", alex.cityName)

        val cairo = GoogleMapsRouteService.detectCityForCoordinates(30.0444, 31.2357)
        assertEquals("Cairo", cairo.cityName)

        val global = GoogleMapsRouteService.detectCityForCoordinates(48.8566, 2.3522)
        assertEquals("Local Area", global.cityName)
        assertEquals("Live GPS Location", global.areaLabel)
    }

    @Test
    fun normalizeSupportedModel_mapsLegacyAndAliasIdsCleanly() {
        val engine = RabbitEnterpriseAiEngine()
        assertTrue(RabbitEnterpriseAiEngine.PRO_LOCKED_MODELS.isEmpty())
        assertEquals(
            RabbitEnterpriseAiEngine.MODEL_RABBIT_4_CARBON,
            engine.normalizeSupportedModel("gemini-4-carbon")
        )
        assertEquals(
            RabbitEnterpriseAiEngine.MODEL_RABBIT_4_HYDROGEN,
            engine.normalizeSupportedModel("gemini-4-hydrogen")
        )
        assertEquals(
            RabbitEnterpriseAiEngine.MODEL_RABBIT_4_HYDROGEN,
            engine.normalizeSupportedModel("gemini-4-oxygen")
        )
        assertEquals(
            RabbitEnterpriseAiEngine.MODEL_RABBIT_4_HYDROGEN,
            engine.normalizeSupportedModel("gemini-4-argon")
        )
        assertEquals(
            RabbitEnterpriseAiEngine.MODEL_RABBIT_35_FLASH,
            engine.normalizeSupportedModel("gemini-3.8-flash")
        )
        assertEquals(
            RabbitEnterpriseAiEngine.MODEL_RABBIT_4_HELIUM,
            engine.normalizeSupportedModel("gemini-3.5-flash-lite")
        )
        assertEquals(
            RabbitEnterpriseAiEngine.MODEL_RABBIT_PRO_MAX,
            engine.normalizeSupportedModel(null)
        )
        assertEquals(
            RabbitEnterpriseAiEngine.MODEL_RABBIT_PRO_MAX,
            engine.normalizeSupportedModel("gemini-1.5-flash")
        )
        assertEquals(
            "Rabbit 4 Helium",
            RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_RABBIT_4_HELIUM)
        )
        assertEquals(
            "Rabbit 4 Carbon",
            RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_RABBIT_4_CARBON)
        )
        assertEquals(
            "Rabbit 4 Hydrogen",
            RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_RABBIT_4_HYDROGEN)
        )
        assertEquals(
            "Rabbit 3.5 Flash",
            RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_RABBIT_35_FLASH)
        )
        assertEquals(
            "Rabbit Pro Max",
            RabbitEnterpriseAiEngine.displayNameFor(RabbitEnterpriseAiEngine.MODEL_RABBIT_PRO_MAX)
        )
    }

    @Test
    fun primaryOwnerEmails_matchMahmoudAccountsAndExcludePartialOwner() {
        assertTrue(isPrimaryOwnerEmail("mahmouddodda2011mm@gmail.com"))
        assertTrue(isPrimaryOwnerEmail("MAHMOUDDODDA3011MM@GMAIL.COM"))
        assertFalse(isPrimaryOwnerEmail("ronzaaboelkhair2012@gmail.com"))

        val ownerTwo = GoogleUserAccount(
            email = "mahmouddodda3011mm@gmail.com",
            displayName = "Mahmoud",
            isSignedIn = true,
            isVerified = true
        )
        assertTrue(ownerTwo.isOwner)
        assertFalse(ownerTwo.isPartialOwner)

        val partialOwner = GoogleUserAccount(
            email = "ronzaaboelkhair2012@gmail.com",
            displayName = "Ronza",
            isSignedIn = true,
            isVerified = true
        )
        assertFalse(partialOwner.isOwner)
        assertTrue(partialOwner.isPartialOwner)
    }

    @Test
    fun ensureReadableFontColor_darkensPureWhiteForLightMode() {
        val adjustedLight = ensureReadableFontColor(Color.White, isDark = false)
        val luminanceLight = 0.2126f * adjustedLight.red + 0.7152f * adjustedLight.green + 0.0722f * adjustedLight.blue
        assertTrue(luminanceLight <= 0.43f)

        val unchangedDark = ensureReadableFontColor(Color.White, isDark = true)
        assertEquals(Color.White, unchangedDark)
    }

    @Test
    fun geminiVoiceProfiles_mapLegacyIdsAndExposeFourNeuralVoices() {
        assertEquals(4, AiVoiceProfile.entries.size)
        assertEquals("Aoede", AiVoiceProfile.AOEDE.neuralVoiceName)
        assertEquals("Zephyr", AiVoiceProfile.ZEPHYR.neuralVoiceName)
        assertEquals("Puck", AiVoiceProfile.PUCK.neuralVoiceName)
        assertEquals("Charon", AiVoiceProfile.CHARON.neuralVoiceName)

        assertEquals(AiVoiceProfile.AOEDE, AiVoiceProfile.fromId("nova"))
        assertEquals(AiVoiceProfile.ZEPHYR, AiVoiceProfile.fromId("shimmer"))
        assertEquals(AiVoiceProfile.PUCK, AiVoiceProfile.fromId("echo"))
        assertEquals(AiVoiceProfile.CHARON, AiVoiceProfile.fromId("onyx"))
        assertEquals(AiVoiceProfile.AOEDE, AiVoiceProfile.fromId("unknown"))
    }

    @Test
    fun estimatorMapStyles_includeDarkDefaultAndAllFiveModes() {
        assertEquals(
            listOf("DARK", "STANDARD", "SATELLITE", "HYBRID", "TERRAIN"),
            EstimatorMapStyle.entries.map { it.shortCode }
        )
        assertEquals(EstimatorMapStyle.DARK, EstimatorMapStyle.NORMAL)
    }

    @Test
    fun imageGenerationIntent_autoDetectsDrawGenerateCreatePicturePrompts() {
        val engine = RabbitEnterpriseAiEngine()
        assertTrue(engine.isImageGenerationIntent("draw a futuristic rabbit scooter in Cairo"))
        assertTrue(engine.isImageGenerationIntent("Draw"))
        assertTrue(engine.isImageGenerationIntent("Please generate an image of Giza Pyramids at night"))
        assertTrue(engine.isImageGenerationIntent("create a picture of a glowing neon bunny"))
        assertTrue(engine.isImageGenerationIntent("ارسم سكوتر كهربائي حديث"))

        assertFalse(engine.isImageGenerationIntent("What is the drawback of riding in rain?"))
        assertFalse(engine.isImageGenerationIntent("Check scooter battery level"))
    }

    @Test
    fun scooterRideModes_useUpdatedEgpPerMinPricingTiers() {
        assertEquals(3.0f, ScooterRideMode.ECO.costPerMinEgp, 0.001f)
        assertEquals(3.35f, ScooterRideMode.STANDARD.costPerMinEgp, 0.001f)
        assertEquals(3.95f, ScooterRideMode.SPORT.costPerMinEgp, 0.001f)
        assertTrue(ScooterRideMode.ECO.labelEn.contains("3"))
        assertTrue(ScooterRideMode.STANDARD.labelEn.contains("Pro"))
        assertTrue(ScooterRideMode.SPORT.labelEn.contains("Ultra"))
    }

    @Test
    fun gitHubAutoUpdater_normalizesAndComparesSemanticVersionsAccurately() {
        assertEquals("mahmoud-hooda-dev/Rabbit-AI", com.example.util.OneOsGitHubUpdater.GITHUB_REPO)
        assertEquals("Rabbit-AI-update.apk", com.example.util.OneOsGitHubUpdater.UPDATE_APK_FILE_NAME)

        assertEquals("2.2.0", com.example.util.OneOsGitHubUpdater.normalizeVersion("v2.2.0"))
        assertEquals("3.1.0", com.example.util.OneOsGitHubUpdater.normalizeVersion(" V3.1.0 "))
        assertEquals("3.0", com.example.util.OneOsGitHubUpdater.normalizeVersion("3.0"))

        assertTrue(com.example.util.OneOsGitHubUpdater.isNewerVersion("v3.0.1", "3.0"))
        assertTrue(com.example.util.OneOsGitHubUpdater.isNewerVersion("3.1.0", "3.0"))
        assertTrue(com.example.util.OneOsGitHubUpdater.isNewerVersion("10.0.0", "9.9.9"))
        assertTrue(com.example.util.OneOsGitHubUpdater.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(com.example.util.OneOsGitHubUpdater.isNewerVersion("v1.0.12", "1.0.2"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("v1.0.1", "1.0.1"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("v1.0.2", "1.0.12"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("v1.2", "3.0.0"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("v1.0.12", "3.0.0"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("v3.0.0", "3.0"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("v2.2.0", "3.0"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("3.0.0", "3.0.0"))
        assertFalse(com.example.util.OneOsGitHubUpdater.isNewerVersion("", "3.0"))
    }

    @Test
    fun localAccountAuth_enforcesRulesOwnerDigestAndBanCheck() {
        val mgr = com.example.util.LocalAccountAuthManager.Companion
        assertEquals("hooda", mgr.normalizeUsername("  @HOODA "))
        assertTrue(mgr.isReservedOwnerUsername("@Hooda"))
        assertFalse(mgr.isReservedOwnerUsername("alex"))

        assertTrue(mgr.isBannedUsername("1234"))
        assertTrue(mgr.isBannedUsername("@1234"))
        assertFalse(mgr.isBannedUsername("12345"))

        assertTrue(mgr.verifyOwnerPassword("2882011Mm"))
        assertFalse(mgr.verifyOwnerPassword("2882011mm"))
        assertFalse(mgr.verifyOwnerPassword("wrong"))

        assertTrue(mgr.isValidUsernameFormat("alex_01.dev"))
        assertFalse(mgr.isValidUsernameFormat("ab"))
        assertFalse(mgr.isValidUsernameFormat("bad user"))

        val saltA = ByteArray(16) { it.toByte() }
        val saltB = ByteArray(16) { (it + 1).toByte() }
        val hashA1 = mgr.hashPasswordPbkdf2("Secret123", saltA)
        val hashA2 = mgr.hashPasswordPbkdf2("Secret123", saltA)
        val hashB = mgr.hashPasswordPbkdf2("Secret123", saltB)
        assertEquals(hashA1, hashA2)
        assertFalse(hashA1 == hashB)
    }
}
