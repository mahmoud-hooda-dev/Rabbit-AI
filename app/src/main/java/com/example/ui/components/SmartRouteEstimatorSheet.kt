package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.location.LocationManager
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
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
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RabbitMint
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
    NORMAL("Normal", "عادي", "NORMAL"),
    SATELLITE("Satellite", "أقمار صناعية", "SATELLITE"),
    HYBRID("Hybrid", "هجين", "HYBRID"),
    TERRAIN_3D("3D Tilt", "ثلاثي الأبعاد", "TERRAIN_3D")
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

/**
 * Full-Screen Built-In Interactive Route & Battery Estimator:
 * - Launches edge-to-edge full-screen map (no cramped Dialog + verticalScroll conflict).
 * - Requests GPS runtime permission, auto-centers on user's live location, resolves current street/area & city,
 *   and pre-fills "From" with the user's current street/area.
 * - Focuses search and autocomplete on the user's current city and nearby districts (not country).
 * - Supports 4 map modes: Normal, Satellite, Hybrid, and 3D Tilt/Terrain.
 * - Prevents BitmapDescriptorFactory crashes and blank maps via safe MapsInitializer + Leaflet OpenStreetMap/Esri tile fallback.
 */
@Composable
fun SmartRouteEstimatorDialog(
    isArabic: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onAskAiAboutRoute: (LiveTrafficRouteResult) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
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
    var selectedMapStyle by remember { mutableStateOf(EstimatorMapStyle.NORMAL) }
    var isBottomCardExpanded by remember { mutableStateOf(true) }
    var recenterTriggerNonce by remember { mutableIntStateOf(0) }
    var fitRouteTriggerNonce by remember { mutableIntStateOf(1) }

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

    var selectedMode by remember { mutableStateOf(ScooterRideMode.STANDARD) }
    var ratePerMinInput by remember { mutableStateOf("2.5") }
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
            locationNotice = null
            val coords = fetchCurrentGpsCoordinates(context)
            if (coords != null) {
                val (lat, lng) = coords
                if (GoogleMapsRouteService.isInsideEgypt(lat, lng)) {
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
                                RouteBatteryEstimator.haversineKm(lat, lng, it.lat, it.lng) > 0.4f
                            } ?: cityChoices.firstOrNull()
                            if (nearbyDest != null) {
                                toPlace = nearbyDest
                                toQuery = nearbyDest.name
                            }
                        }
                    }
                } else {
                    // Device/emulator GPS is outside Egypt (e.g. Mountain View): keep map & search locked in Egypt
                    recenterTriggerNonce++
                    locationNotice = if (isArabic) "تم تثبيت الخريطة على مصر (القاهرة / الإسكندرية)"
                    else "GPS outside Egypt — map & search locked to Egypt ($detectedCity)"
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
        routeEstimate = GoogleMapsRouteService.fetchTrafficRoute(
            from = fromPlace,
            to = toPlace,
            rideMode = selectedMode,
            ratePerMinEgp = parsedRatePerMin
        )
        isFetchingRoute = false
    }

    val panelBg = if (isDark) Color(0xEC070D1B) else Color(0xF2F8FAFC)
    val panelElevated = if (isDark) Color(0xFF0E182D) else Color(0xFFFFFFFF)
    val borderColor = if (isDark) Color(0x5500F0FF) else Color(0x550284C7)
    val textPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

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
            .background(Color(0xFFEAF1F8))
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
                recenterNonce = recenterTriggerNonce,
                fitRouteNonce = fitRouteTriggerNonce,
                isDark = isDark,
                onTapCoordinates = onMapCoordinatePicked
            )
        }

        // 2. FLOATING TOP BAR (Full-Map Pick Header OR Compact Search Bar)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isMapPickMode) {
                // Unobstructed "Choose from Map" compact top switcher bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(panelBg)
                        .border(1.2.dp, borderColor, RoundedCornerShape(18.dp))
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                        .testTag("map_pick_mode_header"),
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
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) accent.copy(alpha = 0.24f) else Color.Transparent)
                                    .border(
                                        1.dp,
                                        if (selected) accent else Color.Transparent,
                                        RoundedCornerShape(9.dp)
                                    )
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
                            .clip(RoundedCornerShape(10.dp))
                            .background(RabbitMint.copy(alpha = 0.2f))
                            .border(1.dp, RabbitMint.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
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
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(panelBg)
                        .border(1.2.dp, borderColor, RoundedCornerShape(20.dp))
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
                                .border(1.dp, Color(0x5538BDF8), CircleShape)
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
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) accent.copy(alpha = 0.22f) else Color(0x1664748B))
                                        .border(
                                            1.dp,
                                            if (isSelected) accent else Color(0x2E64748B),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            haptics.lightTick()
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
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(panelElevated)
                                .border(1.dp, ZynxCyanGlow.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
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
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(ZynxCyanGlow.copy(alpha = 0.12f))
                                    .border(1.dp, ZynxCyanGlow.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
                                    .clickable {
                                        haptics.lightTick()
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
                                    tint = ZynxCyanGlow,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isArabic) "أو اختر الموقع مباشرة من الخريطة" else "Or choose location directly on Map",
                                    color = ZynxCyanGlow,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Floating Map Type Switcher Pill + Explicit "Choose on Map" Option Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Floating Map Type Pill (Normal, Satellite, Hybrid, 3D Tilt)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .shadow(8.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xE0050B18))
                        .border(1.dp, Color(0x5538BDF8), RoundedCornerShape(14.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(3.dp)
                        .testTag("map_type_switcher_pill"),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Map Type",
                        tint = ZynxCyanGlow,
                        modifier = Modifier
                            .padding(start = 5.dp, end = 2.dp)
                            .size(13.dp)
                    )
                    EstimatorMapStyle.entries.forEach { style ->
                        val active = selectedMapStyle == style
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) ZynxCyanGlow.copy(alpha = 0.24f) else Color.Transparent)
                                .clickable {
                                    haptics.lightTick()
                                    selectedMapStyle = style
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("map_style_${style.shortCode.lowercase()}")
                        ) {
                            Text(
                                text = if (isArabic) style.labelAr else style.labelEn,
                                color = if (active) ZynxCyanGlow else Color(0xFFCBD5E1),
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (!isMapPickMode) {
                    Spacer(modifier = Modifier.width(6.dp))

                    // Explicit "Choose on Map" option toggle pill
                    Row(
                        modifier = Modifier
                            .shadow(8.dp, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xE0050B18))
                            .border(
                                1.dp,
                                if (mapTapTarget == MapPickTarget.FROM) RabbitMint.copy(alpha = 0.7f) else ZynxCyanGlow.copy(alpha = 0.7f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                haptics.lightTick()
                                activeSearchField = null
                                focusManager.clearFocus()
                                isMapPickMode = true
                            }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("choose_on_map_option_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddLocationAlt,
                            contentDescription = "Choose on Map",
                            tint = if (mapTapTarget == MapPickTarget.FROM) RabbitMint else ZynxCyanGlow,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isArabic) "اختر من الخريطة" else "Pick on Map",
                            color = if (mapTapTarget == MapPickTarget.FROM) RabbitMint else ZynxCyanGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Optional brief GPS notice banner
            if (locationNotice != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xD9050B18))
                        .clickable { locationNotice = null }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = locationNotice.orEmpty(),
                        color = Color(0xFFCBD5E1),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. FLOATING BOTTOM AREA: MY LOCATION GPS FAB + COMPACT ROUTE CALCULATION CARD
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Floating "My Location" GPS Button aligned right above the bottom card
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape)
                        .background(panelBg)
                        .border(1.3.dp, ZynxCyanGlow, CircleShape)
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
                        .testTag("my_location_gps_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLocatingUser) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = ZynxCyanGlow
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "My Location",
                            tint = if (hasLocationPermission) RabbitMint else ZynxCyanGlow,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Bottom Card: Slim Confirmation Bar in Map Pick Mode OR Route Calculation Card
            if (isMapPickMode) {
                val activePlace = if (mapTapTarget == MapPickTarget.FROM) fromPlace else toPlace
                val targetAccent = if (mapTapTarget == MapPickTarget.FROM) RabbitMint else ZynxCyanGlow
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(panelBg)
                        .border(1.3.dp, targetAccent.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                        .testTag("map_pick_confirm_bar"),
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
                            contentColor = Color(0xFF040814)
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
            } else {
                // Compact Floating Bottom Route Calculation Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(panelBg)
                        .border(1.2.dp, borderColor, RoundedCornerShape(22.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("in_map_route_summary_hud"),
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
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(panelElevated)
                                        .border(1.dp, Color(0x55C084FC), RoundedCornerShape(10.dp))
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

                                // Quick EGP/min chips
                                listOf("1.5", "2.5", "3.5").forEach { preset ->
                                    val active = ratePerMinInput == preset
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) Color(0x33C084FC) else panelElevated)
                                            .border(
                                                1.dp,
                                                if (active) Color(0xFFC084FC) else borderColor.copy(alpha = 0.25f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                haptics.lightTick()
                                                ratePerMinInput = preset
                                            }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = preset,
                                            color = if (active) Color(0xFFE9D5FF) else textPrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Compact Scooter Ride Mode Pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ScooterRideMode.entries.forEach { mode ->
                                    val isSelected = selectedMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) Color(0x2800F0FF) else panelElevated)
                                            .border(
                                                1.dp,
                                                if (isSelected) ZynxCyanGlow else borderColor.copy(alpha = 0.3f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                haptics.lightTick()
                                                selectedMode = mode
                                            }
                                            .padding(vertical = 5.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isArabic) mode.labelAr else mode.labelEn,
                                            color = if (isSelected) ZynxCyanGlow else textPrimary,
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
            .clip(RoundedCornerShape(12.dp))
            .background(fieldBg)
            .border(
                1.dp,
                if (isActiveField) dotColor else borderColor.copy(alpha = 0.35f),
                RoundedCornerShape(12.dp)
            )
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
                .clip(RoundedCornerShape(8.dp))
                .background(if (isTapTarget) dotColor.copy(alpha = 0.22f) else Color(0x1E64748B))
                .border(
                    0.8.dp,
                    if (isTapTarget) dotColor.copy(alpha = 0.7f) else borderColor.copy(alpha = 0.35f),
                    RoundedCornerShape(8.dp)
                )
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
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val stateJson = remember(fromPlace, toPlace, userLiveLocation, polylinePoints, mapStyle) {
        val obj = JSONObject().apply {
            put("fromLat", fromPlace.lat)
            put("fromLng", fromPlace.lng)
            put("fromName", fromPlace.name)
            put("toLat", toPlace.lat)
            put("toLng", toPlace.lng)
            put("toName", toPlace.name)
            put("style", mapStyle.shortCode)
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
        webViewRef?.evaluateJavascript("if (window.setRabbitMapStyle) window.setRabbitMapStyle('${mapStyle.shortCode}');", null)
    }

    LaunchedEffect(isWebMapReady, stateJson) {
        if (!isWebMapReady) return@LaunchedEffect
        val escaped = JSONObject.quote(stateJson)
        webViewRef?.evaluateJavascript("if (window.updateRabbitMap) window.updateRabbitMap($escaped, false);", null)
    }

    LaunchedEffect(isWebMapReady, mapStyle) {
        if (!isWebMapReady) return@LaunchedEffect
        webViewRef?.evaluateJavascript("if (window.setRabbitMapStyle) window.setRabbitMapStyle('${mapStyle.shortCode}');", null)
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
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = {
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(AndroidColor.TRANSPARENT)
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    useWideViewPort = false
                    loadWithOverviewMode = false
                    allowFileAccess = true
                    allowContentAccess = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    userAgentString = "Mozilla/5.0 (Linux; Android 14; RabbitAI) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                }
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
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
                    "https://localhost/",
                    buildMapLibreHtml(fromPlace.lat, fromPlace.lng),
                    "text/html",
                    "UTF-8",
                    null
                )
                webViewRef = this
            }
        }
    )
}

internal fun buildMapLibreHtml(initLat: Double, initLng: Double): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=yes" />
          <link rel="stylesheet" href="https://unpkg.com/maplibre-gl@4.7.1/dist/maplibre-gl.css" onerror="this.onerror=null;this.href='https://cdn.jsdelivr.net/npm/maplibre-gl@4.7.1/dist/maplibre-gl.css';" />
          <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.css" />
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100vw;
              height: 100vh;
              background: transparent;
              overflow: hidden;
            }
            #map {
              position: fixed;
              inset: 0;
              width: 100vw;
              height: 100vh;
              background: #EAF1F8;
              transition: transform 0.55s ease;
              transform-origin: center center;
            }
            .maplibregl-canvas { outline: none; }
            .maplibregl-ctrl-attrib { font-size: 8.5px !important; opacity: 0.7; }
            .leaflet-container { background: #EAF1F8; }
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
              width: 15px;
              height: 15px;
              border-radius: 50%;
              background: #2563EB;
              border: 3px solid #FFFFFF;
              box-shadow: 0 0 0 5px rgba(37,99,235,0.28);
            }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script src="https://unpkg.com/maplibre-gl@4.7.1/dist/maplibre-gl.js"></script>
          <script>
            var engine = 'none';
            var mlMap = null;
            var mlReady = false;
            var mlFromMarker = null;
            var mlToMarker = null;
            var mlUserMarker = null;
            var currentStyle = 'NORMAL';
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

            function applyMapLibreStyle(styleName) {
              currentStyle = styleName || 'NORMAL';
              if (!mlMap || !mlReady) return;

              var isNormal = currentStyle === 'NORMAL';
              var isSat = currentStyle === 'SATELLITE';
              var isHybrid = currentStyle === 'HYBRID';
              var is3D = currentStyle === 'TERRAIN_3D';

              safeSetVis('layer-carto-voyager', isNormal || is3D);
              safeSetVis('layer-esri-satellite', isSat || isHybrid);
              safeSetVis('layer-hybrid-roads-glow', isHybrid);
              safeSetVis('layer-esri-transportation', isHybrid);
              safeSetVis('layer-esri-boundaries', isHybrid);
              safeSetVis('layer-carto-labels', isHybrid);
              safeSetVis('layer-3d-buildings', is3D);

              if (is3D) {
                try {
                  mlMap.setLight({
                    anchor: 'viewport',
                    color: '#FFFFFF',
                    intensity: 0.72,
                    position: [1.4, 210, 38]
                  });
                } catch (e) {}
                var targetZoom = Math.max(mlMap.getZoom(), 15.6);
                mlMap.easeTo({
                  pitch: 60,
                  bearing: -24,
                  zoom: targetZoom,
                  duration: 700
                });
              } else {
                mlMap.easeTo({
                  pitch: 0,
                  bearing: 0,
                  duration: 550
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
                mlMap.fitBounds(bounds, {
                  padding: { top: 215, bottom: 235, left: 48, right: 48 },
                  maxZoom: currentStyle === 'TERRAIN_3D' ? 16.5 : 15.8,
                  pitch: currentStyle === 'TERRAIN_3D' ? 60 : 0,
                  bearing: currentStyle === 'TERRAIN_3D' ? -24 : 0,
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
                    'carto-voyager': {
                      type: 'raster',
                      tiles: [
                        'https://a.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png',
                        'https://b.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png',
                        'https://c.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png'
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
                    'esri-transportation': {
                      type: 'raster',
                      tiles: [
                        'https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Transportation/MapServer/tile/{z}/{y}/{x}'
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
                    'carto-labels': {
                      type: 'raster',
                      tiles: [
                        'https://a.basemaps.cartocdn.com/rastertiles/voyager_only_labels/{z}/{x}/{y}.png',
                        'https://b.basemaps.cartocdn.com/rastertiles/voyager_only_labels/{z}/{x}/{y}.png'
                      ],
                      tileSize: 256,
                      maxzoom: 19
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
                      paint: { 'background-color': '#EAF1F8' }
                    },
                    {
                      id: 'layer-carto-voyager',
                      type: 'raster',
                      source: 'carto-voyager',
                      layout: { visibility: 'visible' }
                    },
                    {
                      id: 'layer-esri-satellite',
                      type: 'raster',
                      source: 'esri-satellite',
                      layout: { visibility: 'none' }
                    },
                    {
                      id: 'layer-esri-transportation',
                      type: 'raster',
                      source: 'esri-transportation',
                      layout: { visibility: 'none' },
                      paint: { 'raster-opacity': 0.92 }
                    },
                    {
                      id: 'layer-esri-boundaries',
                      type: 'raster',
                      source: 'esri-boundaries',
                      layout: { visibility: 'none' },
                      paint: { 'raster-opacity': 0.95 }
                    },
                    {
                      id: 'layer-carto-labels',
                      type: 'raster',
                      source: 'carto-labels',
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
                  maxPitch: 70,
                  dragRotate: true,
                  touchPitch: true,
                  pitchWithRotate: true,
                  antialias: true,
                  attributionControl: true
                });

                mlMap.on('load', function() {
                  try {
                    mlMap.addSource('openfreemap', {
                      type: 'vector',
                      url: 'https://tiles.openfreemap.org/planet'
                    });

                    // Glowing vector road overlay in Hybrid mode on top of Satellite imagery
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

                    // True 3D extruded buildings with directional depth shading
                    mlMap.addLayer({
                      id: 'layer-3d-buildings',
                      type: 'fill-extrusion',
                      source: 'openfreemap',
                      'source-layer': 'building',
                      minzoom: 13,
                      layout: {
                        visibility: currentStyle === 'TERRAIN_3D' ? 'visible' : 'none'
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
                  } catch (vecErr) {
                    // Vector enhancement optional; raster modes keep working
                  }

                  mlReady = true;
                  applyMapLibreStyle(currentStyle);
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
                  // Only fallback if fatal WebGL initialization error occurs before load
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

            // Leaflet fallback (supports Normal, Satellite, Hybrid labels, and 3D tilt perspective without WebGL)
            function setLeafletStyle(styleName) {
              currentStyle = styleName || 'NORMAL';
              if (!lfMap || !window.L) return;
              if (lfLayer) { lfMap.removeLayer(lfLayer); lfLayer = null; }
              if (lfOverlay1) { lfMap.removeLayer(lfOverlay1); lfOverlay1 = null; }
              if (lfOverlay2) { lfMap.removeLayer(lfOverlay2); lfOverlay2 = null; }

              var mapEl = document.getElementById('map');
              if (currentStyle === 'TERRAIN_3D') {
                mapEl.style.transform = 'perspective(900px) rotateX(40deg) scale(1.18)';
              } else {
                mapEl.style.transform = 'none';
              }

              if (currentStyle === 'SATELLITE') {
                lfLayer = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', { maxZoom: 19 });
                lfLayer.addTo(lfMap);
              } else if (currentStyle === 'HYBRID') {
                lfLayer = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', { maxZoom: 19 });
                lfOverlay1 = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Transportation/MapServer/tile/{z}/{y}/{x}', { maxZoom: 19 });
                lfOverlay2 = L.tileLayer('https://a.basemaps.cartocdn.com/rastertiles/voyager_only_labels/{z}/{x}/{y}.png', { maxZoom: 19 });
                lfLayer.addTo(lfMap);
                lfOverlay1.addTo(lfMap);
                lfOverlay2.addTo(lfMap);
              } else {
                lfLayer = L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png', { maxZoom: 19 });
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
                lfMap.fitBounds(L.latLngBounds(pts), { paddingTopLeft: [44, 210], paddingBottomRight: [44, 220], maxZoom: 16 });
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
              setLeafletStyle(currentStyle);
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
                  if (window.AndroidBridge && window.AndroidBridge.onMapLoadFailed) {
                    window.AndroidBridge.onMapLoadFailed();
                  }
                };
                document.head.appendChild(ls);
              }
            }

            window.setRabbitMapStyle = function(styleName) {
              currentStyle = styleName || 'NORMAL';
              if (engine === 'maplibre') {
                applyMapLibreStyle(currentStyle);
              } else if (engine === 'leaflet') {
                setLeafletStyle(currentStyle);
              }
            };

            window.centerOnRabbitPoint = function(lat, lng, zoomLevel) {
              if (engine === 'maplibre' && mlMap) {
                mlMap.easeTo({
                  center: [lng, lat],
                  zoom: zoomLevel || 15.2,
                  pitch: currentStyle === 'TERRAIN_3D' ? 60 : 0,
                  bearing: currentStyle === 'TERRAIN_3D' ? -24 : 0,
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
              ms.src = 'https://cdn.jsdelivr.net/npm/maplibre-gl@4.7.1/dist/maplibre-gl.js';
              ms.onload = bootEngine;
              ms.onerror = bootLeafletFallback;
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
                    if (isDark) listOf(Color(0xFF071124), Color(0xFF0B1930), Color(0xFF071622))
                    else listOf(Color(0xFFE2EEFA), Color(0xFFDBEAFE), Color(0xFFECFDF5))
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
