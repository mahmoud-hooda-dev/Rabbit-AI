package com.example.util

import android.content.Context
import android.os.Build
import android.view.Surface
import android.view.WindowManager

enum class ScreenEdge {
    RIGHT, TOP, LEFT, BOTTOM
}

data class SideButtonPlacement(
    val edge: ScreenEdge,
    /** Normalized position along the active edge (0f = top/left, 1f = bottom/right). */
    val edgeFraction: Float,
    val manufacturerLabel: String,
    val isRightEdgeInPortrait: Boolean = true
)

/**
 * Automatically recognizes where the physical Side / Power button sits on the device frame
 * using OEM hardware ergonomics heuristics + current Display rotation, with optional calibration.
 */
object SideButtonLocator {

    private const val PREFS_NAME = "rabbit_assistant_prefs"
    private const val KEY_CUSTOM_FRACTION = "side_button_fraction_override"
    private const val KEY_CUSTOM_EDGE = "side_button_edge_override"

    /**
     * Returns the base portrait-mode side-button placement recognized for the device manufacturer/model.
     */
    fun detectPortraitPlacement(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        model: String = Build.MODEL.orEmpty()
    ): SideButtonPlacement {
        val mfr = manufacturer.trim().lowercase()
        val mdl = model.trim().lowercase()

        return when {
            // Google Pixel series places Power button ABOVE Volume rocker (~30-32% down right edge)
            mfr.contains("google") || mdl.contains("pixel") -> SideButtonPlacement(
                edge = ScreenEdge.RIGHT,
                edgeFraction = 0.31f,
                manufacturerLabel = "Google Pixel"
            )
            // Samsung Galaxy S / Z / A series places Side button below Volume (~43-46% down right edge)
            mfr.contains("samsung") || mdl.startsWith("sm-") -> SideButtonPlacement(
                edge = ScreenEdge.RIGHT,
                edgeFraction = 0.44f,
                manufacturerLabel = "Samsung Galaxy"
            )
            // Xiaomi / Redmi / POCO phones place Power/Fingerprint side button slightly above middle
            mfr.contains("xiaomi") || mfr.contains("redmi") || mfr.contains("poco") -> SideButtonPlacement(
                edge = ScreenEdge.RIGHT,
                edgeFraction = 0.41f,
                manufacturerLabel = "Xiaomi / Redmi"
            )
            // OnePlus / OPPO / Realme places Power button comfortably on upper-middle right edge
            mfr.contains("oneplus") || mfr.contains("oppo") || mfr.contains("realme") -> SideButtonPlacement(
                edge = ScreenEdge.RIGHT,
                edgeFraction = 0.42f,
                manufacturerLabel = "OnePlus / OPPO"
            )
            // Sony Xperia side-mounted power/sensor sits near middle
            mfr.contains("sony") -> SideButtonPlacement(
                edge = ScreenEdge.RIGHT,
                edgeFraction = 0.48f,
                manufacturerLabel = "Sony Xperia"
            )
            // Motorola / Nothing / Vivo / Generic Android
            else -> SideButtonPlacement(
                edge = ScreenEdge.RIGHT,
                edgeFraction = 0.39f,
                manufacturerLabel = manufacturer.takeIf { it.isNotBlank() } ?: "Android Device"
            )
        }
    }

    /**
     * Maps portrait physical button coordinates cleanly to the active UI display rotation.
     */
    fun rotatePlacement(base: SideButtonPlacement, rotation: Int): SideButtonPlacement {
        val f = base.edgeFraction.coerceIn(0.12f, 0.88f)
        return when (rotation) {
            Surface.ROTATION_90 -> {
                val mappedEdge = when (base.edge) {
                    ScreenEdge.RIGHT -> ScreenEdge.TOP
                    ScreenEdge.TOP -> ScreenEdge.LEFT
                    ScreenEdge.LEFT -> ScreenEdge.BOTTOM
                    ScreenEdge.BOTTOM -> ScreenEdge.RIGHT
                }
                val mappedFraction = when (base.edge) {
                    ScreenEdge.RIGHT -> f
                    ScreenEdge.TOP -> 1f - f
                    ScreenEdge.LEFT -> f
                    ScreenEdge.BOTTOM -> 1f - f
                }
                base.copy(edge = mappedEdge, edgeFraction = mappedFraction)
            }
            Surface.ROTATION_180 -> {
                val mappedEdge = when (base.edge) {
                    ScreenEdge.RIGHT -> ScreenEdge.LEFT
                    ScreenEdge.LEFT -> ScreenEdge.RIGHT
                    ScreenEdge.TOP -> ScreenEdge.BOTTOM
                    ScreenEdge.BOTTOM -> ScreenEdge.TOP
                }
                base.copy(edge = mappedEdge, edgeFraction = 1f - f)
            }
            Surface.ROTATION_270 -> {
                val mappedEdge = when (base.edge) {
                    ScreenEdge.RIGHT -> ScreenEdge.BOTTOM
                    ScreenEdge.BOTTOM -> ScreenEdge.LEFT
                    ScreenEdge.LEFT -> ScreenEdge.TOP
                    ScreenEdge.TOP -> ScreenEdge.RIGHT
                }
                val mappedFraction = when (base.edge) {
                    ScreenEdge.RIGHT -> 1f - f
                    ScreenEdge.BOTTOM -> f
                    ScreenEdge.LEFT -> 1f - f
                    ScreenEdge.TOP -> f
                }
                base.copy(edge = mappedEdge, edgeFraction = mappedFraction)
            }
            else -> base.copy(edgeFraction = f)
        }
    }

    @Suppress("DEPRECATION")
    fun resolvePlacement(context: Context): SideButtonPlacement {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val detected = detectPortraitPlacement()
        val customFrac = if (prefs.contains(KEY_CUSTOM_FRACTION)) {
            prefs.getFloat(KEY_CUSTOM_FRACTION, detected.edgeFraction).coerceIn(0.12f, 0.88f)
        } else {
            detected.edgeFraction
        }
        val customEdgeName = prefs.getString(KEY_CUSTOM_EDGE, null)
        val customEdge = customEdgeName?.let {
            runCatching { ScreenEdge.valueOf(it) }.getOrNull()
        } ?: detected.edge

        val portrait = detected.copy(edge = customEdge, edgeFraction = customFrac)
        val rotation = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display?.rotation ?: Surface.ROTATION_0
            } else {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
            }
        } catch (_: Exception) {
            Surface.ROTATION_0
        }
        return rotatePlacement(portrait, rotation)
    }

    fun saveCalibration(context: Context, edge: ScreenEdge, fraction: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_EDGE, edge.name)
            .putFloat(KEY_CUSTOM_FRACTION, fraction.coerceIn(0.12f, 0.88f))
            .apply()
    }

    fun resetCalibration(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_CUSTOM_FRACTION)
            .remove(KEY_CUSTOM_EDGE)
            .apply()
    }
}
