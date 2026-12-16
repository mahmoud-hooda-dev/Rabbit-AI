package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.location.LocationManager
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricScooter
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.mobility.GoogleMapsRouteService
import com.example.data.mobility.LiveTrafficRouteResult
import com.example.data.mobility.MapPlacePoint
import com.example.data.mobility.RouteBatteryEstimator
import com.example.data.mobility.ScooterRideMode
import com.example.data.mobility.TrafficCongestionLevel
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RabbitMint
import com.example.ui.theme.RealLiquidGlassSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZynxCyanGlow
import com.example.ui.theme.ZynxElectricBlue
import com.example.util.AppBackgroundResetGuard
import com.example.util.rememberLiquidHaptics
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private enum class MapPickTarget {
    FROM,
    DESTINATION
}

enum class EstimatorMapStyle(
    val labelEn: String,
    val labelAr: String,
    val shortCode: String
) {
    DARK("Dark", "داكن", "DARK"),
    STANDARD("Standard", "عادي", "STANDARD"),
    SATELLITE("Satellite", "أقمار", "SATELLITE"),
    HYBRID("Hybrid", "هجين", "HYBRID"),
    TERRAIN("Terrain", "تضاريس", "TERRAIN");

    companion object {
        val NORMAL = DARK
        val TERRAIN_3D = DARK
    }
}

private class LeafletBridge(
    private val onTapCallback: (Double, Double) -> Unit,
    private val onReadyCallback: () -> Unit,
    private val onFailedCallback: () -> Unit
) {
    @JavascriptInterface
    fun onMapTap(lat: Double, lng: Double) {
        onTapCallback(lat, lng)
    }

    @JavascriptInterface
    fun onMapReady() {
        onReadyCallback()
    }

    @JavascriptInterface
    fun onMapLoadFailed() {
        onFailedCallback()
    }
}

data class MapAssistantCommand(
    val nonce: Long = System.currentTimeMillis(),
    val targetStyle: EstimatorMapStyle? = null,
    val enable3dTilt: Boolean? = null,
    val searchPlace: String? = null,
    val routeFrom: String? = null,
    val routeTo: String? = null
)

/**
 * Full-Screen Built-In Interactive Route & Battery Estimator:
 * - Launches edge-to-edge full-screen map (no cramped Dialog + verticalScroll conflict).
 * - Requests GPS runtime permission, auto-centers on user's live location, resolves current street/area & city,
 *   and pre-fills "From" with the user's current street/area.
 * - Focuses search and autocomplete on the user's current city and nearby districts (not country).
 * - Supports 4 map modes: Normal, Satellite, Hybrid, and 3D Tilt/Terrain.
 * - Renders free MapLibre GL JS (Carto Voyager, Esri World Imagery, Hybrid overlay, 60° 3D buildings) with zero API keys.
 */
@Composable
fun SmartRouteEstimatorDialog(
    isArabic: Boolean,
    isDark: Boolean,
    initialCommand: MapAssistantCommand? = null,
    onCommandConsumed: () -> Unit = {},
    onScanTriggered: () -> Unit = {},
    onDismiss: () -> Unit,
    onAskAiAboutRoute: (LiveTrafficRouteResult) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val haptics = rememberLiquidHaptics()

    var detectedCity by remember { mutableStateOf("Cairo") }
    var cityBiasLat by remember { mutableStateOf(30.0444) }
    var cityBiasLng by remember { mutableStateOf(31.2357) }
    var userLiveLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var hasUserEditedFrom by remember { mutableStateOf(false) }
    var isLocatingUser by remember { mutableStateOf(false) }
    var locationNotice by remember { mutableStateOf<String?>(null) }

    val quickPlaces = remember(detectedCity, cityBiasLat, cityBiasLng) {
        GoogleMapsRouteService.defaultQuickPlaces(detectedCity, cityBiasLat, cityBiasLng)
    }

    var fromPlace by remember { mutableStateOf(quickPlaces.first()) }
    var toPlace by remember { mutableStateOf(quickPlaces.getOrElse(2) { quickPlaces.last() }) }
    var fromQuery by remember { mutableStateOf(fromPlace.name) }
    var toQuery by remember { mutableStateOf(toPlace.name) }

    var activeSearchField by remember { mutableStateOf<MapPickTarget?>(null) }
    var mapTapTarget by remember { mutableStateOf(MapPickTarget.DESTINATION) }
    var isMapPickMode by remember { mutableStateOf(false) }
    var selectedMapStyle by remember { mutableStateOf(EstimatorMapStyle.DARK) }
    var is3dTiltEnabled by remember { mutableStateOf(false) }
    var isBottomCardExpanded by remember { mutableStateOf(true) }
    var recenterTriggerNonce by remember { mutableIntStateOf(0) }
    var fitRouteTriggerNonce by remember { mutableIntStateOf(1) }
    var scanRippleKey by remember { mutableIntStateOf(0) }

    BackHandler {
        when {
            isMapPickMode -> isMapPickMode = false
            activeSearchField != null -> {
                activeSearchField = null
                focusManager.clearFocus()
            }
            else -> onDismiss()
        }
    }

    var searchSuggestions by remember { mutableStateOf<List<MapPlacePoint>>(emptyList()) }
    var isSearchingPlaces by remember { mutableStateOf(false) }

    var selectedMode by remember { mutableStateOf(ScooterRideMode.ECO) }
    var ratePerMinInput by remember { mutableStateOf("3") }
    val parsedRatePerMin = ratePerMinInput.toFloatOrNull()?.coerceIn(0f, 500f) ?: selectedMode.costPerMinEgp

    var isFetchingRoute by remember { mutableStateOf(false) }
    var routeEstimate by remember {
        mutableStateOf(
            GoogleMapsRouteService.computeEstimateFromMetrics(
                from = fromPlace,
                to = toPlace,
                rideMode = selectedMode,
                ratePerMinEgp = parsedRatePerMin,
                roadDistanceMeters = 3800,
                trafficRatioFromDirections = null,
                isRealTimeGoogleTraffic = false,
                polylinePoints = emptyList()
            )
        )
    }

    // Location permission tracking & helper
    var hasLocationPermission by remember {
        mutableStateOf(hasAnyLocationPermission(context))
    }

    val centerOnLiveGps: (Boolean) -> Unit = { forceOverwriteFrom ->
        scope.launch {
            if (!hasAnyLocationPermission(context)) {
                locationNotice = if (isArabic) "فعّل إذن الموقع للتركيز على موقعك الحالي" else "Enable GPS permission to center on your live street"
                return@launch
            }
            isLocatingUser = true
            scanRippleKey++
            onScanTriggered()
            locationNotice = null
            val coords = fetchCurrentGpsCoordinates(context)
            if (coords != null) {
                val (lat, lng) = coords
                userLiveLocation = lat to lng
                cityBiasLat = lat
                cityBiasLng = lng
                recenterTriggerNonce++

                val resolved = GoogleMapsRouteService.reverseGeocodeWithCity(context, lat, lng)
                detectedCity = resolved.cityName

                if (forceOverwriteFrom || !hasUserEditedFrom) {
                    fromPlace = resolved.point
                    fromQuery = resolved.point.name
                    val distToCurrentDestKm = RouteBatteryEstimator.haversineKm(lat, lng, toPlace.lat, toPlace.lng)
                    if (distToCurrentDestKm > 45f) {
                        val cityChoices = GoogleMapsRouteService.defaultQuickPlaces(resolved.cityName, lat, lng)
                        val nearbyDest = cityChoices.firstOrNull {
                            val d = RouteBatteryEstimator.haversineKm(lat, lng, it.lat, it.lng)
                            d in 0.35f..45f
                        } ?: MapPlacePoint(
                            name = if (isArabic) "وجهة قريبة" else "Nearby Destination",
                            subtitle = resolved.cityName,
                            lat = lat + 0.012,
                            lng = lng + 0.014
                        )
                        toPlace = nearbyDest
                        toQuery = nearbyDest.name
                    }
                    fitRouteTriggerNonce++
                }
            } else {
                locationNotice = if (isArabic) "تعذر التقاط إشارة GPS الآن — اضغط على الخريطة أو ابحث"
                else "GPS signal unavailable — search your city or tap anywhere on the map"
            }
            isLocatingUser = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            hasAnyLocationPermission(context)
        hasLocationPermission = granted
        if (granted) {
            centerOnLiveGps(true)
        } else {
            locationNotice = if (isArabic) "تم رفض إذن الموقع — يمكنك البحث أو الضغط على الخريطة"
            else "Location permission denied — use search or tap anywhere on the map"
        }
    }

    // Request GPS permission automatically when opening the estimator, or fetch GPS immediately if granted
    LaunchedEffect(Unit) {
        if (hasAnyLocationPermission(context)) {
            hasLocationPermission = true
            centerOnLiveGps(true)
        } else {
            AppBackgroundResetGuard.suppressNextReset()
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Free MapLibre GL JS + Nominatim + OSRM map engine (zero API keys or Google Maps SDK required)

    // Execute in-app map commands triggered by Rabbit AI assistant (layer switch, place search, or route)
    LaunchedEffect(initialCommand?.nonce) {
        val cmd = initialCommand ?: return@LaunchedEffect
        cmd.targetStyle?.let { style ->
            selectedMapStyle = style
        }
        cmd.enable3dTilt?.let { tilt ->
            is3dTiltEnabled = tilt
        }
        val fromCmd = cmd.routeFrom?.trim().orEmpty()
        val toCmd = cmd.routeTo?.trim().orEmpty()
        val searchCmd = cmd.searchPlace?.trim().orEmpty()

        if (fromCmd.isNotBlank() && toCmd.isNotBlank()) {
            val fromMatches = GoogleMapsRouteService.searchPlaces(
                query = fromCmd,
                biasCity = detectedCity,
                biasLat = cityBiasLat,
                biasLng = cityBiasLng
            )
            val toMatches = GoogleMapsRouteService.searchPlaces(
                query = toCmd,
                biasCity = detectedCity,
                biasLat = cityBiasLat,
                biasLng = cityBiasLng
            )
            fromMatches.firstOrNull()?.let { matchedFrom ->
                hasUserEditedFrom = true
                fromPlace = matchedFrom
                fromQuery = matchedFrom.name
                cityBiasLat = matchedFrom.lat
                cityBiasLng = matchedFrom.lng
            }
            toMatches.firstOrNull()?.let { matchedTo ->
                toPlace = matchedTo
                toQuery = matchedTo.name
            }
            activeSearchField = null
            fitRouteTriggerNonce++
        } else if (searchCmd.isNotBlank()) {
            toQuery = searchCmd
            val matches = GoogleMapsRouteService.searchPlaces(
                query = searchCmd,
                biasCity = detectedCity,
                biasLat = cityBiasLat,
                biasLng = cityBiasLng
            )
            val best = matches.firstOrNull()
            if (best != null) {
                toPlace = best
                toQuery = best.name
                activeSearchField = null
                fitRouteTriggerNonce++
            } else {
                activeSearchField = MapPickTarget.DESTINATION
            }
        }
        onCommandConsumed()
    }

    // Debounced city-biased place search
    val activeQueryText = when (activeSearchField) {
        MapPickTarget.FROM -> fromQuery
        MapPickTarget.DESTINATION -> toQuery
        null -> ""
    }
    LaunchedEffect(activeSearchField, activeQueryText, detectedCity, cityBiasLat, cityBiasLng) {
        val target = activeSearchField ?: run {
            searchSuggestions = emptyList()
            return@LaunchedEffect
        }
        isSearchingPlaces = true
        delay(220L)
        val currentText = if (target == MapPickTarget.FROM) fromQuery else toQuery
        searchSuggestions = GoogleMapsRouteService.searchPlaces(
            query = currentText,
            biasCity = detectedCity,
            biasLat = cityBiasLat,
            biasLng = cityBiasLng
        )
        isSearchingPlaces = false
    }

    // Live route + OSRM/Google traffic calculation whenever endpoints, mode, or EGP/min changes
    LaunchedEffect(fromPlace, toPlace, selectedMode, parsedRatePerMin) {
        isFetchingRoute = true
        scanRippleKey++
        onScanTriggered()
        routeEstimate = GoogleMapsRouteService.fetchTrafficRoute(
            from = fromPlace,
            to = toPlace,
            rideMode = selectedMode,
            ratePerMinEgp = parsedRatePerMin
        )
        isFetchingRoute = false
    }

    val panelBg = if (isDark) Color(0xB3131314) else Color(0xB3ECEEF2)
    val panelElevated = if (isDark) Color(0x991C1C1E) else Color(0xCCF4F5F8)
    val borderColor = Color.Transparent
    val textPrimary = if (isDark) TextPrimary else LightTextPrimary
    val textSecondary = if (isDark) TextSecondary else LightTextSecondary

    val trafficColor = when (routeEstimate.trafficLevel) {
        TrafficCongestionLevel.SMOOTH -> RabbitMint
        TrafficCongestionLevel.MODERATE -> Color(0xFFF59E0B)
        TrafficCongestionLevel.HEAVY -> Color(0xFFFB7185)
    }

    val onMapCoordinatePicked: (Double, Double) -> Unit = { lat, lng ->
        haptics.lightTick()
        activeSearchField = null
        val targetNow = mapTapTarget
        if (targetNow == MapPickTarget.FROM) {
            hasUserEditedFrom = true
        }
        val tempLabel = if (targetNow == MapPickTarget.FROM) {
            if (isArabic) "جاري تحديد الشارع..." else "Pinning origin..."
        } else {
            if (isArabic) "جاري تحديد الوجهة..." else "Pinning destination..."
        }
        val immediatePoint = MapPlacePoint(
            name = tempLabel,
            subtitle = detectedCity,
            lat = lat,
            lng = lng
        )
        if (targetNow == MapPickTarget.FROM) {
            fromPlace = immediatePoint
            fromQuery = tempLabel
        } else {
            toPlace = immediatePoint
            toQuery = tempLabel
        }
        scope.launch {
            val resolved = GoogleMapsRouteService.reverseGeocodeWithCity(context, lat, lng)
            detectedCity = resolved.cityName
            cityBiasLat = lat
            cityBiasLng = lng
            if (targetNow == MapPickTarget.FROM) {
                fromPlace = resolved.point
                fromQuery = resolved.point.name
            } else {
                toPlace = resolved.point
                toQuery = resolved.point.name
            }
            fitRouteTriggerNonce++
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF000000) else LightBackground)
            .testTag("smart_route_estimator_dialog")
    ) {
        // 1. FULL-SCREEN BUILT-IN INTERACTIVE MAPLIBRE GL JS MAP (ZERO API KEY REQUIRED)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("google_maps_estimator_container")
        ) {
            LiveLeafletTileMapView(
                fromPlace = fromPlace,
                toPlace = toPlace,
                userLiveLocation = userLiveLocation,
                polylinePoints = routeEstimate.polylinePoints,
                mapStyle = selectedMapStyle,
                is3dTiltEnabled = is3dTiltEnabled,
                recenterNonce = recenterTriggerNonce,
                fitRouteNonce = fitRouteTriggerNonce,
                isDark = isDark,
                onTapCoordinates = onMapCoordinatePicked
            )
            WaterRippleScanWaveCanvas(
                triggerKey = scanRippleKey,
                isActiveContinuous = isLocatingUser || isFetchingRoute,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. FLOATING TOP BAR (Full-Map Pick Header OR Compact Search Bar)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isMapPickMode) {
                // Unobstructed "Choose from Map" compact top switcher bar (Borderless Liquid Blurry)
                RealLiquidGlassSurface(
                    isDark = isDark,
                    shape = RoundedCornerShape(24.dp),
                    blurRadiusPx = 88f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_pick_mode_header")
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.lightTick()
                            isMapPickMode = false
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0x1E64748B))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to search",
                            tint = textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(panelElevated)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MapPickTarget.entries.forEach { target ->
                            val selected = mapTapTarget == target
                            val accent = if (target == MapPickTarget.FROM) RabbitMint else ZynxCyanGlow
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) accent.copy(alpha = 0.24f) else Color.Transparent)
                                    .clickable {
                                        haptics.lightTick()
                                        mapTapTarget = target
                                    }
                                    .padding(vertical = 6.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (target) {
                                        MapPickTarget.FROM -> if (isArabic) "اختر نقطة البداية" else "Pick From"
                                        MapPickTarget.DESTINATION -> if (isArabic) "اختر الوجهة" else "Pick Destination"
                                    },
                                    color = if (selected) accent else textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(RabbitMint.copy(alpha = 0.22f))
                            .clickable {
                                haptics.lightTick()
                                isMapPickMode = false
                                fitRouteTriggerNonce++
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isArabic) "تم" else "Done",
                            color = RabbitMint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                }
            } else {
                RealLiquidGlassSurface(
                    isDark = isDark,
                    shape = RoundedCornerShape(24.dp),
                    blurRadiusPx = 88f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Slim Header: Back + Title (Beta) + City pill + Live Traffic indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0x1E64748B))
                                .testTag("close_route_estimator_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    append(if (isArabic) "حاسبة المسار " else "Smart Route ")
                                    withStyle(
                                        SpanStyle(
                                            color = ZynxCyanGlow,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    ) {
                                        append("(Beta)")
                                    }
                                },
                                color = textPrimary,
                                fontFamily = OrbitronFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RabbitMint.copy(alpha = 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationCity,
                                    contentDescription = null,
                                    tint = RabbitMint,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = detectedCity,
                                    color = RabbitMint,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        if (isFetchingRoute || isLocatingUser) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 1.8.dp,
                                color = ZynxCyanGlow
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Traffic,
                                contentDescription = "Live Traffic",
                                tint = trafficColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    // Search Inputs Row: From & Destination (with explicit "Map" option pill) + Swap
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            FloatingSearchFieldRow(
                                value = fromQuery,
                                placeholder = if (isArabic) "من (ابحث في $detectedCity أو اختر من الخريطة)" else "From (Search $detectedCity or pick Map)",
                                dotColor = RabbitMint,
                                isActiveField = activeSearchField == MapPickTarget.FROM,
                                isTapTarget = mapTapTarget == MapPickTarget.FROM,
                                isArabic = isArabic,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                fieldBg = panelElevated,
                                borderColor = borderColor,
                                testTag = "route_from_search_input",
                                onFocus = { activeSearchField = MapPickTarget.FROM },
                                onValueChange = {
                                    hasUserEditedFrom = true
                                    fromQuery = it
                                    activeSearchField = MapPickTarget.FROM
                                },
                                onClear = {
                                    hasUserEditedFrom = true
                                    fromQuery = ""
                                    activeSearchField = MapPickTarget.FROM
                                },
                                onSelectMapPinMode = {
                                    haptics.lightTick()
                                    keyboardController?.hide()
                                    activeSearchField = null
                                    focusManager.clearFocus()
                                    mapTapTarget = MapPickTarget.FROM
                                    isMapPickMode = true
                                }
                            )

                            FloatingSearchFieldRow(
                                value = toQuery,
                                placeholder = if (isArabic) "إلى (ابحث في $detectedCity أو اختر من الخريطة)" else "Destination (Search $detectedCity or pick Map)",
                                dotColor = ZynxCyanGlow,
                                isActiveField = activeSearchField == MapPickTarget.DESTINATION,
                                isTapTarget = mapTapTarget == MapPickTarget.DESTINATION,
                                isArabic = isArabic,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                fieldBg = panelElevated,
                                borderColor = borderColor,
                                testTag = "route_destination_search_input",
                                onFocus = { activeSearchField = MapPickTarget.DESTINATION },
                                onValueChange = {
                                    toQuery = it
                                    activeSearchField = MapPickTarget.DESTINATION
                                },
                                onClear = {
                                    toQuery = ""
                                    activeSearchField = MapPickTarget.DESTINATION
                                },
                                onSelectMapPinMode = {
                                    haptics.lightTick()
                                    keyboardController?.hide()
                                    activeSearchField = null
                                    focusManager.clearFocus()
                                    mapTapTarget = MapPickTarget.DESTINATION
                                    isMapPickMode = true
                                }
                            )
                        }

                        // Swap button
                        IconButton(
                            onClick = {
                                haptics.lightTick()
                                keyboardController?.hide()
                                hasUserEditedFrom = true
                                val prevFrom = fromPlace
                                fromPlace = toPlace
                                toPlace = prevFrom
                                fromQuery = fromPlace.name
                                toQuery = toPlace.name
                                activeSearchField = null
                                focusManager.clearFocus()
                                fitRouteTriggerNonce++
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0x2238BDF8))
                                .testTag("swap_route_endpoints_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Swap From and Destination",
                                tint = ZynxCyanGlow,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Quick City District Chips (hidden when dropdown open so map stays visible)
                    if (activeSearchField == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            quickPlaces.take(6).forEach { spot ->
                                val isSelected = (mapTapTarget == MapPickTarget.FROM && fromPlace.name == spot.name) ||
                                    (mapTapTarget == MapPickTarget.DESTINATION && toPlace.name == spot.name)
                                val accent = if (mapTapTarget == MapPickTarget.FROM) RabbitMint else ZynxCyanGlow
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) accent.copy(alpha = 0.22f)
                                            else if (isDark) Color(0x1EFFFFFF) else LightSurfaceElevated
                                        )
                                        .clickable {
                                            haptics.lightTick()
                                            keyboardController?.hide()
                                            if (mapTapTarget == MapPickTarget.FROM) {
                                                hasUserEditedFrom = true
                                                fromPlace = spot
                                                fromQuery = spot.name
                                            } else {
                                                toPlace = spot
                                                toQuery = spot.name
                                            }
                                            activeSearchField = null
                                            focusManager.clearFocus()
                                            fitRouteTriggerNonce++
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = spot.name,
                                        color = if (isSelected) accent else textSecondary,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // City-Biased Autocomplete Dropdown + "Choose on Map instead" option footer
                    AnimatedVisibility(
                        visible = activeSearchField != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(panelElevated)
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (activeSearchField == MapPickTarget.FROM) {
                                        if (isArabic) "أماكن قريبة في $detectedCity (من)" else "Places near $detectedCity (From)"
                                    } else {
                                        if (isArabic) "أماكن قريبة في $detectedCity (الوجهة)" else "Places near $detectedCity (Destination)"
                                    },
                                    color = ZynxCyanGlow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isSearchingPlaces) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.6.dp,
                                            color = ZynxCyanGlow
                                        )
                                    }
                                    Text(
                                        text = if (isArabic) "إغلاق" else "Hide",
                                        color = textSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                activeSearchField = null
                                                focusManager.clearFocus()
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (searchSuggestions.isEmpty() && !isSearchingPlaces) {
                                Text(
                                    text = if (isArabic) "لا توجد نتائج — اختر الموقع من الخريطة مباشرة"
                                    else "No results found — choose directly on the map below",
                                    color = textSecondary,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(8.dp)
                                )
                            } else {
                                searchSuggestions.take(4).forEachIndexed { idx, place ->
                                    val distFromCityKm = RouteBatteryEstimator.haversineKm(
                                        cityBiasLat,
                                        cityBiasLng,
                                        place.lat,
                                        place.lng
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable {
                                                haptics.lightTick()
                                                keyboardController?.hide()
                                                if (activeSearchField == MapPickTarget.FROM) {
                                                    hasUserEditedFrom = true
                                                    fromPlace = place
                                                    fromQuery = place.name
                                                } else {
                                                    toPlace = place
                                                    toQuery = place.name
                                                }
                                                activeSearchField = null
                                                focusManager.clearFocus()
                                                fitRouteTriggerNonce++
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("maps_search_result_$idx"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (place.isHub) Icons.Default.ElectricScooter else Icons.Default.Search,
                                            contentDescription = null,
                                            tint = if (place.isHub) RabbitMint else ZynxCyanGlow,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = place.name,
                                                color = textPrimary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = place.subtitle,
                                                color = textSecondary,
                                                fontSize = 9.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = GoogleMapsRouteService.formatDistance((distFromCityKm * 1000f).roundToInt(), isArabic),
                                            color = ZynxCyanGlow,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (idx < minOf(searchSuggestions.size, 4) - 1) {
                                        HorizontalDivider(color = borderColor.copy(alpha = 0.2f))
                                    }
                                }
                            }

                            // Explicit "Choose on Map" option inside search dropdown
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ZynxCyanGlow.copy(alpha = 0.14f))
                                    .clickable {
                                        haptics.lightTick()
                                        keyboardController?.hide()
                                        mapTapTarget = activeSearchField ?: mapTapTarget
                                        activeSearchField = null
                                        focusManager.clearFocus()
                                        isMapPickMode = true
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddLocationAlt,
                                    contentDescription = null,
                                    tint = if (isDark) ZynxCyanGlow else Color(0xFF0284C7),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isArabic) "أو اختر الموقع مباشرة من الخريطة" else "Or choose location directly on Map",
                                    color = if (isDark) ZynxCyanGlow else Color(0xFF0284C7),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                }
            }

            // Optional brief GPS notice banner
            if (locationNotice != null) {
                RealLiquidGlassSurface(
                    isDark = isDark,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable { locationNotice = null }
                ) {
                    Text(
                        text = locationNotice.orEmpty(),
                        color = textSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 3. FLOATING BOTTOM AREA: MY LOCATION GPS FAB + COMPACT ROUTE CALCULATION CARD
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Map Modes + 3D Tilt Liquid Glass Switcher Pill + "My Location" GPS FAB
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RealLiquidGlassSurface(
                    isDark = isDark,
                    shape = RoundedCornerShape(24.dp),
                    blurRadiusPx = 88f,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("map_modes_switcher_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        EstimatorMapStyle.entries.forEach { style ->
                            val isSelected = selectedMapStyle == style
                            val chipBg = if (isSelected) {
                                if (isDark) Color(0x3010D876) else Color(0x280D9458)
                            } else {
                                Color.Transparent
                            }
                            val chipTextColor = if (isSelected) {
                                if (isDark) RabbitMint else Color(0xFF047857)
                            } else {
                                textSecondary
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(chipBg)
                                    .clickable {
                                        haptics.lightTick()
                                        selectedMapStyle = style
                                    }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                                    .testTag("map_mode_${style.shortCode.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isArabic) style.labelAr else style.labelEn,
                                    color = chipTextColor,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }

                        // Subtle divider + Independent 3D Tilt toggle
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(if (isDark) Color(0x26FFFFFF) else Color(0x22131314))
                        )

                        val tiltBg = if (is3dTiltEnabled) {
                            if (isDark) Color(0x3000F0FF) else Color(0x280284C7)
                        } else {
                            Color.Transparent
                        }
                        val tiltColor = if (is3dTiltEnabled) {
                            if (isDark) ZynxCyanGlow else Color(0xFF0369A1)
                        } else {
                            textSecondary
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tiltBg)
                                .clickable {
                                    haptics.lightTick()
                                    is3dTiltEnabled = !is3dTiltEnabled
                                }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                .testTag("map_mode_3d_tilt"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "ثلاثي 3D" else "3D Tilt",
                                color = tiltColor,
                                fontSize = 10.sp,
                                fontWeight = if (is3dTiltEnabled) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                RealLiquidGlassSurface(
                    isDark = isDark,
                    shape = CircleShape,
                    blurRadiusPx = 88f,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            haptics.lightTick()
                            if (hasAnyLocationPermission(context)) {
                                hasLocationPermission = true
                                centerOnLiveGps(true)
                            } else {
                                AppBackgroundResetGuard.suppressNextReset()
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                        .testTag("my_location_gps_button")
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (isLocatingUser) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = if (isDark) Color(0xFFE5E7EB) else Color(0xFF1F1F1F)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = "My Location",
                                tint = if (hasLocationPermission) RabbitMint else textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Card: Slim Confirmation Bar in Map Pick Mode OR Route Calculation Card
            if (isMapPickMode) {
                val activePlace = if (mapTapTarget == MapPickTarget.FROM) fromPlace else toPlace
                val targetAccent = if (mapTapTarget == MapPickTarget.FROM) RabbitMint else if (isDark) ZynxCyanGlow else Color(0xFF0284C7)
                RealLiquidGlassSurface(
                    isDark = isDark,
                    shape = RoundedCornerShape(24.dp),
                    blurRadiusPx = 88f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_pick_confirm_bar")
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(targetAccent)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (mapTapTarget == MapPickTarget.FROM) {
                                if (isArabic) "انقر على الخريطة لتحديد نقطة البداية:" else "Tap map to set From:"
                            } else {
                                if (isArabic) "انقر على الخريطة لتحديد الوجهة:" else "Tap map to set Destination:"
                            },
                            color = targetAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${activePlace.name} • ${activePlace.subtitle}",
                            color = textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            haptics.successRipple()
                            isMapPickMode = false
                            fitRouteTriggerNonce++
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = targetAccent,
                            contentColor = if (isDark) Color(0xFF040814) else Color.White
                        ),
                        modifier = Modifier.testTag("confirm_map_pick_button")
                    ) {
                        Text(
                            text = if (isArabic) "تأكيد" else "Confirm",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                }
            } else {
                // Compact Floating Bottom Route Calculation Card (Borderless Liquid Blurry)
                RealLiquidGlassSurface(
                    isDark = isDark,
                    shape = RoundedCornerShape(26.dp),
                    blurRadiusPx = 88f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("in_map_route_summary_hud")
                ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Route summary formula line + expand/collapse chevron
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = routeEstimate.formattedMapHeadline(isArabic),
                                color = textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = routeEstimate.formattedMapMetrics(isArabic),
                                color = ZynxCyanGlow,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(
                            onClick = {
                                haptics.lightTick()
                                isBottomCardExpanded = !isBottomCardExpanded
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = if (isBottomCardExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                contentDescription = if (isBottomCardExpanded) "Collapse controls" else "Expand controls",
                                tint = textSecondary
                            )
                        }
                    }

                    AnimatedVisibility(visible = isBottomCardExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            // Compact EGP / min + Quick Presets + Ride Modes
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                // EGP/min input box
                                Row(
                                    modifier = Modifier
                                        .width(118.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(panelElevated)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicTextField(
                                        value = ratePerMinInput,
                                        onValueChange = { raw ->
                                            val filtered = raw.filter { it.isDigit() || it == '.' }
                                            if (filtered.count { it == '.' } <= 1) {
                                                ratePerMinInput = filtered
                                            }
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        cursorBrush = SolidColor(Color(0xFFC084FC)),
                                        textStyle = TextStyle(
                                            color = textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("route_money_per_min_input")
                                    )
                                    Text(
                                        text = if (isArabic) "ج/د" else "EGP/m",
                                        color = Color(0xFFC084FC),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Quick EGP/min chips (Base 3, Pro 3.35, Ultra 3.95)
                                listOf("3", "3.35", "3.95").forEach { preset ->
                                    val active = ratePerMinInput == preset ||
                                        (preset == "3" && (ratePerMinInput == "3.0" || ratePerMinInput == "3.00"))
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) Color(0x33C084FC) else panelElevated)
                                            .clickable {
                                                haptics.lightTick()
                                                ratePerMinInput = preset
                                                selectedMode = when (preset) {
                                                    "3" -> ScooterRideMode.ECO
                                                    "3.35" -> ScooterRideMode.STANDARD
                                                    "3.95" -> ScooterRideMode.SPORT
                                                    else -> selectedMode
                                                }
                                            }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = preset,
                                            color = if (active) (if (isDark) Color(0xFFE9D5FF) else Color(0xFF7E22CE)) else textPrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Compact Scooter Ride Mode Pills (Base 3 -> Pro 3.35 -> Ultra 3.95 EGP/min)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ScooterRideMode.entries.forEach { mode ->
                                    val isSelected = selectedMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) Color(0x2800F0FF) else panelElevated)
                                            .clickable {
                                                haptics.lightTick()
                                                selectedMode = mode
                                                ratePerMinInput = when (mode) {
                                                    ScooterRideMode.ECO -> "3"
                                                    ScooterRideMode.STANDARD -> "3.35"
                                                    ScooterRideMode.SPORT -> "3.95"
                                                }
                                            }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isArabic) mode.labelAr else mode.labelEn,
                                            color = if (isSelected) (if (isDark) ZynxCyanGlow else Color(0xFF0284C7)) else textPrimary,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Compact Ask AI CTA
                            Button(
                                onClick = {
                                    haptics.successRipple()
                                    onAskAiAboutRoute(routeEstimate)
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color(0xFF040814)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.horizontalGradient(listOf(RabbitMint, ZynxCyanGlow, ZynxElectricBlue)))
                                    .testTag("ask_ai_about_route_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ElectricScooter,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isArabic) "اسأل Rabbit AI عن المسار" else "Ask Rabbit AI About This Route",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun FloatingSearchFieldRow(
    value: String,
    placeholder: String,
    dotColor: Color,
    isActiveField: Boolean,
    isTapTarget: Boolean,
    isArabic: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    fieldBg: Color,
    borderColor: Color,
    testTag: String,
    onFocus: () -> Unit,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    onSelectMapPinMode: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActiveField) fieldBg else fieldBg.copy(alpha = 0.86f))
            .padding(start = 9.dp, end = 5.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )

        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                cursorBrush = SolidColor(dotColor),
                textStyle = TextStyle(
                    color = textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onFocus() }
                    .testTag(testTag)
            )
        }

        if (value.isNotEmpty()) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Clear",
                tint = textSecondary,
                modifier = Modifier
                    .size(14.dp)
                    .clickable(onClick = onClear)
            )
        }

        // Clear, unmistakable "Map" option button alongside text search
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (isTapTarget) dotColor.copy(alpha = 0.22f) else Color(0x1864748B))
                .clickable(onClick = onSelectMapPinMode)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Place,
                contentDescription = "Choose on map",
                tint = if (isTapTarget) dotColor else textSecondary,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = if (isArabic) "خريطة" else "Map",
                color = if (isTapTarget) dotColor else textSecondary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Full-Screen Interactive MapLibre GL JS WebView Map:
 * - Transparent WebView background + MIXED_CONTENT_ALWAYS_ALLOW + hardware acceleration so it NEVER renders black.
 * - Normal: Daytime Carto Voyager street map, 0° top-down view.
 * - Satellite: High-res Esri World Imagery aerial photography (no street overlays).
 * - Hybrid: Esri World Imagery + glowing cyan road lines + Esri Transportation + Carto/Esri labels.
 * - 3D Tilt: 60° camera pitch, directional lighting/shadows, and real fill-extrusion 3D buildings via OpenFreeMap.
 * - Automatically falls back to Leaflet + CSS 3D perspective if WebGL is unsupported, or OfflineCityCanvasFallback offline.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveLeafletTileMapView(
    fromPlace: MapPlacePoint,
    toPlace: MapPlacePoint,
    userLiveLocation: Pair<Double, Double>?,
    polylinePoints: List<Pair<Double, Double>>,
    mapStyle: EstimatorMapStyle,
    is3dTiltEnabled: Boolean,
    recenterNonce: Int,
    fitRouteNonce: Int,
    isDark: Boolean,
    onTapCoordinates: (Double, Double) -> Unit
) {
    val isRobolectric = remember {
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    }
    var isWebMapUnavailable by remember { mutableStateOf(false) }

    if (isRobolectric || isWebMapUnavailable) {
        OfflineCityCanvasFallback(
            fromPlace = fromPlace,
            toPlace = toPlace,
            polylinePoints = polylinePoints,
            isDark = isDark,
            onTapCoordinates = onTapCoordinates
        )
        return
    }

    val context = LocalContext.current
    val latestOnTap by rememberUpdatedState(onTapCoordinates)
    var isWebMapReady by remember { mutableStateOf(false) }
    var isDisposing by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val stateJson = remember(fromPlace, toPlace, userLiveLocation, polylinePoints, mapStyle, is3dTiltEnabled) {
        val obj = JSONObject().apply {
            put("fromLat", fromPlace.lat)
            put("fromLng", fromPlace.lng)
            put("fromName", fromPlace.name)
            put("toLat", toPlace.lat)
            put("toLng", toPlace.lng)
            put("toName", toPlace.name)
            put("style", mapStyle.shortCode)
            put("tilt3d", is3dTiltEnabled)
            if (userLiveLocation != null) {
                put("userLat", userLiveLocation.first)
                put("userLng", userLiveLocation.second)
            }
            val ptsArr = JSONArray()
            polylinePoints.forEach { (lat, lng) ->
                ptsArr.put(JSONArray().apply {
                    put(lat)
                    put(lng)
                })
            }
            put("poly", ptsArr)
        }
        obj.toString()
    }

    LaunchedEffect(isWebMapReady) {
        if (!isWebMapReady) return@LaunchedEffect
        val escaped = JSONObject.quote(stateJson)
        webViewRef?.evaluateJavascript("if (window.updateRabbitMap) window.updateRabbitMap($escaped, true);", null)
        webViewRef?.evaluateJavascript("if (window.setRabbitMapMode) window.setRabbitMapMode('${mapStyle.shortCode}', $is3dTiltEnabled);", null)
    }

    LaunchedEffect(isWebMapReady, stateJson) {
        if (!isWebMapReady) return@LaunchedEffect
        val escaped = JSONObject.quote(stateJson)
        webViewRef?.evaluateJavascript("if (window.updateRabbitMap) window.updateRabbitMap($escaped, false);", null)
    }

    LaunchedEffect(isWebMapReady, mapStyle, is3dTiltEnabled) {
        if (!isWebMapReady) return@LaunchedEffect
        webViewRef?.evaluateJavascript("if (window.setRabbitMapMode) window.setRabbitMapMode('${mapStyle.shortCode}', $is3dTiltEnabled);", null)
    }

    LaunchedEffect(isWebMapReady, isDark) {
        if (!isWebMapReady) return@LaunchedEffect
        webViewRef?.evaluateJavascript("if (window.setRabbitThemeDark) window.setRabbitThemeDark($isDark);", null)
    }

    LaunchedEffect(isWebMapReady, recenterNonce) {
        val live = userLiveLocation ?: return@LaunchedEffect
        if (!isWebMapReady || recenterNonce == 0) return@LaunchedEffect
        webViewRef?.evaluateJavascript("if (window.centerOnRabbitPoint) window.centerOnRabbitPoint(${live.first}, ${live.second}, 15.2);", null)
    }

    LaunchedEffect(isWebMapReady, fitRouteNonce) {
        if (!isWebMapReady || fitRouteNonce == 0) return@LaunchedEffect
        val escaped = JSONObject.quote(stateJson)
        webViewRef?.evaluateJavascript("if (window.updateRabbitMap) window.updateRabbitMap($escaped, true);", null)
    }

    DisposableEffect(Unit) {
        onDispose {
            isDisposing = true
            val view = webViewRef
            webViewRef = null
            if (view != null) {
                runCatching {
                    view.webChromeClient = null
                    view.webViewClient = WebViewClient()
                    view.removeJavascriptInterface("AndroidBridge")
                    view.stopLoading()
                    view.onPause()
                    (view.parent as? ViewGroup)?.removeView(view)
                    view.removeAllViews()
                    view.destroy()
                }
            }
        }
    }

    LaunchedEffect(isWebMapReady, isWebMapUnavailable) {
        if (!isWebMapReady && !isWebMapUnavailable) {
            delay(12_000L)
            if (!isWebMapReady) {
                isWebMapUnavailable = true
            }
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = {
            runCatching {
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(AndroidColor.TRANSPARENT)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
                    }
                    isFocusable = true
                    isFocusableInTouchMode = true
                    setOnTouchListener { view, event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN,
                            MotionEvent.ACTION_POINTER_DOWN,
                            MotionEvent.ACTION_MOVE -> {
                                view.parent?.requestDisallowInterceptTouchEvent(true)
                            }
                            MotionEvent.ACTION_UP,
                            MotionEvent.ACTION_CANCEL -> {
                                view.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                        }
                        false
                    }
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                        useWideViewPort = false
                        loadWithOverviewMode = false
                        allowFileAccess = false
                        allowContentAccess = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        userAgentString = "Mozilla/5.0 (Linux; Android 14; RabbitAI) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                    }
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                isWebMapUnavailable = true
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            runCatching {
                                (view?.parent as? ViewGroup)?.removeView(view)
                                view?.destroy()
                            }
                            if (webViewRef === view) {
                                webViewRef = null
                            }
                            if (!isDisposing) {
                                isWebMapUnavailable = true
                            }
                            return true
                        }
                    }
                    val bridge = LeafletBridge(
                        onTapCallback = { lat, lng ->
                            post { latestOnTap(lat, lng) }
                        },
                        onReadyCallback = {
                            post { isWebMapReady = true }
                        },
                        onFailedCallback = {
                            post { isWebMapUnavailable = true }
                        }
                    )
                    addJavascriptInterface(bridge, "AndroidBridge")
                    loadDataWithBaseURL(
                        "https://rabbitmobility.com/",
                        buildMapLibreHtml(fromPlace.lat, fromPlace.lng, isDark),
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webViewRef = this
                }
            }.getOrElse {
                isWebMapUnavailable = true
                android.view.View(context)
            }
        }
    )
}

internal fun buildMapLibreHtml(
    initLat: Double,
    initLng: Double,
    isDark: Boolean = false
): String {
    val initialBgColor = if (isDark) "#131314" else "#ECEEF2"
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=yes" />
          <link rel="stylesheet" href="https://unpkg.com/maplibre-gl@4.7.1/dist/maplibre-gl.css" onerror="this.onerror=null;this.href='https://cdn.jsdelivr.net/npm/maplibre-gl@4.7.1/dist/maplibre-gl.css';" />
          <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.css" onerror="this.onerror=null;this.href='https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.css';" />
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100vw;
              height: 100vh;
              background: transparent;
              overflow: hidden;
              touch-action: none;
            }
            #map {
              position: fixed;
              inset: 0;
              width: 100vw;
              height: 100vh;
              background: $initialBgColor;
              touch-action: none;
              transition: transform 0.55s ease;
              transform-origin: center center;
            }
            .maplibregl-canvas { outline: none; touch-action: none; }
            .maplibregl-ctrl-attrib { font-size: 8.5px !important; opacity: 0.7; }
            .leaflet-container { background: $initialBgColor; touch-action: none; }
            .rabbit-pin {
              display: flex;
              flex-direction: column;
              align-items: center;
              pointer-events: none;
            }
            .rabbit-pin-badge {
              background: rgba(8, 16, 34, 0.92);
              color: #F8FAFC;
              font-family: sans-serif;
              font-size: 10px;
              font-weight: 700;
              padding: 2px 7px;
              border-radius: 8px;
              border: 1.5px solid #00F0FF;
              margin-bottom: 3px;
              white-space: nowrap;
              max-width: 150px;
              overflow: hidden;
              text-overflow: ellipsis;
              box-shadow: 0 2px 8px rgba(0,0,0,0.35);
            }
            .rabbit-pin-badge.from {
              border-color: #10B981;
              color: #A7F3D0;
            }
            .rabbit-pin-dot {
              width: 18px;
              height: 18px;
              border-radius: 50%;
              border: 3px solid #FFFFFF;
              box-shadow: 0 2px 10px rgba(0,0,0,0.45);
            }
            .rabbit-pin-dot.from { background: #10B981; }
            .rabbit-pin-dot.to { background: #00F0FF; }
            .rabbit-user-dot {
              position: relative;
              width: 15px;
              height: 15px;
              border-radius: 50%;
              background: #2563EB;
              border: 3px solid #FFFFFF;
              box-shadow: 0 0 0 4px rgba(37,99,235,0.28);
            }
            .rabbit-user-dot::after {
              content: '';
              position: absolute;
              left: 50%;
              top: 50%;
              width: 16px;
              height: 16px;
              margin-left: -8px;
              margin-top: -8px;
              border-radius: 50%;
              border: 2px solid rgba(56, 189, 248, 0.85);
              background: rgba(16, 216, 118, 0.22);
              animation: rabbitRadarPulse 2.1s cubic-bezier(0.22, 0.61, 0.36, 1) infinite;
              pointer-events: none;
            }
            @keyframes rabbitRadarPulse {
              0% { transform: scale(1); opacity: 0.9; }
              70% { transform: scale(3.4); opacity: 0.14; }
              100% { transform: scale(4.0); opacity: 0; }
            }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script src="https://unpkg.com/maplibre-gl@4.7.1/dist/maplibre-gl.js" onerror="window.__mlUnpkgFailed=true;"></script>
          <script>
            var engine = 'none';
            var mlMap = null;
            var mlReady = false;
            var mlFromMarker = null;
            var mlToMarker = null;
            var mlUserMarker = null;
            var currentStyle = 'DARK';
            var is3dTiltEnabled = false;
            var isDarkMode = ${if (isDark) "true" else "false"};
            var cartoDarkFailed = false;
            var cartoVoyagerFailed = false;
            var openTopoFailed = false;
            var lastData = null;

            // Leaflet fallback state (only used if WebGL fails on a device)
            var lfMap = null;
            var lfLayer = null;
            var lfOverlay1 = null;
            var lfOverlay2 = null;
            var lfFrom = null;
            var lfTo = null;
            var lfUser = null;
            var lfLine = null;

            function hasWebGL() {
              try {
                var c = document.createElement('canvas');
                return !!(window.WebGLRenderingContext && (c.getContext('webgl2') || c.getContext('webgl') || c.getContext('experimental-webgl')));
              } catch (e) {
                return false;
              }
            }

            function safeSetVis(layerId, visible) {
              if (!mlMap || !mlMap.getLayer(layerId)) return;
              try {
                mlMap.setLayoutProperty(layerId, 'visibility', visible ? 'visible' : 'none');
              } catch (e) {}
            }

            function makePinElement(label, cls) {
              var wrap = document.createElement('div');
              wrap.className = 'rabbit-pin';
              var badge = document.createElement('div');
              badge.className = 'rabbit-pin-badge ' + cls;
              badge.textContent = label || '';
              var dot = document.createElement('div');
              dot.className = 'rabbit-pin-dot ' + cls;
              wrap.appendChild(badge);
              wrap.appendChild(dot);
              return wrap;
            }

            function applyMapLibreMode(styleName, tilt3d) {
              if (styleName) currentStyle = styleName;
              if (typeof tilt3d === 'boolean') is3dTiltEnabled = tilt3d;
              if (!mlMap || !mlReady) return;

              var isDarkLayer = currentStyle === 'DARK';
              var isStdLayer = currentStyle === 'STANDARD';
              var isSat = currentStyle === 'SATELLITE';
              var isHybrid = currentStyle === 'HYBRID';
              var isTerrain = currentStyle === 'TERRAIN';

              if ((isHybrid || is3dTiltEnabled) && window.__ensureOpenFreeMapLayers) {
                window.__ensureOpenFreeMapLayers();
              }

              safeSetVis('layer-carto-dark', isDarkLayer && !cartoDarkFailed);
              safeSetVis('layer-osm-dark-fallback', isDarkLayer && cartoDarkFailed);
              safeSetVis('layer-carto-voyager', isStdLayer && !cartoVoyagerFailed);
              safeSetVis('layer-osm-standard-fallback', (isStdLayer && cartoVoyagerFailed) || (isTerrain && openTopoFailed));
              safeSetVis('layer-esri-satellite', isSat || isHybrid);
              safeSetVis('layer-hybrid-roads-glow', isHybrid);
              safeSetVis('layer-esri-boundaries', isHybrid);
              safeSetVis('layer-opentopomap-terrain', isTerrain && !openTopoFailed);
              safeSetVis('layer-3d-buildings', is3dTiltEnabled);

              if (is3dTiltEnabled) {
                try {
                  mlMap.setLight({
                    anchor: 'viewport',
                    color: '#FFFFFF',
                    intensity: 0.72,
                    position: [1.4, 210, 38]
                  });
                } catch (e) {}
                var targetZoom = Math.max(mlMap.getZoom(), 15.2);
                mlMap.easeTo({
                  pitch: 50,
                  bearing: -15,
                  zoom: targetZoom,
                  duration: 650
                });
              } else {
                mlMap.easeTo({
                  pitch: 0,
                  bearing: 0,
                  duration: 500
                });
              }
            }

            function updateMapLibreData(data, fitAll) {
              if (!mlMap || !mlReady) return;

              if (mlFromMarker) { mlFromMarker.remove(); mlFromMarker = null; }
              if (mlToMarker) { mlToMarker.remove(); mlToMarker = null; }
              if (mlUserMarker) { mlUserMarker.remove(); mlUserMarker = null; }

              if (data.userLat && data.userLng) {
                var uEl = document.createElement('div');
                uEl.className = 'rabbit-user-dot';
                mlUserMarker = new maplibregl.Marker({ element: uEl, anchor: 'center' })
                  .setLngLat([data.userLng, data.userLat])
                  .addTo(mlMap);
              }

              mlFromMarker = new maplibregl.Marker({
                element: makePinElement('From: ' + data.fromName, 'from'),
                anchor: 'bottom'
              }).setLngLat([data.fromLng, data.fromLat]).addTo(mlMap);

              mlToMarker = new maplibregl.Marker({
                element: makePinElement('To: ' + data.toName, 'to'),
                anchor: 'bottom'
              }).setLngLat([data.toLng, data.toLat]).addTo(mlMap);

              var pts = (data.poly && data.poly.length >= 2)
                ? data.poly
                : [[data.fromLat, data.fromLng], [data.toLat, data.toLng]];

              var coordsLngLat = pts.map(function(p) { return [p[1], p[0]]; });
              var src = mlMap.getSource('rabbit-route');
              if (src) {
                src.setData({
                  type: 'Feature',
                  geometry: { type: 'LineString', coordinates: coordsLngLat }
                });
              }

              if (fitAll) {
                var bounds = new maplibregl.LngLatBounds();
                coordsLngLat.forEach(function(c) { bounds.extend(c); });
                var mapEl = document.getElementById('map');
                var mapH = (mapEl && mapEl.clientHeight) || window.innerHeight || 600;
                var vPad = Math.max(24, Math.min(185, Math.floor(mapH * 0.24)));
                mlMap.fitBounds(bounds, {
                  padding: { top: vPad, bottom: vPad, left: 42, right: 42 },
                  maxZoom: is3dTiltEnabled ? 16.2 : 15.8,
                  pitch: is3dTiltEnabled ? 50 : 0,
                  bearing: is3dTiltEnabled ? -15 : 0,
                  duration: 650
                });
              }
            }

            function initMapLibre() {
              try {
                if (!window.maplibregl || !hasWebGL()) {
                  return false;
                }
                engine = 'maplibre';
                var baseStyle = {
                  version: 8,
                  name: 'RabbitMobilityMultiMode',
                  sources: {
                    'carto-dark': {
                      type: 'raster',
                      tiles: [
                        'https://a.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}@2x.png',
                        'https://b.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}@2x.png',
                        'https://c.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}@2x.png',
                        'https://d.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}@2x.png'
                      ],
                      tileSize: 256,
                      maxzoom: 20
                    },
                    'carto-voyager': {
                      type: 'raster',
                      tiles: [
                        'https://a.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}@2x.png',
                        'https://b.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}@2x.png',
                        'https://c.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}@2x.png',
                        'https://d.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}@2x.png'
                      ],
                      tileSize: 256,
                      maxzoom: 20
                    },
                    'osm-standard': {
                      type: 'raster',
                      tiles: [
                        'https://tile.openstreetmap.org/{z}/{x}/{y}.png'
                      ],
                      tileSize: 256,
                      maxzoom: 19
                    },
                    'esri-satellite': {
                      type: 'raster',
                      tiles: [
                        'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}'
                      ],
                      tileSize: 256,
                      maxzoom: 19
                    },
                    'esri-boundaries': {
                      type: 'raster',
                      tiles: [
                        'https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/{z}/{y}/{x}'
                      ],
                      tileSize: 256,
                      maxzoom: 19
                    },
                    'opentopomap-terrain': {
                      type: 'raster',
                      tiles: [
                        'https://a.tile.opentopomap.org/{z}/{x}/{y}.png',
                        'https://b.tile.opentopomap.org/{z}/{x}/{y}.png',
                        'https://c.tile.opentopomap.org/{z}/{x}/{y}.png'
                      ],
                      tileSize: 256,
                      maxzoom: 17
                    },
                    'rabbit-route': {
                      type: 'geojson',
                      data: { type: 'FeatureCollection', features: [] }
                    }
                  },
                  layers: [
                    {
                      id: 'bg-day',
                      type: 'background',
                      paint: { 'background-color': '$initialBgColor' }
                    },
                    {
                      id: 'layer-carto-dark',
                      type: 'raster',
                      source: 'carto-dark',
                      layout: { visibility: 'visible' }
                    },
                    {
                      id: 'layer-osm-dark-fallback',
                      type: 'raster',
                      source: 'osm-standard',
                      layout: { visibility: 'none' },
                      paint: {
                        'raster-saturation': -0.88,
                        'raster-brightness-max': 0.34,
                        'raster-brightness-min': 0.04,
                        'raster-contrast': 0.25
                      }
                    },
                    {
                      id: 'layer-carto-voyager',
                      type: 'raster',
                      source: 'carto-voyager',
                      layout: { visibility: 'none' }
                    },
                    {
                      id: 'layer-osm-standard-fallback',
                      type: 'raster',
                      source: 'osm-standard',
                      layout: { visibility: 'none' }
                    },
                    {
                      id: 'layer-esri-satellite',
                      type: 'raster',
                      source: 'esri-satellite',
                      layout: { visibility: 'none' }
                    },
                    {
                      id: 'layer-esri-boundaries',
                      type: 'raster',
                      source: 'esri-boundaries',
                      layout: { visibility: 'none' },
                      paint: { 'raster-opacity': 0.96 }
                    },
                    {
                      id: 'layer-opentopomap-terrain',
                      type: 'raster',
                      source: 'opentopomap-terrain',
                      layout: { visibility: 'none' }
                    },
                    {
                      id: 'route-line-casing',
                      type: 'line',
                      source: 'rabbit-route',
                      layout: { 'line-cap': 'round', 'line-join': 'round' },
                      paint: { 'line-color': '#FFFFFF', 'line-width': 8, 'line-opacity': 0.9 }
                    },
                    {
                      id: 'route-line-main',
                      type: 'line',
                      source: 'rabbit-route',
                      layout: { 'line-cap': 'round', 'line-join': 'round' },
                      paint: { 'line-color': '#00B4D8', 'line-width': 5, 'line-opacity': 0.98 }
                    }
                  ]
                };

                mlMap = new maplibregl.Map({
                  container: 'map',
                  style: baseStyle,
                  center: [$initLng, $initLat],
                  zoom: 14.2,
                  pitch: 0,
                  bearing: 0,
                  maxPitch: 65,
                  interactive: true,
                  dragPan: true,
                  touchZoomRotate: true,
                  scrollZoom: true,
                  doubleClickZoom: true,
                  dragRotate: true,
                  touchPitch: true,
                  pitchWithRotate: true,
                  antialias: false,
                  preserveDrawingBuffer: false,
                  maxTileCacheSize: 20,
                  fadeDuration: 150,
                  pixelRatio: Math.min(window.devicePixelRatio || 1, 1.5),
                  attributionControl: true
                });

                var openFreeMapVectorAdded = false;
                window.__ensureOpenFreeMapLayers = function() {
                  if (openFreeMapVectorAdded || !mlMap || !mlReady) return;
                  openFreeMapVectorAdded = true;
                  try {
                    if (!mlMap.getSource('openfreemap')) {
                      mlMap.addSource('openfreemap', {
                        type: 'vector',
                        url: 'https://tiles.openfreemap.org/planet'
                      });
                    }
                    if (!mlMap.getLayer('layer-hybrid-roads-glow')) {
                      mlMap.addLayer({
                        id: 'layer-hybrid-roads-glow',
                        type: 'line',
                        source: 'openfreemap',
                        'source-layer': 'transportation',
                        minzoom: 11,
                        layout: {
                          visibility: currentStyle === 'HYBRID' ? 'visible' : 'none',
                          'line-cap': 'round',
                          'line-join': 'round'
                        },
                        paint: {
                          'line-color': [
                            'match',
                            ['get', 'class'],
                            'motorway', '#FDE047',
                            'trunk', '#FACC15',
                            'primary', '#00F0FF',
                            'secondary', '#38BDF8',
                            '#7DD3FC'
                          ],
                          'line-width': [
                            'interpolate',
                            ['linear'],
                            ['zoom'],
                            11, 1.2,
                            14, 2.6,
                            17, 5.2
                          ],
                          'line-opacity': 0.85
                        }
                      }, 'route-line-casing');
                    }
                    if (!mlMap.getLayer('layer-3d-buildings')) {
                      mlMap.addLayer({
                        id: 'layer-3d-buildings',
                        type: 'fill-extrusion',
                        source: 'openfreemap',
                        'source-layer': 'building',
                        minzoom: 13,
                        layout: {
                          visibility: is3dTiltEnabled ? 'visible' : 'none'
                        },
                        paint: {
                          'fill-extrusion-color': [
                            'interpolate',
                            ['linear'],
                            ['coalesce', ['get', 'render_height'], 14],
                            0, '#BAE6FD',
                            20, '#60A5FA',
                            55, '#38BDF8',
                            120, '#6366F1'
                          ],
                          'fill-extrusion-height': [
                            'interpolate',
                            ['linear'],
                            ['zoom'],
                            13, 0,
                            14.0, ['max', ['coalesce', ['get', 'render_height'], 16], 10]
                          ],
                          'fill-extrusion-base': ['coalesce', ['get', 'render_min_height'], 0],
                          'fill-extrusion-opacity': 0.88,
                          'fill-extrusion-vertical-gradient': true
                        }
                      }, 'route-line-casing');
                    }
                  } catch (vecErr) {
                    openFreeMapVectorAdded = false;
                  }
                };

                try {
                  var mlCanvas = mlMap.getCanvas();
                  if (mlCanvas) {
                    mlCanvas.addEventListener('webglcontextlost', function(e) {
                      if (e && e.preventDefault) e.preventDefault();
                      try { if (mlMap) mlMap.remove(); } catch (ignore) {}
                      mlMap = null;
                      mlReady = false;
                      bootLeafletFallback();
                    }, false);
                  }
                } catch (ignore) {}

                mlMap.on('load', function() {
                  mlReady = true;
                  applyMapLibreMode(currentStyle, is3dTiltEnabled);
                  if (lastData) {
                    updateMapLibreData(lastData, true);
                  }
                  if (window.AndroidBridge) window.AndroidBridge.onMapReady();
                });

                mlMap.on('click', function(e) {
                  if (window.AndroidBridge) {
                    window.AndroidBridge.onMapTap(e.lngLat.lat, e.lngLat.lng);
                  }
                });

                mlMap.on('error', function(err) {
                  if (err && err.sourceId === 'openfreemap') {
                    return;
                  }
                  if (err && err.sourceId === 'carto-dark' && !cartoDarkFailed) {
                    cartoDarkFailed = true;
                    applyMapLibreMode(currentStyle, is3dTiltEnabled);
                    return;
                  }
                  if (err && err.sourceId === 'carto-voyager' && !cartoVoyagerFailed) {
                    cartoVoyagerFailed = true;
                    applyMapLibreMode(currentStyle, is3dTiltEnabled);
                    return;
                  }
                  if (err && err.sourceId === 'opentopomap-terrain' && !openTopoFailed) {
                    openTopoFailed = true;
                    applyMapLibreMode(currentStyle, is3dTiltEnabled);
                    return;
                  }
                  if (!mlReady && err && err.error && String(err.error.message || '').toLowerCase().indexOf('webgl') !== -1) {
                    try { mlMap.remove(); } catch (ignore) {}
                    mlMap = null;
                    bootLeafletFallback();
                  }
                });

                return true;
              } catch (ex) {
                return false;
              }
            }

            // Leaflet fallback (supports Dark, Standard + OSM fallback, Satellite, Hybrid, Terrain, and CSS 3D Tilt)
            function setLeafletMode(styleName, tilt3d) {
              if (styleName) currentStyle = styleName;
              if (typeof tilt3d === 'boolean') is3dTiltEnabled = tilt3d;
              if (!lfMap || !window.L) return;
              if (lfLayer) { lfMap.removeLayer(lfLayer); lfLayer = null; }
              if (lfOverlay1) { lfMap.removeLayer(lfOverlay1); lfOverlay1 = null; }
              if (lfOverlay2) { lfMap.removeLayer(lfOverlay2); lfOverlay2 = null; }

              var mapEl = document.getElementById('map');
              if (is3dTiltEnabled) {
                mapEl.style.transform = 'perspective(900px) rotateX(34deg) scale(1.16)';
              } else {
                mapEl.style.transform = 'none';
              }

              if (currentStyle === 'SATELLITE') {
                lfLayer = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', { maxZoom: 19 });
                lfLayer.addTo(lfMap);
              } else if (currentStyle === 'HYBRID') {
                lfLayer = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', { maxZoom: 19 });
                lfOverlay1 = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/{z}/{y}/{x}', { maxZoom: 19 });
                lfLayer.addTo(lfMap);
                lfOverlay1.addTo(lfMap);
              } else if (currentStyle === 'TERRAIN') {
                lfLayer = L.tileLayer('https://{s}.tile.opentopomap.org/{z}/{x}/{y}.png', { subdomains: 'abc', maxZoom: 17 });
                lfLayer.on('tileerror', function() {
                  if (!openTopoFailed) {
                    openTopoFailed = true;
                    setLeafletMode('STANDARD', is3dTiltEnabled);
                  }
                });
                lfLayer.addTo(lfMap);
              } else if (currentStyle === 'STANDARD') {
                var stdUrl = cartoVoyagerFailed
                  ? 'https://tile.openstreetmap.org/{z}/{x}/{y}.png'
                  : 'https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}@2x.png';
                lfLayer = L.tileLayer(stdUrl, { maxZoom: 19 });
                lfLayer.on('tileerror', function() {
                  if (!cartoVoyagerFailed) {
                    cartoVoyagerFailed = true;
                    setLeafletMode('STANDARD', is3dTiltEnabled);
                  }
                });
                lfLayer.addTo(lfMap);
              } else {
                var darkUrl = cartoDarkFailed
                  ? 'https://tile.openstreetmap.org/{z}/{x}/{y}.png'
                  : 'https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}@2x.png';
                lfLayer = L.tileLayer(darkUrl, { maxZoom: 19 });
                lfLayer.on('tileerror', function() {
                  if (!cartoDarkFailed) {
                    cartoDarkFailed = true;
                    setLeafletMode('DARK', is3dTiltEnabled);
                  }
                });
                lfLayer.addTo(lfMap);
              }
            }

            function updateLeafletData(data, fitAll) {
              if (!lfMap || !window.L) return;
              if (lfFrom) lfMap.removeLayer(lfFrom);
              if (lfTo) lfMap.removeLayer(lfTo);
              if (lfUser) lfMap.removeLayer(lfUser);
              if (lfLine) lfMap.removeLayer(lfLine);

              if (data.userLat && data.userLng) {
                lfUser = L.circleMarker([data.userLat, data.userLng], { radius: 8, color: '#fff', weight: 3, fillColor: '#2563EB', fillOpacity: 1 }).addTo(lfMap);
              }
              lfFrom = L.circleMarker([data.fromLat, data.fromLng], { radius: 9, color: '#fff', weight: 3, fillColor: '#10B981', fillOpacity: 1 }).bindTooltip('From: ' + data.fromName).addTo(lfMap);
              lfTo = L.circleMarker([data.toLat, data.toLng], { radius: 9, color: '#fff', weight: 3, fillColor: '#00F0FF', fillOpacity: 1 }).bindTooltip('To: ' + data.toName).addTo(lfMap);

              var pts = (data.poly && data.poly.length >= 2) ? data.poly : [[data.fromLat, data.fromLng], [data.toLat, data.toLng]];
              lfLine = L.polyline(pts, { color: '#00B4D8', weight: 5, opacity: 0.95 }).addTo(lfMap);
              if (fitAll) {
                var lMapEl = document.getElementById('map');
                var lMapH = (lMapEl && lMapEl.clientHeight) || window.innerHeight || 600;
                var lVPad = Math.max(20, Math.min(180, Math.floor(lMapH * 0.24)));
                lfMap.fitBounds(L.latLngBounds(pts), { paddingTopLeft: [36, lVPad], paddingBottomRight: [36, lVPad], maxZoom: 16 });
              }
            }

            function startLeafletEngine() {
              if (!window.L) {
                if (window.AndroidBridge && window.AndroidBridge.onMapLoadFailed) {
                  window.AndroidBridge.onMapLoadFailed();
                }
                return;
              }
              engine = 'leaflet';
              lfMap = L.map('map', { zoomControl: false }).setView([$initLat, $initLng], 14);
              setLeafletMode(currentStyle, is3dTiltEnabled);
              lfMap.on('click', function(e) {
                if (window.AndroidBridge) window.AndroidBridge.onMapTap(e.latlng.lat, e.latlng.lng);
              });
              if (lastData) updateLeafletData(lastData, true);
              if (window.AndroidBridge) window.AndroidBridge.onMapReady();
            }

            function bootLeafletFallback() {
              if (window.L) {
                startLeafletEngine();
              } else {
                var ls = document.createElement('script');
                ls.src = 'https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.js';
                ls.onload = startLeafletEngine;
                ls.onerror = function() {
                  var ls2 = document.createElement('script');
                  ls2.src = 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.min.js';
                  ls2.onload = startLeafletEngine;
                  ls2.onerror = function() {
                    if (window.AndroidBridge && window.AndroidBridge.onMapLoadFailed) {
                      window.AndroidBridge.onMapLoadFailed();
                    }
                  };
                  document.head.appendChild(ls2);
                };
                document.head.appendChild(ls);
              }
            }

            window.setRabbitMapMode = function(styleName, tilt3d) {
              currentStyle = styleName || 'DARK';
              if (typeof tilt3d === 'boolean') is3dTiltEnabled = tilt3d;
              if (engine === 'maplibre') {
                applyMapLibreMode(currentStyle, is3dTiltEnabled);
              } else if (engine === 'leaflet') {
                setLeafletMode(currentStyle, is3dTiltEnabled);
              }
            };

            window.setRabbitMapStyle = function(styleName) {
              window.setRabbitMapMode(styleName, is3dTiltEnabled);
            };

            window.setRabbitThemeDark = function(darkFlag) {
              isDarkMode = !!darkFlag;
              var bgHex = isDarkMode ? '#131314' : '#ECEEF2';
              var mapEl = document.getElementById('map');
              if (mapEl) mapEl.style.background = bgHex;
              if (engine === 'maplibre' && mlMap && mlReady) {
                try { mlMap.setPaintProperty('bg-day', 'background-color', bgHex); } catch (e) {}
                applyMapLibreMode(currentStyle, is3dTiltEnabled);
              } else if (engine === 'leaflet' && lfMap) {
                setLeafletMode(currentStyle, is3dTiltEnabled);
              }
            };

            window.centerOnRabbitPoint = function(lat, lng, zoomLevel) {
              if (engine === 'maplibre' && mlMap) {
                mlMap.easeTo({
                  center: [lng, lat],
                  zoom: zoomLevel || 15.2,
                  pitch: is3dTiltEnabled ? 50 : 0,
                  bearing: is3dTiltEnabled ? -15 : 0,
                  duration: 600
                });
              } else if (engine === 'leaflet' && lfMap) {
                lfMap.setView([lat, lng], Math.round(zoomLevel || 15), { animate: true });
              }
            };

            window.updateRabbitMap = function(rawJson, fitAll) {
              lastData = JSON.parse(rawJson);
              if (engine === 'maplibre') {
                updateMapLibreData(lastData, fitAll);
              } else if (engine === 'leaflet') {
                updateLeafletData(lastData, fitAll);
              }
            };

            function bootEngine() {
              if (window.maplibregl && initMapLibre()) {
                return;
              }
              bootLeafletFallback();
            }

            if (window.maplibregl) {
              bootEngine();
            } else {
              var ms = document.createElement('script');
              var fallbackDone = false;
              var cdnTimer = setTimeout(function() {
                if (!fallbackDone && !window.maplibregl) {
                  fallbackDone = true;
                  bootLeafletFallback();
                }
              }, 3500);
              ms.src = 'https://cdn.jsdelivr.net/npm/maplibre-gl@4.7.1/dist/maplibre-gl.js';
              ms.onload = function() {
                clearTimeout(cdnTimer);
                if (!fallbackDone) {
                  fallbackDone = true;
                  bootEngine();
                }
              };
              ms.onerror = function() {
                clearTimeout(cdnTimer);
                if (!fallbackDone) {
                  fallbackDone = true;
                  bootLeafletFallback();
                }
              };
              document.head.appendChild(ms);
            }
          </script>
        </body>
        </html>
    """.trimIndent()
}

@Composable
private fun OfflineCityCanvasFallback(
    fromPlace: MapPlacePoint,
    toPlace: MapPlacePoint,
    polylinePoints: List<Pair<Double, Double>>,
    isDark: Boolean,
    onTapCoordinates: (Double, Double) -> Unit
) {
    val allLats = listOf(fromPlace.lat, toPlace.lat) + polylinePoints.map { it.first }
    val allLngs = listOf(fromPlace.lng, toPlace.lng) + polylinePoints.map { it.second }
    val minLat = (allLats.minOrNull() ?: 30.0) - 0.03
    val maxLat = (allLats.maxOrNull() ?: 30.1) + 0.03
    val minLng = (allLngs.minOrNull() ?: 31.1) - 0.03
    val maxLng = (allLngs.maxOrNull() ?: 31.3) + 0.03

    fun normX(lng: Double): Float = ((lng - minLng) / (maxLng - minLng).coerceAtLeast(0.01)).toFloat().coerceIn(0.08f, 0.92f)
    fun normY(lat: Double): Float = (1.0 - (lat - minLat) / (maxLat - minLat).coerceAtLeast(0.01)).toFloat().coerceIn(0.24f, 0.72f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    if (isDark) listOf(Color(0xFF000000), Color(0xFF131314), Color(0xFF18191B))
                    else listOf(Color(0xFFECEEF2), Color(0xFFE4E7EC), Color(0xFFDDE2E9))
                )
            )
            .pointerInput(minLat, maxLat, minLng, maxLng) {
                detectTapGestures { offset ->
                    val fx = (offset.x / size.width.toFloat()).coerceIn(0.02f, 0.98f)
                    val fy = (offset.y / size.height.toFloat()).coerceIn(0.05f, 0.90f)
                    val lat = minLat + (1.0 - fy) * (maxLat - minLat)
                    val lng = minLng + fx * (maxLng - minLng)
                    onTapCoordinates(lat, lng)
                }
            }
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()

        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridColor = if (isDark) Color(0x1838BDF8) else Color(0x220284C7)
            for (step in 1..9) {
                val x = size.width * (step / 10f)
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            }
            for (step in 1..12) {
                val y = size.height * (step / 13f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }

            val pts = if (polylinePoints.size >= 2) polylinePoints else listOf(
                fromPlace.lat to fromPlace.lng,
                toPlace.lat to toPlace.lng
            )
            val routePath = Path()
            pts.forEachIndexed { idx, (lat, lng) ->
                val x = size.width * normX(lng)
                val y = size.height * normY(lat)
                if (idx == 0) routePath.moveTo(x, y) else routePath.lineTo(x, y)
            }
            drawPath(
                path = routePath,
                color = Color(0xFF00F0FF),
                style = Stroke(width = 8f, cap = StrokeCap.Round)
            )
        }

        val fx = normX(fromPlace.lng) * wPx
        val fy = normY(fromPlace.lat) * hPx
        Box(
            modifier = Modifier
                .offset { IntOffset((fx - 16f).roundToInt(), (fy - 16f).roundToInt()) }
                .size(16.dp)
                .clip(CircleShape)
                .background(RabbitMint)
                .border(2.dp, Color.White, CircleShape)
        )

        val tx = normX(toPlace.lng) * wPx
        val ty = normY(toPlace.lat) * hPx
        Box(
            modifier = Modifier
                .offset { IntOffset((tx - 16f).roundToInt(), (ty - 16f).roundToInt()) }
                .size(16.dp)
                .clip(CircleShape)
                .background(ZynxCyanGlow)
                .border(2.dp, Color.White, CircleShape)
        )
    }
}

private fun hasAnyLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
private suspend fun fetchCurrentGpsCoordinates(context: Context): Pair<Double, Double>? {
    if (!hasAnyLocationPermission(context)) return null

    // 1. Try FusedLocationProviderClient current high-accuracy location
    val fusedResult = withTimeoutOrNull(4500L) {
        suspendCancellableCoroutine<Pair<Double, Double>?> { cont ->
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cts = CancellationTokenSource()
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            if (cont.isActive) cont.resume(loc.latitude to loc.longitude)
                        } else {
                            client.lastLocation
                                .addOnSuccessListener { last ->
                                    if (cont.isActive) {
                                        cont.resume(if (last != null) last.latitude to last.longitude else null)
                                    }
                                }
                                .addOnFailureListener {
                                    if (cont.isActive) cont.resume(null)
                                }
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
                cont.invokeOnCancellation { cts.cancel() }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }
    if (fusedResult != null) return fusedResult

    // 2. Fallback to Android platform LocationManager lastKnownLocation
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        val best = providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
        best?.let { it.latitude to it.longitude }
    } catch (_: Throwable) {
        null
    }
}
