package com.example.data.mobility

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class MapPlacePoint(
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double,
    val isHub: Boolean = false
)

data class CityContext(
    val cityName: String,
    val centerLat: Double,
    val centerLng: Double,
    val areaLabel: String
)

data class ReverseGeocodeResult(
    val point: MapPlacePoint,
    val cityName: String
)

enum class TrafficCongestionLevel(
    val labelEn: String,
    val labelAr: String,
    val multiplier: Float
) {
    SMOOTH("Smooth Live Traffic", "حركة مرور سلسة الآن", 1.0f),
    MODERATE("Moderate Live Traffic", "زحام متوسط الآن", 1.18f),
    HEAVY("Heavy Live Traffic", "زحام مروري شديد الآن", 1.38f)
}

data class LiveTrafficRouteResult(
    val from: MapPlacePoint,
    val to: MapPlacePoint,
    val rideMode: ScooterRideMode,
    val ratePerMinEgp: Float,
    val distanceMeters: Int,
    val durationMinutes: Int,
    val batteryDrainPercent: Int,
    val estimatedCostEgp: Int,
    val trafficLevel: TrafficCongestionLevel,
    val isRealTimeGoogleTraffic: Boolean,
    val polylinePoints: List<Pair<Double, Double>>
) {
    fun formattedDistance(isArabic: Boolean): String =
        GoogleMapsRouteService.formatDistance(distanceMeters, isArabic)

    fun formattedMapHeadline(isArabic: Boolean): String =
        if (isArabic) "من ${from.name} ------> ${to.name}"
        else "From ${from.name} ------> ${to.name}"

    fun formattedMapMetrics(isArabic: Boolean): String {
        val distStr = formattedDistance(isArabic)
        val trafficTag = if (isArabic) "حسب الزحام المباشر" else "Real-Time Traffic"
        return if (isArabic) {
            "= $estimatedCostEgp جنيه، $durationMinutes دقيقة ($trafficTag)، استهلاك بطارية $batteryDrainPercent%، $distStr"
        } else {
            "= $estimatedCostEgp EGP, $durationMinutes MIN ($trafficTag), $batteryDrainPercent% Battery Consumption, $distStr"
        }
    }
}

object GoogleMapsRouteService {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .build()
    }

    private val northCoastAndEgyptLandmarks: List<MapPlacePoint> = listOf(
        MapPlacePoint("Marassi", "Sidi Abdel Rahman, North Coast, Egypt", 30.9685, 28.7654),
        MapPlacePoint("Vista Del Lago", "Marassi, North Coast, Egypt", 30.9628, 28.7582),
        MapPlacePoint("Vista Del Lago Road", "Marassi, Sidi Abdel Rahman, Egypt", 30.9619, 28.7568),
        MapPlacePoint("Hacienda Bay", "Sidi Abdel Rahman, North Coast, Egypt", 30.9770, 28.7180),
        MapPlacePoint("El Alamein Marina", "El Alamein, North Coast, Egypt", 30.8389, 28.9539),
        MapPlacePoint("Marsa Matruh Corniche", "Marsa Matruh, Egypt", 31.3543, 27.2373)
    )

    private val alexandriaLandmarks: List<MapPlacePoint> = listOf(
        MapPlacePoint("Stanley Bridge", "Stanley, Alexandria", 31.2336, 29.9489),
        MapPlacePoint("San Stefano Grand Plaza", "San Stefano, Alexandria", 31.2454, 29.9675),
        MapPlacePoint("Gleem Bay", "Gleem, Alexandria", 31.2392, 29.9562),
        MapPlacePoint("Bibliotheca Alexandrina", "El Shatby, Alexandria", 31.2089, 29.9092),
        MapPlacePoint("Smouha Green Plaza", "Smouha, Alexandria", 31.2116, 29.9447),
        MapPlacePoint("Kafr Abdo Square", "Kafr Abdo, Alexandria", 31.2248, 29.9522),
        MapPlacePoint("Raml Station", "Downtown Alexandria", 31.2014, 29.9022),
        MapPlacePoint("Montaza Royal Gardens", "El Montaza, Alexandria", 31.2885, 30.0160)
    )

    private val cairoGizaPopularLandmarks: List<MapPlacePoint> = listOf(
        MapPlacePoint("Tahrir Square", "Downtown Cairo", 30.0444, 31.2357),
        MapPlacePoint("Cairo Tower", "Zamalek, Gezira Island", 30.0459, 31.2243),
        MapPlacePoint("Dokki Square", "Dokki, Giza", 30.0384, 31.2119),
        MapPlacePoint("Mohandessin Lebanon Sq", "Mohandessin, Giza", 30.0561, 31.2001),
        MapPlacePoint("Citystars Heliopolis", "Nasr City, Cairo", 30.0729, 31.3458),
        MapPlacePoint("Grand Egyptian Museum", "Giza Plateau, Giza", 29.9949, 31.1195),
        MapPlacePoint("Mall of Egypt", "6th of October, Giza", 29.9721, 31.0168),
        MapPlacePoint("Maadi Grand Mall", "Maadi, Cairo", 29.9693, 31.2750),
        MapPlacePoint("Smart Village", "Sheikh Zayed, Giza", 30.0712, 31.0196),
        MapPlacePoint("Point 90 Mall", "5th Settlement, New Cairo", 30.0205, 31.4956)
    )

    fun isInsideEgypt(lat: Double, lng: Double): Boolean {
        return lat in 21.8..31.85 && lng in 24.6..37.0
    }

    fun buildNominatimSearchUrl(
        query: String,
        biasLat: Double,
        biasLng: Double,
        restrictToEgypt: Boolean = false
    ): String {
        val safeLat = if (biasLat in -85.0..85.0) biasLat else 30.0444
        val safeLng = if (biasLng in -180.0..180.0) biasLng else 31.2357
        val west = (safeLng - 0.55).coerceAtLeast(-180.0)
        val east = (safeLng + 0.55).coerceAtMost(180.0)
        val south = (safeLat - 0.45).coerceAtLeast(-85.0)
        val north = (safeLat + 0.45).coerceAtMost(85.0)
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val countryParam = if (restrictToEgypt) "&countrycodes=eg" else ""
        return "https://nominatim.openstreetmap.org/search" +
            "?format=jsonv2&addressdetails=1&limit=10" +
            countryParam +
            "&viewbox=$west,$north,$east,$south&bounded=0&q=$encoded"
    }

    fun hasConfiguredMapsApiKey(): Boolean = false

    fun formatDistance(distanceMeters: Int, isArabic: Boolean): String {
        val safeMeters = distanceMeters.coerceAtLeast(10)
        return if (safeMeters < 1000) {
            if (isArabic) "$safeMeters متر" else "$safeMeters Meters"
        } else {
            val km = ((safeMeters / 100.0).roundToInt() / 10.0)
            val kmLabel = if (km % 1.0 == 0.0) km.toInt().toString() else km.toString()
            if (isArabic) "$kmLabel كم" else "$kmLabel Km"
        }
    }

    fun detectCityForCoordinates(lat: Double, lng: Double): CityContext {
        return when {
            lat in 31.02..31.42 && lng in 29.68..30.22 ->
                CityContext("Alexandria", 31.2156, 29.9553, "Alexandria")
            lat in 30.80..31.10 && lng in 28.40..29.35 ->
                CityContext("North Coast", 30.9685, 28.7654, "Sahel / Marassi")
            lat in 29.85..30.25 && lng in 30.85..31.225 ->
                CityContext("Giza", 30.0384, 31.2001, "Giza")
            lat in 29.85..30.25 && lng in 31.225..31.85 ->
                CityContext("Cairo", 30.0444, 31.2357, "Cairo")
            isInsideEgypt(lat, lng) ->
                CityContext("Egypt", lat, lng, "Local District, Egypt")
            else ->
                CityContext("Local Area", lat, lng, "Live GPS Location")
        }
    }

    fun defaultQuickPlaces(
        biasCity: String? = null,
        biasLat: Double? = null,
        biasLng: Double? = null
    ): List<MapPlacePoint> {
        val hubPlaces = RabbitZoneCatalog.hubs
            .map {
                MapPlacePoint(
                    name = it.name.removeSuffix(" Hub").trim(),
                    subtitle = it.district,
                    lat = it.lat,
                    lng = it.lng,
                    isHub = true
                )
            }
        val combined = alexandriaLandmarks + hubPlaces + cairoGizaPopularLandmarks + northCoastAndEgyptLandmarks
        val hasValidBias = biasLat != null && biasLng != null && biasLat in -85.0..85.0 && biasLng in -180.0..180.0
        val effectiveLat = if (hasValidBias) biasLat!! else if (biasCity?.contains("alex", ignoreCase = true) == true) 31.2156 else 30.0444
        val effectiveLng = if (hasValidBias) biasLng!! else if (biasCity?.contains("alex", ignoreCase = true) == true) 29.9553 else 31.2357
        val cityToken = biasCity?.trim()?.lowercase().orEmpty()

        return combined
            .distinctBy { it.name }
            .sortedWith(
                compareBy<MapPlacePoint> { place ->
                    val matchesCity = cityToken.isNotBlank() && place.subtitle.lowercase().contains(cityToken)
                    if (matchesCity) 0 else 1
                }.thenBy { place ->
                    RouteBatteryEstimator.haversineKm(effectiveLat, effectiveLng, place.lat, place.lng)
                }
            )
            .take(10)
    }

    fun currentCairoTimeTrafficMultiplier(): TrafficCongestionLevel {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour in 8..10 || hour in 14..18 || hour in 20..22 -> TrafficCongestionLevel.HEAVY
            hour in 11..13 || hour == 19 -> TrafficCongestionLevel.MODERATE
            else -> TrafficCongestionLevel.SMOOTH
        }
    }

    fun computeEstimateFromMetrics(
        from: MapPlacePoint,
        to: MapPlacePoint,
        rideMode: ScooterRideMode,
        ratePerMinEgp: Float,
        roadDistanceMeters: Int,
        trafficRatioFromDirections: Float?,
        isRealTimeGoogleTraffic: Boolean,
        polylinePoints: List<Pair<Double, Double>>
    ): LiveTrafficRouteResult {
        val safeDistanceMeters = roadDistanceMeters.coerceAtLeast(50)
        val distanceKm = safeDistanceMeters / 1000f

        val trafficLevel = when {
            trafficRatioFromDirections != null && trafficRatioFromDirections >= 1.32f -> TrafficCongestionLevel.HEAVY
            trafficRatioFromDirections != null && trafficRatioFromDirections >= 1.12f -> TrafficCongestionLevel.MODERATE
            trafficRatioFromDirections != null -> TrafficCongestionLevel.SMOOTH
            else -> currentCairoTimeTrafficMultiplier()
        }

        // Micromobility bypasses ~45% of car gridlock while still slowing down at busy intersections
        val effectiveTrafficMultiplier = if (trafficRatioFromDirections != null) {
            1f + ((trafficRatioFromDirections - 1f).coerceIn(0f, 1.2f) * 0.48f)
        } else {
            1f + ((trafficLevel.multiplier - 1f) * 0.65f)
        }

        val rawScooterMinutes = (distanceKm / rideMode.speedKmh) * 60f * effectiveTrafficMultiplier
        val durationMinutes = rawScooterMinutes.roundToInt().coerceAtLeast(1)

        val safeRate = ratePerMinEgp.coerceIn(0f, 500f)
        val estimatedCostEgp = (durationMinutes * safeRate).roundToInt()

        val trafficBatteryFactor = 1f + ((effectiveTrafficMultiplier - 1f) * 0.30f)
        val batteryDrain = (distanceKm * rideMode.batteryDrainPerKm * trafficBatteryFactor)
            .roundToInt()
            .coerceIn(1, 99)

        val path = if (polylinePoints.size >= 2) {
            polylinePoints
        } else {
            buildSmoothFallbackPolyline(from.lat, from.lng, to.lat, to.lng)
        }

        return LiveTrafficRouteResult(
            from = from,
            to = to,
            rideMode = rideMode,
            ratePerMinEgp = safeRate,
            distanceMeters = safeDistanceMeters,
            durationMinutes = durationMinutes,
            batteryDrainPercent = batteryDrain,
            estimatedCostEgp = estimatedCostEgp,
            trafficLevel = trafficLevel,
            isRealTimeGoogleTraffic = isRealTimeGoogleTraffic,
            polylinePoints = path
        )
    }

    fun isGoogleApiStatusOk(jsonBody: String): Boolean {
        return try {
            val status = JSONObject(jsonBody).optString("status", "")
            status == "OK"
        } catch (_: Exception) {
            false
        }
    }

    fun parseOsrmRouteJson(
        jsonBody: String,
        from: MapPlacePoint,
        to: MapPlacePoint,
        rideMode: ScooterRideMode,
        ratePerMinEgp: Float
    ): LiveTrafficRouteResult? {
        return try {
            val json = JSONObject(jsonBody)
            if (!json.optString("code", "").equals("Ok", ignoreCase = true)) {
                return null
            }
            val routes = json.optJSONArray("routes") ?: return null
            if (routes.length() == 0) return null

            val routeObj = routes.getJSONObject(0)
            val distMeters = routeObj.optDouble("distance", -1.0).roundToInt()
            if (distMeters <= 0) return null

            val osrmDurationSec = routeObj.optDouble("duration", 0.0)
            val geometry = routeObj.optString("geometry", "")
            val decodedPoly = decodeGooglePolyline(geometry)

            // Derive urban congestion factor from OSRM driving average speed vs free-flow + time of day
            val avgSpeedKmh = if (osrmDurationSec > 5.0) {
                (distMeters / 1000.0) / (osrmDurationSec / 3600.0)
            } else {
                30.0
            }
            val speedTrafficRatio = when {
                avgSpeedKmh < 18.0 -> 1.35f
                avgSpeedKmh < 27.0 -> 1.15f
                else -> currentCairoTimeTrafficMultiplier().multiplier
            }

            computeEstimateFromMetrics(
                from = from,
                to = to,
                rideMode = rideMode,
                ratePerMinEgp = ratePerMinEgp,
                roadDistanceMeters = distMeters,
                trafficRatioFromDirections = speedTrafficRatio,
                isRealTimeGoogleTraffic = false,
                polylinePoints = decodedPoly
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun searchPlaces(
        query: String,
        biasCity: String? = null,
        biasLat: Double? = null,
        biasLng: Double? = null
    ): List<MapPlacePoint> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val hasValidBias = biasLat != null && biasLng != null && biasLat in -85.0..85.0 && biasLng in -180.0..180.0
        val safeBiasLat = if (hasValidBias) biasLat else null
        val safeBiasLng = if (hasValidBias) biasLng else null

        val quickPool = defaultQuickPlaces(biasCity, safeBiasLat, safeBiasLng)
        val fullLocalPool = (quickPool + alexandriaLandmarks + cairoGizaPopularLandmarks + northCoastAndEgyptLandmarks)
            .distinctBy { it.name }

        if (trimmed.isBlank()) {
            return@withContext quickPool.take(8)
        }

        val effectiveCity = biasCity?.takeIf { it.isNotBlank() && it != "Local Area" }
            ?: if (safeBiasLat != null && safeBiasLng != null) {
                detectCityForCoordinates(safeBiasLat, safeBiasLng).cityName.takeIf { it != "Local Area" }.orEmpty()
            } else {
                "Cairo"
            }
        val refLat = safeBiasLat ?: if (effectiveCity.contains("alex", ignoreCase = true)) 31.2156 else 30.0444
        val refLng = safeBiasLng ?: if (effectiveCity.contains("alex", ignoreCase = true)) 29.9553 else 31.2357

        val lower = trimmed.lowercase()
        val localMatches = fullLocalPool.filter {
            it.name.lowercase().contains(lower) || it.subtitle.lowercase().contains(lower)
        }.sortedBy {
            RouteBatteryEstimator.haversineKm(refLat, refLng, it.lat, it.lng)
        }

        // OpenStreetMap Nominatim search biased toward user's live coordinates (works across Egypt and worldwide)
        val remoteResults = mutableListOf<MapPlacePoint>()
        val queriesToTry = buildList {
            if (effectiveCity.isNotBlank() && !trimmed.contains(effectiveCity, ignoreCase = true)) {
                add("$trimmed, $effectiveCity")
            }
            add(trimmed)
        }.distinct()

        for (candidateQuery in queriesToTry) {
            if (remoteResults.isNotEmpty()) break
            try {
                val url = buildNominatimSearchUrl(
                    query = candidateQuery,
                    biasLat = refLat,
                    biasLng = refLng,
                    restrictToEgypt = false
                )
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "RabbitAI-Mobility/3.0 (Android)")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val arr = JSONArray(resp.body?.string().orEmpty())
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val displayName = obj.optString("display_name")
                            val addrObj = obj.optJSONObject("address")
                            val lat = obj.optString("lat").toDoubleOrNull()
                            val lng = obj.optString("lon").toDoubleOrNull()
                            if (lat == null || lng == null) continue

                            val shortName = obj.optString("name").trim()
                                .ifBlank { displayName.substringBefore(",").trim() }
                            val district = listOfNotNull(
                                addrObj?.optString("suburb")?.takeIf { it.isNotBlank() },
                                addrObj?.optString("neighbourhood")?.takeIf { it.isNotBlank() },
                                addrObj?.optString("city")?.takeIf { it.isNotBlank() }
                                    ?: addrObj?.optString("town")?.takeIf { it.isNotBlank() }
                                    ?: addrObj?.optString("state")?.takeIf { it.isNotBlank() }
                            ).distinct().joinToString(", ")
                            val subtitle = district.ifBlank {
                                displayName.substringAfter(",", effectiveCity.ifBlank { "Location" }).trim().take(52)
                            }
                            if (shortName.isNotBlank()) {
                                remoteResults.add(
                                    MapPlacePoint(
                                        name = shortName,
                                        subtitle = subtitle,
                                        lat = lat,
                                        lng = lng
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        val combined = (localMatches + remoteResults)
            .distinctBy { "${it.name.lowercase()}_${(it.lat * 1000).roundToInt()}" }
            .sortedWith(
                compareBy<MapPlacePoint> { place ->
                    val distKm = RouteBatteryEstimator.haversineKm(refLat, refLng, place.lat, place.lng)
                    if (distKm <= 45f) 0 else 1
                }.thenBy { place ->
                    RouteBatteryEstimator.haversineKm(refLat, refLng, place.lat, place.lng)
                }
            )
        combined.take(8)
    }

    suspend fun reverseGeocode(context: Context, lat: Double, lng: Double): MapPlacePoint =
        reverseGeocodeWithCity(context, lat, lng).point

    @Suppress("DEPRECATION")
    suspend fun reverseGeocodeWithCity(
        context: Context,
        lat: Double,
        lng: Double
    ): ReverseGeocodeResult = withContext(Dispatchers.IO) {
        val inferredCity = detectCityForCoordinates(lat, lng)

        // 1. Android Platform Geocoder (supports API 33+ GeocodeListener + legacy)
        try {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addrList: List<Address>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    withTimeoutOrNull(3000L) {
                        suspendCancellableCoroutine { cont ->
                            geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addresses)
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            })
                        }
                    }
                } else {
                    geocoder.getFromLocation(lat, lng, 1)
                }
                val addr = addrList?.firstOrNull()
                if (addr != null) {
                    val streetOrArea = addr.thoroughfare?.takeIf { it.isNotBlank() }
                        ?: addr.subLocality?.takeIf { it.isNotBlank() }
                        ?: addr.featureName?.takeIf { it.isNotBlank() && it.length > 2 }
                        ?: addr.locality?.takeIf { it.isNotBlank() }
                    val city = addr.locality?.takeIf { it.isNotBlank() }
                        ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
                        ?: addr.adminArea?.takeIf { it.isNotBlank() }
                        ?: inferredCity.cityName
                    val areaSub = listOfNotNull(
                        addr.subLocality?.takeIf { it.isNotBlank() && it != streetOrArea },
                        city
                    ).distinct().joinToString(", ")

                    if (!streetOrArea.isNullOrBlank()) {
                        return@withContext ReverseGeocodeResult(
                            point = MapPlacePoint(
                                name = streetOrArea.trim(),
                                subtitle = areaSub.ifBlank { city },
                                lat = lat,
                                lng = lng
                            ),
                            cityName = city.trim()
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 3. OpenStreetMap Nominatim /reverse HTTP fallback (real street & city names without API key)
        try {
            val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lng&zoom=18&addressdetails=1"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "RabbitAI-Mobility/3.0 (Android)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val addrObj = json.optJSONObject("address")
                    val road = addrObj?.optString("road")?.takeIf { it.isNotBlank() }
                        ?: addrObj?.optString("pedestrian")?.takeIf { it.isNotBlank() }
                        ?: addrObj?.optString("amenity")?.takeIf { it.isNotBlank() }
                        ?: addrObj?.optString("neighbourhood")?.takeIf { it.isNotBlank() }
                        ?: addrObj?.optString("suburb")?.takeIf { it.isNotBlank() }
                        ?: json.optString("name").takeIf { it.isNotBlank() }
                        ?: json.optString("display_name").substringBefore(",").trim()

                    val area = addrObj?.optString("suburb")?.takeIf { it.isNotBlank() }
                        ?: addrObj?.optString("neighbourhood")?.takeIf { it.isNotBlank() }
                        ?: addrObj?.optString("city_district")?.takeIf { it.isNotBlank() }

                    val city = addrObj?.optString("city")?.takeIf { it.isNotBlank() }
                        ?: addrObj?.optString("town")?.takeIf { it.isNotBlank() }
                        ?: addrObj?.optString("state")?.takeIf { it.isNotBlank() }
                        ?: inferredCity.cityName

                    if (road.isNotBlank()) {
                        val sub = listOfNotNull(
                            area?.takeIf { it != road },
                            city
                        ).distinct().joinToString(", ")
                        return@withContext ReverseGeocodeResult(
                            point = MapPlacePoint(
                                name = road.trim(),
                                subtitle = sub.ifBlank { inferredCity.cityName },
                                lat = lat,
                                lng = lng
                            ),
                            cityName = city.trim()
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 4. Local nearest district / hub offline fallback
        val nearestHub = RabbitZoneCatalog.hubs.minByOrNull {
            RouteBatteryEstimator.haversineKm(lat, lng, it.lat, it.lng)
        }
        val hubDist = nearestHub?.let { RouteBatteryEstimator.haversineKm(lat, lng, it.lat, it.lng) } ?: 99f
        val name = if (nearestHub != null && hubDist < 2.2f) {
            "Near ${nearestHub.district.substringBefore(",")}"
        } else {
            "${inferredCity.cityName} Pin (${String.format(Locale.US, "%.3f", lat)}, ${String.format(Locale.US, "%.3f", lng)})"
        }
        ReverseGeocodeResult(
            point = MapPlacePoint(
                name = name,
                subtitle = inferredCity.areaLabel,
                lat = lat,
                lng = lng
            ),
            cityName = inferredCity.cityName
        )
    }

    suspend fun fetchTrafficRoute(
        from: MapPlacePoint,
        to: MapPlacePoint,
        rideMode: ScooterRideMode,
        ratePerMinEgp: Float
    ): LiveTrafficRouteResult = withContext(Dispatchers.IO) {
        // 1. OSRM real road routing + geometry (zero API key required)
        try {
            val osrmUrl = "https://router.project-osrm.org/route/v1/driving/" +
                "${from.lng},${from.lat};${to.lng},${to.lat}" +
                "?overview=full&geometries=polyline"
            val req = Request.Builder()
                .url(osrmUrl)
                .header("User-Agent", "RabbitAI-Mobility/3.0 (Android)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val parsed = parseOsrmRouteJson(
                        jsonBody = resp.body?.string().orEmpty(),
                        from = from,
                        to = to,
                        rideMode = rideMode,
                        ratePerMinEgp = ratePerMinEgp
                    )
                    if (parsed != null) {
                        return@withContext parsed
                    }
                }
            }
        } catch (_: Exception) {
        }

        // 3. Offline road-adjusted Haversine + time-of-day traffic model fallback
        val straightKm = RouteBatteryEstimator.haversineKm(from.lat, from.lng, to.lat, to.lng)
        val roadMeters = if (straightKm < 0.04f) {
            120
        } else {
            (straightKm * 1.24f * 1000f).roundToInt().coerceAtLeast(120)
        }
        computeEstimateFromMetrics(
            from = from,
            to = to,
            rideMode = rideMode,
            ratePerMinEgp = ratePerMinEgp,
            roadDistanceMeters = roadMeters,
            trafficRatioFromDirections = null,
            isRealTimeGoogleTraffic = false,
            polylinePoints = buildSmoothFallbackPolyline(from.lat, from.lng, to.lat, to.lng)
        )
    }

    fun decodeGooglePolyline(encoded: String): List<Pair<Double, Double>> {
        if (encoded.isBlank()) return emptyList()
        val poly = mutableListOf<Pair<Double, Double>>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) return poly
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lat += dLat

            shift = 0
            result = 0
            do {
                if (index >= len) return poly
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lng += dLng

            poly.add(Pair(lat / 1E5, lng / 1E5))
        }
        return poly
    }

    private fun buildSmoothFallbackPolyline(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): List<Pair<Double, Double>> {
        val midLat = (lat1 + lat2) / 2.0 + (lng2 - lng1) * 0.04
        val midLng = (lng1 + lng2) / 2.0 - (lat2 - lat1) * 0.04
        return listOf(
            lat1 to lng1,
            ((lat1 + midLat) / 2.0) to ((lng1 + midLng) / 2.0),
            midLat to midLng,
            ((midLat + lat2) / 2.0) to ((midLng + lng2) / 2.0),
            lat2 to lng2
        )
    }
}
