package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Mutates [outPath] into a crisp 4-point celestial diamond star without per-frame allocations.
 */
private fun buildFourPointStarPath(
    outPath: Path,
    centerX: Float,
    centerY: Float,
    outerRadius: Float,
    waistFactor: Float = 0.20f,
    verticalStretch: Float = 1.14f
) {
    outPath.reset()

    val topY = centerY - outerRadius * verticalStretch
    val bottomY = centerY + outerRadius * verticalStretch
    val rightX = centerX + outerRadius
    val leftX = centerX - outerRadius

    val waist = outerRadius * waistFactor
    val tipRound = outerRadius * 0.06f

    outPath.moveTo(centerX - tipRound, topY + tipRound)
    outPath.quadraticTo(centerX, topY, centerX + tipRound, topY + tipRound)

    outPath.cubicTo(
        centerX + waist * 0.35f, centerY - waist * 1.4f,
        centerX + waist * 1.4f, centerY - waist * 0.35f,
        rightX - tipRound, centerY - tipRound
    )
    outPath.quadraticTo(rightX, centerY, rightX - tipRound, centerY + tipRound)

    outPath.cubicTo(
        centerX + waist * 1.4f, centerY + waist * 0.35f,
        centerX + waist * 0.35f, centerY + waist * 1.4f,
        centerX + tipRound, bottomY - tipRound
    )
    outPath.quadraticTo(centerX, bottomY, centerX - tipRound, bottomY - tipRound)

    outPath.cubicTo(
        centerX - waist * 0.35f, centerY + waist * 1.4f,
        centerX - waist * 1.4f, centerY + waist * 0.35f,
        leftX + tipRound, centerY + tipRound
    )
    outPath.quadraticTo(leftX, centerY, leftX + tipRound, centerY - tipRound)

    outPath.cubicTo(
        centerX - waist * 1.4f, centerY - waist * 0.35f,
        centerX - waist * 0.35f, centerY - waist * 1.4f,
        centerX - tipRound, topY + tipRound
    )
    outPath.close()
}

/**
 * Creates a rounded four-pointed star vector path.
 */
fun createRoundedFourPointStarPath(
    centerX: Float,
    centerY: Float,
    outerRadius: Float,
    waistFactor: Float = 0.22f,
    verticalStretch: Float = 1.14f
): Path {
    return Path().apply {
        buildFourPointStarPath(
            outPath = this,
            centerX = centerX,
            centerY = centerY,
            outerRadius = outerRadius,
            waistFactor = waistFactor,
            verticalStretch = verticalStretch
        )
    }
}

/**
 * Rabbit AI Emerald-Prismatic Star Cluster (Splash & Feature Showcase):
 * - Sleek sharp-faceted emerald, cyan-mint, and pearl-white constellation stars.
 * - Zero-allocation Path reuse for lag-free 120fps rendering.
 */
@Composable
fun GalaxyAiFlowLogo(
    modifier: Modifier = Modifier,
    size: Dp = 175.dp,
    customScale: Float = 1.0f,
    glowAlpha: Float = 1.0f
) {
    val transition = rememberInfiniteTransition(label = "RabbitNovaFlowOrbit")
    val twoPi = (2 * Math.PI).toFloat()
    val smoothBezier = androidx.compose.animation.core.CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f)

    val orbitalPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = twoPi,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "NovaFlowPhase"
    )

    val breathingPulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = smoothBezier),
            repeatMode = RepeatMode.Reverse
        ),
        label = "NovaFlowBreath"
    )

    val p1 = androidx.compose.runtime.remember { Path() }
    val p2 = androidx.compose.runtime.remember { Path() }
    val p3 = androidx.compose.runtime.remember { Path() }
    val p4 = androidx.compose.runtime.remember { Path() }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val canvasW = this.size.width
            val canvasH = this.size.height
            val center = Offset(canvasW / 2f, canvasH / 2f)
            val baseRadius = (canvasW.coerceAtMost(canvasH) / 2f) * customScale * breathingPulse

            // Subtle luminous emerald-aqua aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x3800FFA3).copy(alpha = 0.24f * glowAlpha),
                        Color(0x1E00F0FF).copy(alpha = 0.14f * glowAlpha),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.05f
                ),
                radius = baseRadius * 1.05f,
                center = center
            )

            val orbitR = baseRadius * 0.11f

            val angle2 = orbitalPhase + (Math.PI.toFloat() * 0.5f)
            val star2Center = Offset(
                center.x - baseRadius * 0.34f + orbitR * kotlin.math.cos(angle2),
                center.y + baseRadius * 0.14f + orbitR * 0.7f * kotlin.math.sin(angle2)
            )
            val star2Radius = baseRadius * 0.32f * (1f + 0.10f * kotlin.math.sin(angle2))

            val angle4 = orbitalPhase + (Math.PI.toFloat() * 1.5f)
            val star4Center = Offset(
                center.x + baseRadius * 0.40f + orbitR * kotlin.math.cos(angle4),
                center.y + baseRadius * 0.34f + orbitR * 0.7f * kotlin.math.sin(angle4)
            )
            val star4Radius = baseRadius * 0.18f * (1f + 0.14f * kotlin.math.sin(angle4))

            val angle3 = orbitalPhase + Math.PI.toFloat()
            val star3Center = Offset(
                center.x - baseRadius * 0.22f + orbitR * kotlin.math.cos(angle3),
                center.y - baseRadius * 0.42f + orbitR * 0.7f * kotlin.math.sin(angle3)
            )
            val star3Radius = baseRadius * 0.21f * (1f + 0.12f * kotlin.math.sin(angle3))

            val angle1 = orbitalPhase
            val star1Center = Offset(
                center.x + baseRadius * 0.08f + orbitR * 0.8f * kotlin.math.cos(angle1),
                center.y - baseRadius * 0.02f + orbitR * 0.6f * kotlin.math.sin(angle1)
            )
            val star1Radius = baseRadius * 0.52f * (1f + 0.08f * kotlin.math.sin(angle1))

            rotate(degrees = 10f * kotlin.math.sin(angle2), pivot = star2Center) {
                buildFourPointStarPath(p2, star2Center.x, star2Center.y, star2Radius, 0.17f, 1.16f)
                drawPath(
                    path = p2,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF00F0FF), Color(0xFF10D876), Color(0xFF059669)),
                        startY = star2Center.y - star2Radius * 1.16f,
                        endY = star2Center.y + star2Radius * 1.16f
                    ),
                    style = Fill
                )
            }

            rotate(degrees = -14f * kotlin.math.sin(angle4), pivot = star4Center) {
                buildFourPointStarPath(p4, star4Center.x, star4Center.y, star4Radius, 0.18f, 1.12f)
                drawPath(
                    path = p4,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFA7F3D0), Color(0xFF00FFA3)),
                        startY = star4Center.y - star4Radius,
                        endY = star4Center.y + star4Radius
                    ),
                    style = Fill
                )
            }

            rotate(degrees = 14f * kotlin.math.sin(angle3), pivot = star3Center) {
                buildFourPointStarPath(p3, star3Center.x, star3Center.y, star3Radius, 0.17f, 1.14f)
                drawPath(
                    path = p3,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, Color(0xFF67E8F9), Color(0xFF10B981)),
                        startY = star3Center.y - star3Radius,
                        endY = star3Center.y + star3Radius
                    ),
                    style = Fill
                )
            }

            rotate(degrees = 8f * kotlin.math.sin(angle1), pivot = star1Center) {
                buildFourPointStarPath(p1, star1Center.x, star1Center.y, star1Radius, 0.16f, 1.18f)
                drawPath(
                    path = p1,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFECFDF5), Color(0xFF00FFA3), Color(0xFF00F0FF), Color(0xFF10B981)),
                        start = Offset(star1Center.x - star1Radius, star1Center.y - star1Radius * 1.18f),
                        end = Offset(star1Center.x + star1Radius, star1Center.y + star1Radius * 1.18f)
                    ),
                    style = Fill
                )
            }
        }
    }
}

/**
 * Ultra-lightweight, high-performance AI Wheel Icon for badges, avatars, top-bars, and drawers.
 */
@Composable
fun GalaxyAiWheelIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val starPath = androidx.compose.runtime.remember(size, density) {
        val px = with(density) { size.toPx() }
        val center = px / 2f
        val outerRadius = (px / 2f) * 0.92f
        createRoundedFourPointStarPath(
            centerX = center,
            centerY = center,
            outerRadius = outerRadius,
            waistFactor = 0.15f,
            verticalStretch = 1.14f
        )
    }

    val gradient = androidx.compose.runtime.remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFECFDF5),
                Color(0xFF00FFA3),
                Color(0xFF06B6D4)
            )
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "WheelRotate")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WheelRotation"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = rotation }
    ) {
        drawPath(
            path = starPath,
            brush = gradient,
            style = Fill
        )
    }
}

/**
 * New Signature Homepage AI Stars Logo ("Prismatic Supernova Constellation"):
 * - Crisp 8-ray faceted supernova core (primary vertical/horizontal emerald-pearl star + diagonal diamond rays)
 * - Tilted dual celestial orbit ellipse with 3 twinkling 3D-parallax satellite stars
 * - Smooth traveling prism light-sweep and zero-allocation Canvas paths (120fps, zero lag)
 */
@Composable
fun HomepageAiStarsLogo(
    modifier: Modifier = Modifier,
    size: Dp = 108.dp
) {
    val transition = rememberInfiniteTransition(label = "SupernovaAiStars")
    val twoPi = (2.0 * Math.PI).toFloat()
    val smoothEase = androidx.compose.animation.core.CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f)

    // Smooth continuous orbit for satellite stars
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = twoPi,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SupernovaOrbitAngle"
    )

    // Gentle breathing pulse for supernova core & diagonal light rays
    val pulseScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = smoothEase),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SupernovaPulse"
    )

    // Slow celestial shimmer rotation for the diagonal flare rays
    val flareTilt by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = smoothEase),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SupernovaFlareTilt"
    )

    // Traveling crystal sheen sweep across the faceted star
    val sheenSweep by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "SupernovaSheen"
    )

    // Pre-allocated Path instances to prevent per-frame GC churn
    val coreMainPath = androidx.compose.runtime.remember { Path() }
    val coreCrossRayPath = androidx.compose.runtime.remember { Path() }
    val satPathA = androidx.compose.runtime.remember { Path() }
    val satPathB = androidx.compose.runtime.remember { Path() }
    val satPathC = androidx.compose.runtime.remember { Path() }
    val facetLeft = androidx.compose.runtime.remember { Path() }
    val facetBottomRight = androidx.compose.runtime.remember { Path() }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.50f
            val cy = h * 0.50f
            val minDim = w.coerceAtMost(h)
            val center = Offset(cx, cy)

            // 1. Soft translucent celestial halo
            val auraR = minDim * 0.48f * (0.94f + 0.08f * pulseScale)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x4000FFA3),
                        Color(0x2800F0FF),
                        Color(0x16A7F3D0),
                        Color.Transparent
                    ),
                    center = center,
                    radius = auraR
                ),
                radius = auraR,
                center = center
            )

            // 2. Two tilted fine orbital ellipse tracks
            val trackRx = minDim * 0.42f
            val trackRy = minDim * 0.165f
            rotate(degrees = -26f, pivot = center) {
                drawOval(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.22f to Color(0x8800FFA3),
                        0.50f to Color(0xAA00F0FF),
                        0.76f to Color.Transparent,
                        1.0f to Color.Transparent,
                        center = center
                    ),
                    topLeft = Offset(cx - trackRx, cy - trackRy),
                    size = androidx.compose.ui.geometry.Size(trackRx * 2f, trackRy * 2f),
                    style = Stroke(width = 1.25.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
            }
            rotate(degrees = 32f, pivot = center) {
                drawOval(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.30f to Color(0x70ECFEFF),
                        0.62f to Color(0x8834D399),
                        0.90f to Color.Transparent,
                        1.0f to Color.Transparent,
                        center = center
                    ),
                    topLeft = Offset(cx - trackRx * 0.90f, cy - trackRy * 0.88f),
                    size = androidx.compose.ui.geometry.Size(trackRx * 1.80f, trackRy * 1.76f),
                    style = Stroke(width = 1.0.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
            }

            // Helper lambda to map tilted 3D ellipse angle -> (Offset, depth 0..1)
            fun tiltedOrbitPoint(angle: Float, tiltDeg: Float, rx: Float, ry: Float): Pair<Offset, Float> {
                val localX = rx * kotlin.math.cos(angle)
                val localY = ry * kotlin.math.sin(angle)
                val rad = Math.toRadians(tiltDeg.toDouble()).toFloat()
                val cosT = kotlin.math.cos(rad)
                val sinT = kotlin.math.sin(rad)
                val x = cx + localX * cosT - localY * sinT
                val y = cy + localX * sinT + localY * cosT
                val depth = ((kotlin.math.sin(angle) + 1f) * 0.5f).coerceIn(0f, 1f)
                return Offset(x, y) to depth
            }

            val (posA, depthA) = tiltedOrbitPoint(orbitAngle, -26f, trackRx, trackRy)
            val (posB, depthB) = tiltedOrbitPoint(orbitAngle + 2.3f, 32f, trackRx * 0.90f, trackRy * 0.88f)
            val (posC, depthC) = tiltedOrbitPoint(-orbitAngle * 1.25f + 4.1f, -26f, trackRx * 0.72f, trackRy * 1.05f)

            // Draw satellites BEHIND core first (depth < 0.5f)
            fun drawSatelliteStar(path: Path, pos: Offset, baseR: Float, depth: Float, colors: List<Color>, rotDeg: Float) {
                val r = baseR * (0.76f + 0.42f * depth)
                val alpha = (0.58f + 0.42f * depth).coerceIn(0.4f, 1f)
                rotate(degrees = rotDeg, pivot = pos) {
                    buildFourPointStarPath(path, pos.x, pos.y, r, waistFactor = 0.16f, verticalStretch = 1.15f)
                    drawPath(
                        path = path,
                        brush = Brush.verticalGradient(
                            colors = colors,
                            startY = pos.y - r * 1.15f,
                            endY = pos.y + r * 1.15f
                        ),
                        alpha = alpha,
                        style = Fill
                    )
                }
            }

            val satColorA = listOf(Color.White, Color(0xFF00FFA3), Color(0xFF059669))
            val satColorB = listOf(Color(0xFFECFEFF), Color(0xFF00F0FF), Color(0xFF0284C7))
            val satColorC = listOf(Color(0xFFFEF9C3), Color(0xFFFDE047), Color(0xFF34D399))

            if (depthA < 0.5f) drawSatelliteStar(satPathA, posA, minDim * 0.095f, depthA, satColorA, 18f * kotlin.math.sin(orbitAngle))
            if (depthB < 0.5f) drawSatelliteStar(satPathB, posB, minDim * 0.080f, depthB, satColorB, -20f * kotlin.math.cos(orbitAngle))
            if (depthC < 0.5f) drawSatelliteStar(satPathC, posC, minDim * 0.068f, depthC, satColorC, 24f * kotlin.math.sin(orbitAngle * 1.5f))

            // 3. Diagonal Secondary Crystal Rays (45 deg offset, thinner razor flare)
            val diagR = minDim * 0.25f * pulseScale
            rotate(degrees = 45f + flareTilt, pivot = center) {
                buildFourPointStarPath(
                    outPath = coreCrossRayPath,
                    centerX = cx,
                    centerY = cy,
                    outerRadius = diagR,
                    waistFactor = 0.10f,
                    verticalStretch = 1.0f
                )
                drawPath(
                    path = coreCrossRayPath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xBB00F0FF), Color(0x4400FFA3)),
                        center = center,
                        radius = diagR
                    ),
                    style = Fill
                )
            }

            // 4. Primary Faceted 4-Point Supernova Star Core
            val coreR = minDim * 0.305f * pulseScale
            val coreStretch = 1.18f
            rotate(degrees = flareTilt * 0.35f, pivot = center) {
                buildFourPointStarPath(
                    outPath = coreMainPath,
                    centerX = cx,
                    centerY = cy,
                    outerRadius = coreR,
                    waistFactor = 0.15f,
                    verticalStretch = coreStretch
                )

                // Prismatic emerald -> pearl -> aqua body with traveling sheen
                val sheenX = cx + (sheenSweep - 0.5f) * coreR * 2.0f
                drawPath(
                    path = coreMainPath,
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFFECFDF5),
                            0.30f to Color(0xFF00FFA3),
                            0.68f to Color(0xFF00F0FF),
                            1.00f to Color(0xFF10B981)
                        ),
                        start = Offset(sheenX - coreR, cy - coreR * coreStretch),
                        end = Offset(sheenX + coreR, cy + coreR * coreStretch)
                    ),
                    style = Fill
                )

                // Crisp white-silver outer jewel rim
                drawPath(
                    path = coreMainPath,
                    color = Color.White.copy(alpha = 0.78f),
                    style = Stroke(width = 1.15.dp.toPx())
                )

                // Faceted top-left light bevel & bottom-right depth bevel
                facetLeft.reset()
                facetLeft.moveTo(cx, cy - coreR * coreStretch * 0.92f)
                facetLeft.lineTo(cx, cy)
                facetLeft.lineTo(cx - coreR * 0.90f, cy)
                facetLeft.close()
                drawPath(path = facetLeft, color = Color.White.copy(alpha = 0.28f), style = Fill)

                facetBottomRight.reset()
                facetBottomRight.moveTo(cx, cy + coreR * coreStretch * 0.92f)
                facetBottomRight.lineTo(cx, cy)
                facetBottomRight.lineTo(cx + coreR * 0.90f, cy)
                facetBottomRight.close()
                drawPath(path = facetBottomRight, color = Color(0xFF022C22).copy(alpha = 0.22f), style = Fill)

                // Brilliant core jewel glint
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0x88ECFEFF), Color.Transparent),
                        center = center,
                        radius = coreR * 0.34f
                    ),
                    radius = coreR * 0.34f,
                    center = center
                )
            }

            // Draw foreground satellites IN FRONT of supernova core (depth >= 0.5f)
            if (depthA >= 0.5f) drawSatelliteStar(satPathA, posA, minDim * 0.095f, depthA, satColorA, 18f * kotlin.math.sin(orbitAngle))
            if (depthB >= 0.5f) drawSatelliteStar(satPathB, posB, minDim * 0.080f, depthB, satColorB, -20f * kotlin.math.cos(orbitAngle))
            if (depthC >= 0.5f) drawSatelliteStar(satPathC, posC, minDim * 0.068f, depthC, satColorC, 24f * kotlin.math.sin(orbitAngle * 1.5f))
        }
    }
}
