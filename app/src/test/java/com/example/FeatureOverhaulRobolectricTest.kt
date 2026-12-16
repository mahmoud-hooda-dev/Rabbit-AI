package com.example

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.mobility.RabbitZoneCatalog
import com.example.data.mobility.RouteBatteryEstimator
import com.example.data.mobility.ScooterRideMode
import com.example.ui.RabbitViewModel
import com.example.ui.screens.AiMarkdownBlock
import com.example.ui.screens.buildAiHighlightedAnnotatedText
import com.example.ui.screens.buildContextualFollowUpChips
import com.example.ui.screens.parseEnhancedMarkdownBlocks
import com.example.widget.RabbitChatsWidgetProvider
import com.example.widget.RabbitHubWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FeatureOverhaulRobolectricTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("rabbit_app_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences(RabbitChatsWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `connectivity loss auto-opens offline workspace and reconnect shows restore banner`() {
        val vm = RabbitViewModel(app)
        assertFalse(vm.isOfflineServiceOpen.value)
        assertFalse(vm.showConnectivityRestoredBanner.value)

        // Transition online -> offline triggers automatic navigation to Offline Mode
        vm.handleConnectivityChange(online = true)
        vm.handleConnectivityChange(online = false)
        assertTrue("Losing internet must auto-open Offline Mode", vm.isOfflineServiceOpen.value)

        // Restoring connectivity reveals non-intrusive banner without abruptly kicking user out
        vm.handleConnectivityChange(online = true)
        assertTrue("Restoring internet must show connectivity banner", vm.showConnectivityRestoredBanner.value)
        assertTrue(vm.isOfflineServiceOpen.value)

        // Tapping returnToOnlineMode dismisses both offline mode and restore banner
        vm.returnToOnlineMode()
        assertFalse(vm.isOfflineServiceOpen.value)
        assertFalse(vm.showConnectivityRestoredBanner.value)

        // Drawer Offline Category shortcuts route straight to requested section index
        vm.openOfflineService(sectionIndex = 2)
        assertTrue(vm.isOfflineServiceOpen.value)
        assertEquals(2, vm.requestedOfflineSectionIndex.value)
    }

    @Test
    fun `cairo hubs have valid map coordinates battery stats and route estimator works`() {
        val hubs = RabbitZoneCatalog.hubs
        assertTrue(hubs.size >= 5)
        hubs.forEach { hub ->
            assertTrue("${hub.id} avg battery in 50..100", hub.batteryAvgPercent in 50..100)
            assertTrue("${hub.id} mapNormX in 0..1", hub.mapNormX in 0f..1f)
            assertTrue("${hub.id} mapNormY in 0..1", hub.mapNormY in 0f..1f)
            assertTrue(hub.parkingZoneLabel.isNotBlank())
        }

        val zayed = hubs.first { it.id == "zayed_arkan" }
        val zamalek = hubs.first { it.id == "zamalek_brazil" }

        val eco = RouteBatteryEstimator.estimate(zayed, zamalek, ScooterRideMode.ECO)
        val sport = RouteBatteryEstimator.estimate(zayed, zamalek, ScooterRideMode.SPORT)

        assertTrue(eco.distanceKm > 5f)
        assertTrue(eco.estimatedMinutes > 0)
        assertTrue(eco.batteryDrainPercent in 6..98)
        assertTrue(eco.estimatedCostEgp >= 12)
        assertTrue("Sport mode drains more battery than Eco mode", sport.batteryDrainPercent >= eco.batteryDrainPercent)
    }

    @Test
    fun `enhanced markdown parser extracts tables code blocks and contextual chips`() {
        val md = """
            ### Cairo Fleet Summary
            | Hub | Scooters | Battery |
            | --- | --- | --- |
            | **Arkan Hub** | 24 | 91% |
            | Zamalek | 19 | 89% |

            ```bash
            ble-ping --serial RB-8492
            ```
        """.trimIndent()

        val blocks = parseEnhancedMarkdownBlocks(md)
        assertEquals(3, blocks.size)
        assertTrue(blocks[0] is AiMarkdownBlock.TextBlock)
        assertTrue(blocks[1] is AiMarkdownBlock.TableBlock)
        assertTrue(blocks[2] is AiMarkdownBlock.CodeBlock)

        val table = blocks[1] as AiMarkdownBlock.TableBlock
        assertEquals(listOf("Hub", "Scooters", "Battery"), table.headers)
        assertEquals(2, table.rows.size)
        assertEquals("**Arkan Hub**", table.rows[0][0])

        val cleanCell = buildAiHighlightedAnnotatedText(table.rows[0][0], isDark = true).text
        assertFalse("Raw ** must be stripped from table cells", cleanCell.contains("**"))
        assertEquals("Arkan Hub", cleanCell)

        val code = blocks[2] as AiMarkdownBlock.CodeBlock
        assertEquals("bash", code.language)
        assertTrue(code.code.contains("ble-ping --serial RB-8492"))

        val chipsEn = buildContextualFollowUpChips("Check battery drain at Sheikh Zayed hub", isArabic = false)
        assertEquals(3, chipsEn.size)
        assertTrue(chipsEn.any { it.contains("battery", ignoreCase = true) })

        val chipsAr = buildContextualFollowUpChips("أقرب محطة في الزمالك", isArabic = true)
        assertEquals(3, chipsAr.size)
    }

    @Test
    fun `eco streak and calories increment when parking audit is validated`() {
        val vm = RabbitViewModel(app)
        val initialStreak = vm.ecoStreakDays.value
        val initialCalories = vm.caloriesBurnedKcal.value

        vm.simulateParkingPhotoCapture("RB-8492", "Sheikh Zayed - Arkan Hub")

        assertEquals(initialStreak + 1, vm.ecoStreakDays.value)
        assertTrue(vm.caloriesBurnedKcal.value > initialCalories)
    }

    @Test
    fun `home screen widget providers are registered in manifest`() {
        val pm = app.packageManager
        val hubReceiver = pm.getReceiverInfo(
            ComponentName(app, RabbitHubWidgetProvider::class.java),
            PackageManager.GET_META_DATA
        )
        val chatsReceiver = pm.getReceiverInfo(
            ComponentName(app, RabbitChatsWidgetProvider::class.java),
            PackageManager.GET_META_DATA
        )
        assertTrue(hubReceiver.exported)
        assertTrue(chatsReceiver.exported)
    }

    @Test
    fun `markdown parser converts horizontal rules to DividerBlock and styles numbered lists`() {
        val md = """
            ### Hub Overview
            1. **Green Zones**: Park inside painted bays
            ---
            2. **Slow Zones**: Max 15 km/h
        """.trimIndent()

        val blocks = parseEnhancedMarkdownBlocks(md)
        assertEquals(3, blocks.size)
        assertTrue(blocks[0] is AiMarkdownBlock.TextBlock)
        assertTrue(blocks[1] is AiMarkdownBlock.DividerBlock)
        assertTrue(blocks[2] is AiMarkdownBlock.TextBlock)

        val topRendered = buildAiHighlightedAnnotatedText((blocks[0] as AiMarkdownBlock.TextBlock).text, isDark = true)
        assertFalse(topRendered.text.contains("---"))
        assertFalse(topRendered.text.contains("**"))
        assertTrue(topRendered.text.contains("1. Green Zones: Park inside painted bays"))
    }

    @Test
    fun `closing to background and reopening resets user to empty Advisor homepage`() {
        val vm = RabbitViewModel(app)
        vm.setTab(com.example.ui.RabbitNavTab.ZONES)
        vm.openOwnerPinStudioModal()
        vm.updateQuery("Show Zamalek hubs")
        val beforeNonce = vm.reopenHomeNonce.value

        vm.resetToHomepageFromBackground()

        assertEquals(com.example.ui.RabbitNavTab.ADVISOR, vm.currentTab.value)
        assertTrue(vm.chatMessages.value.isEmpty())
        assertEquals("", vm.currentQuery.value)
        assertFalse(vm.showOwnerPinStudioModal.value)
        assertEquals(beforeNonce + 1, vm.reopenHomeNonce.value)
    }

    @Test
    fun `google maps route estimator calculates EGP per min traffic ETA battery and Km or Meters`() {
        assertEquals("750 Meters", com.example.data.mobility.GoogleMapsRouteService.formatDistance(750, isArabic = false))
        assertEquals("750 متر", com.example.data.mobility.GoogleMapsRouteService.formatDistance(750, isArabic = true))
        assertEquals("12.4 Km", com.example.data.mobility.GoogleMapsRouteService.formatDistance(12420, isArabic = false))
        assertEquals("3 Km", com.example.data.mobility.GoogleMapsRouteService.formatDistance(3000, isArabic = false))

        val from = com.example.data.mobility.MapPlacePoint("Zamalek Hub", "Zamalek, Cairo", 30.0609, 31.2197)
        val to = com.example.data.mobility.MapPlacePoint("Tahrir Square", "Downtown Cairo", 30.0444, 31.2357)

        val smooth = com.example.data.mobility.GoogleMapsRouteService.computeEstimateFromMetrics(
            from = from,
            to = to,
            rideMode = ScooterRideMode.STANDARD,
            ratePerMinEgp = 3.0f,
            roadDistanceMeters = 3200,
            trafficRatioFromDirections = 1.0f,
            isRealTimeGoogleTraffic = true,
            polylinePoints = emptyList()
        )
        val heavy = com.example.data.mobility.GoogleMapsRouteService.computeEstimateFromMetrics(
            from = from,
            to = to,
            rideMode = ScooterRideMode.STANDARD,
            ratePerMinEgp = 3.0f,
            roadDistanceMeters = 3200,
            trafficRatioFromDirections = 1.6f,
            isRealTimeGoogleTraffic = true,
            polylinePoints = emptyList()
        )

        assertTrue("Heavy traffic increases duration", heavy.durationMinutes > smooth.durationMinutes)
        assertEquals(kotlin.math.round(heavy.durationMinutes * 3.0f).toInt(), heavy.estimatedCostEgp)
        assertEquals("From Zamalek Hub ------> Tahrir Square", heavy.formattedMapHeadline(isArabic = false))
        val metrics = heavy.formattedMapMetrics(isArabic = false)
        assertTrue(metrics.contains("${heavy.estimatedCostEgp} EGP"))
        assertTrue(metrics.contains("${heavy.durationMinutes} MIN (Real-Time Traffic)"))
        assertTrue(metrics.contains("${heavy.batteryDrainPercent}% Battery Consumption"))
        assertTrue(metrics.contains("3.2 Km"))

        // Verify Google Encoded Polyline decoding
        val decoded = com.example.data.mobility.GoogleMapsRouteService.decodeGooglePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, decoded.size)
        assertEquals(38.5, decoded[0].first, 0.01)
        assertEquals(-120.2, decoded[0].second, 0.01)
    }

    @Test
    fun `city biased quick places prioritize Alexandria when GPS is in Alexandria`() {
        val city = com.example.data.mobility.GoogleMapsRouteService.detectCityForCoordinates(31.2336, 29.9489)
        assertEquals("Alexandria", city.cityName)

        val quick = com.example.data.mobility.GoogleMapsRouteService.defaultQuickPlaces(
            biasCity = city.cityName,
            biasLat = 31.2336,
            biasLng = 29.9489
        )
        assertTrue(quick.isNotEmpty())
        assertTrue(
            "Top quick places must prioritize Alexandria city places",
            quick.take(5).all { it.subtitle.contains("Alexandria", ignoreCase = true) }
        )
    }

    @Test
    fun `google status denied triggers fallback and OSRM route json parses real road distance and polyline`() {
        assertFalse(
            com.example.data.mobility.GoogleMapsRouteService.isGoogleApiStatusOk(
                """{"error_message":"This API project is not authorized","status":"REQUEST_DENIED","routes":[]}"""
            )
        )
        assertTrue(
            com.example.data.mobility.GoogleMapsRouteService.isGoogleApiStatusOk(
                """{"status":"OK","routes":[]}"""
            )
        )

        val from = com.example.data.mobility.MapPlacePoint("Stanley Bridge", "Stanley, Alexandria", 31.2336, 29.9489)
        val to = com.example.data.mobility.MapPlacePoint("San Stefano", "Alexandria", 31.2454, 29.9675)
        val osrmJson = """
            {
              "code": "Ok",
              "routes": [
                {
                  "distance": 2450.0,
                  "duration": 360.0,
                  "geometry": "_p~iF~ps|U_ulLnnqC_mqNvxq`@"
                }
              ]
            }
        """.trimIndent()

        val parsed = com.example.data.mobility.GoogleMapsRouteService.parseOsrmRouteJson(
            jsonBody = osrmJson,
            from = from,
            to = to,
            rideMode = ScooterRideMode.STANDARD,
            ratePerMinEgp = 2.5f
        )
        assertTrue(parsed != null)
        assertEquals(2450, parsed!!.distanceMeters)
        assertEquals(3, parsed.polylinePoints.size)
        assertTrue(parsed.formattedMapMetrics(isArabic = false).contains("2.5 Km"))
    }

    @Test
    fun `location permissions are declared in AndroidManifest for live GPS auto-center`() {
        val pkgInfo = app.packageManager.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(permissions.contains(android.Manifest.permission.ACCESS_FINE_LOCATION))
        assertTrue(permissions.contains(android.Manifest.permission.ACCESS_COARSE_LOCATION))
        assertFalse(permissions.contains("android.permission.ACCESS_ADSERVICES_AD_ID"))
        assertFalse(permissions.contains("android.permission.ACCESS_ADSERVICES_ATTRIBUTION"))
        assertFalse(permissions.contains("android.permission.ACCESS_ADSERVICES_TOPICS"))
    }

    @Test
    fun `place search is locked strictly to Egypt with countrycodes=eg and ignores non-Egyptian GPS`() {
        assertTrue(com.example.data.mobility.GoogleMapsRouteService.isInsideEgypt(30.9685, 28.7654)) // Marassi
        assertTrue(com.example.data.mobility.GoogleMapsRouteService.isInsideEgypt(31.2336, 29.9489)) // Alexandria
        assertTrue(com.example.data.mobility.GoogleMapsRouteService.isInsideEgypt(30.0444, 31.2357)) // Cairo
        assertFalse(com.example.data.mobility.GoogleMapsRouteService.isInsideEgypt(37.4220, -122.0841)) // Mountain View

        // Passing emulator Mountain View GPS clamps city fallback to Cairo and Nominatim URL strictly to countrycodes=eg
        val fallbackCity = com.example.data.mobility.GoogleMapsRouteService.detectCityForCoordinates(37.4220, -122.0841)
        assertEquals("Cairo", fallbackCity.cityName)
        assertTrue(com.example.data.mobility.GoogleMapsRouteService.isInsideEgypt(fallbackCity.centerLat, fallbackCity.centerLng))

        val url = com.example.data.mobility.GoogleMapsRouteService.buildNominatimSearchUrl(
            query = "Vista Del Lago Road",
            biasLat = 37.4220,
            biasLng = -122.0841
        )
        assertTrue(url.contains("countrycodes=eg"))
        assertTrue(url.contains("30.4944")) // North edge clamped to Cairo instead of California
    }

    @Test
    fun `maplibre html configures transparent background, touch gestures, Esri satellite, hybrid labels, and 60deg 3D fill-extrusion`() {
        val html = com.example.ui.components.buildMapLibreHtml(30.0444, 31.2357)
        assertTrue(html.contains("maplibre-gl"))
        assertTrue(html.contains("background: transparent"))
        assertTrue(html.contains("touch-action: none"))
        assertTrue(html.contains("interactive: true"))
        assertTrue(html.contains("dragPan: true"))
        assertTrue(html.contains("touchZoomRotate: true"))
        assertTrue(html.contains("scrollZoom: true"))
        assertTrue(html.contains("doubleClickZoom: true"))
        assertTrue(html.contains("basemaps.cartocdn.com/dark_all"))
        assertTrue(html.contains("basemaps.cartocdn.com/rastertiles/voyager"))
        assertTrue(html.contains("tile.openstreetmap.org"))
        assertTrue(html.contains("World_Imagery/MapServer/tile"))
        assertTrue(html.contains("World_Boundaries_and_Places/MapServer/tile"))
        assertTrue(html.contains("tile.opentopomap.org"))
        assertTrue(html.contains("fill-extrusion"))
        assertTrue(html.contains("pitch: 50"))
        assertTrue(html.contains("tiles.openfreemap.org/planet"))
    }

    @Test
    fun `ai map action tags parse route, search, and layer commands cleanly without leaking tags`() {
        val routeAndLayer = com.example.util.RabbitDeviceActionExecutor.executeGeminiActionTags(
            app,
            "Here is your scooter route. [[ACTION:MAP_ROUTE:Zamalek|Tahrir Square]][[ACTION:MAP_LAYER:3D]]"
        )
        assertEquals("Here is your scooter route.", routeAndLayer.cleanedText)
        val cmd = routeAndLayer.inAppMapCommand
        assertTrue(cmd != null)
        assertEquals("Zamalek", cmd!!.routeFrom)
        assertEquals("Tahrir Square", cmd.routeTo)
        assertEquals("TERRAIN_3D", cmd.targetStyleCode)

        val searchOnly = com.example.util.RabbitDeviceActionExecutor.executeGeminiActionTags(
            app,
            "Pinning Marassi for you. [[ACTION:MAP_SEARCH:Marassi]][[ACTION:MAP_LAYER:SATELLITE]]"
        )
        assertEquals("Pinning Marassi for you.", searchOnly.cleanedText)
        assertEquals("Marassi", searchOnly.inAppMapCommand?.searchPlace)
        assertEquals("SATELLITE", searchOnly.inAppMapCommand?.targetStyleCode)
    }

    @Test
    fun `google maps sdk and api key metadata are completely removed`() {
        val appInfo = app.packageManager.getApplicationInfo(
            app.packageName,
            PackageManager.GET_META_DATA
        )
        val metaData = appInfo.metaData
        assertFalse(metaData?.containsKey("com.google.android.geo.API_KEY") == true)
        assertFalse(com.example.data.mobility.GoogleMapsRouteService.hasConfiguredMapsApiKey())
    }

    @Test
    fun `adaptive launcher icons declare monochrome layer for OPPO ART plus and Flux icons`() {
        val monochromeDrawable = app.resources.getDrawable(com.rabbitmobility.rabbitai.R.drawable.ic_launcher_monochrome, null)
        assertTrue("Monochrome launcher drawable must load cleanly", monochromeDrawable != null)

        val launcher = app.resources.getDrawable(com.rabbitmobility.rabbitai.R.mipmap.ic_launcher, null)
        assertTrue(launcher is android.graphics.drawable.AdaptiveIconDrawable)
        assertTrue(
            "ic_launcher must expose monochrome layer for OPPO ART+ / Flux Icons",
            (launcher as android.graphics.drawable.AdaptiveIconDrawable).monochrome != null
        )

        val launcherRound = app.resources.getDrawable(com.rabbitmobility.rabbitai.R.mipmap.ic_launcher_round, null)
        assertTrue(launcherRound is android.graphics.drawable.AdaptiveIconDrawable)
        assertTrue(
            "ic_launcher_round must expose monochrome layer for OPPO ART+ / Flux Icons",
            (launcherRound as android.graphics.drawable.AdaptiveIconDrawable).monochrome != null
        )
    }

    @Test
    fun `maplibre html includes multi-cdn onerror fallback and never references API_KEY`() {
        val html = com.example.ui.components.buildMapLibreHtml(30.0444, 31.2357)
        assertTrue("MapLibre CDN fallback should reference jsdelivr", html.contains("cdn.jsdelivr.net"))
        assertTrue("Leaflet CDN fallback should reference cdnjs", html.contains("cdnjs.cloudflare.com"))
        assertFalse("MapLibre HTML must never contain API_KEY", html.contains("API_KEY"))
    }

    @Test
    fun `scan ripple wave and voice scanning state update cleanly and reset from background`() {
        val vm = RabbitViewModel(app)
        val initialNonce = vm.scanRippleNonce.value
        assertFalse(vm.isVoiceScanning.value)

        vm.triggerScanRippleWave()
        assertEquals(initialNonce + 1L, vm.scanRippleNonce.value)

        vm.setVoiceScanning(true)
        assertTrue(vm.isVoiceScanning.value)
        assertEquals(initialNonce + 2L, vm.scanRippleNonce.value)

        vm.resetToHomepageFromBackground()
        assertFalse("Voice scanning must stop when returning from background", vm.isVoiceScanning.value)
    }

    @Test
    fun `assistant system prompt enforces Rabbit AI identity executive tone and forbids ZynxOS self-intro`() {
        val engine = com.example.data.ai.RabbitEnterpriseAiEngine()
        val prompt = engine.buildSystemPrompt(
            isArabic = false,
            userName = "Guest",
            customPrompt = null,
            userQuery = "Who are you?"
        )
        assertTrue(prompt.contains("Rabbit AI"))
        assertTrue(prompt.contains("Rabbit Mobility"))
        assertTrue(prompt.contains("Never say \"Hi, I'm ZynxOS 3\""))
        assertTrue(prompt.contains("EXECUTIVE TONE"))
    }

    @Test
    fun `pure OLED dark and Gemini light theme tokens and ViewModel theme toggle behave cleanly`() {
        assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), com.example.ui.theme.SurfaceDark)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF131314), com.example.ui.theme.SurfaceElevated)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFECEEF2), com.example.ui.theme.LightBackground)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF1F1F1F), com.example.ui.theme.LightTextPrimary)

        val vm = RabbitViewModel(app)
        assertEquals(com.example.ui.theme.AppThemeMode.SYSTEM, vm.themeMode.value)

        vm.setThemeMode(com.example.ui.theme.AppThemeMode.LIGHT)
        assertEquals(com.example.ui.theme.AppThemeMode.LIGHT, vm.themeMode.value)

        vm.setThemeMode(com.example.ui.theme.AppThemeMode.DARK)
        assertEquals(com.example.ui.theme.AppThemeMode.DARK, vm.themeMode.value)

        vm.setThemeMode(com.example.ui.theme.AppThemeMode.SYSTEM)
        assertEquals(com.example.ui.theme.AppThemeMode.SYSTEM, vm.themeMode.value)
    }

    @Test
    fun `maplibre html adapts tile theme cleanly between dark OLED charcoal and light Gemini mist`() {
        val darkHtml = com.example.ui.components.buildMapLibreHtml(30.0444, 31.2357, isDark = true)
        assertTrue(darkHtml.contains("basemaps.cartocdn.com/dark_all"))
        assertTrue(darkHtml.contains("#131314"))

        val lightHtml = com.example.ui.components.buildMapLibreHtml(30.0444, 31.2357, isDark = false)
        assertTrue(lightHtml.contains("basemaps.cartocdn.com/rastertiles/voyager"))
        assertTrue(lightHtml.contains("#ECEEF2"))
    }
}
