package com.example.data.mobility

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class MobilityHub(
    val id: String,
    val name: String,
    val district: String,
    val description: String,
    val activeEscooters: Int,
    val activeEbikes: Int,
    val speedLimitKm: Int,
    val isDesignatedParkingZone: Boolean,
    val operationalHours: String = "24/7 Active Fleet",
    val batteryAvgPercent: Int = 88,
    val parkingZoneLabel: String = "Green Zone P1",
    val mapNormX: Float = 0.5f,
    val mapNormY: Float = 0.5f,
    val lat: Double = 30.0444,
    val lng: Double = 31.2357
)

enum class ScooterRideMode(
    val labelEn: String,
    val labelAr: String,
    val speedKmh: Float,
    val batteryDrainPerKm: Float,
    val costPerMinEgp: Float
) {
    ECO("Eco (15 km/h)", "اقتصادي (15 كم/س)", 15f, 2.2f, 2.2f),
    STANDARD("Standard (20 km/h)", "قياسي (20 كم/س)", 20f, 2.6f, 2.6f),
    SPORT("Sport (25 km/h)", "رياضي (25 كم/س)", 25f, 3.2f, 3.0f)
}

data class RouteEstimateResult(
    val startHub: MobilityHub,
    val endHub: MobilityHub,
    val rideMode: ScooterRideMode,
    val distanceKm: Float,
    val estimatedMinutes: Int,
    val batteryDrainPercent: Int,
    val estimatedCostEgp: Int
)

object RouteBatteryEstimator {
    private const val UNLOCK_FEE_EGP = 10f
    private const val URBAN_ROAD_FACTOR = 1.24f

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2.0) * sin(dLng / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return (r * c).toFloat()
    }

    fun estimate(
        startHub: MobilityHub,
        endHub: MobilityHub,
        mode: ScooterRideMode = ScooterRideMode.STANDARD
    ): RouteEstimateResult {
        val rawKm = if (startHub.id == endHub.id) {
            1.4f
        } else {
            (haversineKm(startHub.lat, startHub.lng, endHub.lat, endHub.lng) * URBAN_ROAD_FACTOR)
                .coerceAtLeast(1.2f)
        }
        val roundedKm = ((rawKm * 10f).roundToInt() / 10f)
        val mins = ((roundedKm / mode.speedKmh) * 60f).roundToInt().coerceAtLeast(4)
        val drain = (roundedKm * mode.batteryDrainPerKm).roundToInt().coerceIn(3, 98)
        val cost = (UNLOCK_FEE_EGP + mins * mode.costPerMinEgp).roundToInt().coerceAtLeast(15)
        return RouteEstimateResult(
            startHub = startHub,
            endHub = endHub,
            rideMode = mode,
            distanceKm = roundedKm,
            estimatedMinutes = mins,
            batteryDrainPercent = drain,
            estimatedCostEgp = cost
        )
    }
}

object RabbitZoneCatalog {

    val hubs: List<MobilityHub> = listOf(
        MobilityHub(
            id = "cairo_auc",
            name = "AUC New Cairo Campus Hub",
            district = "New Cairo (Fifth Settlement)",
            description = "High-density university corridor connecting Gates 4, 1, and surrounding smart housing communities.",
            activeEscooters = 18,
            activeEbikes = 8,
            speedLimitKm = 20,
            isDesignatedParkingZone = true,
            batteryAvgPercent = 94,
            parkingZoneLabel = "Green Gate 4 Zone",
            mapNormX = 0.77f,
            mapNormY = 0.44f,
            lat = 30.0196,
            lng = 31.4997
        ),
        MobilityHub(
            id = "zayed_arkan",
            name = "Arkan Plaza & Business Hub",
            district = "Sheikh Zayed",
            description = "Executive commercial and dining hub with dedicated micro-mobility lanes along 26th of July corridor.",
            activeEscooters = 14,
            activeEbikes = 6,
            speedLimitKm = 20,
            isDesignatedParkingZone = true,
            batteryAvgPercent = 91,
            parkingZoneLabel = "Arkan East Bay P2",
            mapNormX = 0.19f,
            mapNormY = 0.36f,
            lat = 30.0189,
            lng = 30.9735
        ),
        MobilityHub(
            id = "cairo_cfc",
            name = "Cairo Festival City Hub",
            district = "New Cairo",
            description = "Integrated retail and corporate business district with prioritized zero-emission transit stations.",
            activeEscooters = 22,
            activeEbikes = 10,
            speedLimitKm = 25,
            isDesignatedParkingZone = true,
            batteryAvgPercent = 89,
            parkingZoneLabel = "CFC Fountain Plaza",
            mapNormX = 0.67f,
            mapNormY = 0.37f,
            lat = 30.0315,
            lng = 31.4095
        ),
        MobilityHub(
            id = "zamalek_brazil",
            name = "Zamalek Island Urban Hub",
            district = "Zamalek, Cairo",
            description = "Dense heritage and embassy zone. Micromobility solves severe street parking congestion.",
            activeEscooters = 12,
            activeEbikes = 4,
            speedLimitKm = 20,
            isDesignatedParkingZone = true,
            batteryAvgPercent = 86,
            parkingZoneLabel = "Brazil St Green Dock",
            mapNormX = 0.46f,
            mapNormY = 0.39f,
            lat = 30.0609,
            lng = 31.2197
        ),
        MobilityHub(
            id = "maadi_road9",
            name = "Maadi Road 9 Transit Point",
            district = "Maadi, Cairo",
            description = "Pedestrian-friendly green suburb connecting residential villas to metro transit artery.",
            activeEscooters = 10,
            activeEbikes = 5,
            speedLimitKm = 20,
            isDesignatedParkingZone = true,
            batteryAvgPercent = 92,
            parkingZoneLabel = "Road 9 Metro Bay",
            mapNormX = 0.51f,
            mapNormY = 0.68f,
            lat = 29.9602,
            lng = 31.2569
        ),
        MobilityHub(
            id = "october_palm_hills",
            name = "Palm Hills Compound Station",
            district = "6th of October City",
            description = "Master-planned residential community with internal paved bike lanes and school commutes.",
            activeEscooters = 16,
            activeEbikes = 7,
            speedLimitKm = 22,
            isDesignatedParkingZone = true,
            batteryAvgPercent = 87,
            parkingZoneLabel = "Clubhouse Green Zone",
            mapNormX = 0.14f,
            mapNormY = 0.61f,
            lat = 30.0085,
            lng = 30.9412
        ),
        MobilityHub(
            id = "nac_financial",
            name = "New Capital Financial District",
            district = "New Administrative Capital",
            description = "Government ministries and Green River smart corridor built natively for micro-mobility integration.",
            activeEscooters = 25,
            activeEbikes = 12,
            speedLimitKm = 25,
            isDesignatedParkingZone = true,
            batteryAvgPercent = 96,
            parkingZoneLabel = "Green River Station A",
            mapNormX = 0.87f,
            mapNormY = 0.62f,
            lat = 30.0094,
            lng = 31.7443
        ),
        MobilityHub(
            id = "sahel_marassi",
            name = "Marassi & Sahel North Coast Hub",
            district = "North Coast (Seasonal & Year-round)",
            description = "Resort community internal transit reducing reliance on carbon-heavy golf carts and passenger vehicles.",
            activeEscooters = 30,
            activeEbikes = 15,
            speedLimitKm = 22,
            isDesignatedParkingZone = true,
            batteryAvgPercent = 95,
            parkingZoneLabel = "Marina Promenade P1",
            mapNormX = 0.25f,
            mapNormY = 0.15f,
            lat = 30.9685,
            lng = 28.7654
        )
    )
}

