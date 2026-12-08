package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.ElectricScooter
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mobility.MobilityHub
import com.example.data.mobility.RabbitZoneCatalog
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.LightTextSecondary
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RabbitCyan
import com.example.ui.theme.RabbitMint
import com.example.ui.theme.ZynxCyanGlow
import com.example.util.rememberLiquidHaptics
import kotlin.math.roundToInt

/**
 * Interactive Greater Cairo & Giza Liquid Glass Fleet Map:
 * Shows Nile corridor, transit arteries, designated green parking zones,
 * hub pins with live scooter availability counts, and battery percentages.
 */
@Composable
fun CairoFleetInteractiveMap(
    isArabic: Boolean,
    isDark: Boolean,
    hubs: List<MobilityHub> = RabbitZoneCatalog.hubs,
    selectedHubId: String = hubs.firstOrNull()?.id.orEmpty(),
    onSelectHub: (MobilityHub) -> Unit = {},
    onQuickActionClick: ((MobilityHub) -> Unit)? = null,
    quickActionLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val haptics = rememberLiquidHaptics()
    var internalSelectedId by remember(selectedHubId) { mutableStateOf(selectedHubId) }
    val selectedHub = hubs.firstOrNull { it.id == internalSelectedId } ?: hubs.first()

    val infinite = rememberInfiniteTransition(label = "FleetMapPulse")
    val pulseRadius by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ParkingZonePulse"
    )

    val cardBg = if (isDark) Color(0xFF0A1326) else LightSurface
    val borderColor = if (isDark) Color(0x4000F0FF) else LightBorder
    val textPrimary = if (isDark) Color(0xFFF8FAFC) else LightTextPrimary
    val textSecondary = if (isDark) Color(0xFF94A3B8) else LightTextSecondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(1.2.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(14.dp)
            .testTag("cairo_fleet_interactive_map"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Map Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(RabbitMint.copy(alpha = 0.16f))
                        .border(1.dp, RabbitMint.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Live Fleet Map",
                        tint = RabbitMint,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (isArabic) "خريطة أسطول القاهرة والجيزة الحية" else "Live Hub & Fleet Map",
                        color = textPrimary,
                        fontFamily = OrbitronFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (isArabic) "اضغط على أي محطة لعرض البطاريات ومناطق الركن" else "Tap any pin for scooters, battery % & green parking zones",
                        color = textSecondary,
                        fontSize = 10.5.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x2210D876))
                    .border(1.dp, Color(0x6610D876), RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (isArabic) "${hubs.sumOf { it.activeEscooters }} سكوتر" else "${hubs.sumOf { it.activeEscooters }} LIVE",
                    color = RabbitMint,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Interactive Liquid Glass Map Canvas + Tappable Pins
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(236.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        if (isDark) listOf(Color(0xFF040A18), Color(0xFF0A1932), Color(0xFF071124))
                        else listOf(Color(0xFFE0F2FE), Color(0xFFF0F9FF), Color(0xFFEFF6FF))
                    )
                )
                .border(1.dp, if (isDark) Color(0x3338BDF8) else Color(0x440284C7), RoundedCornerShape(16.dp))
        ) {
            val density = LocalDensity.current
            val mapWidthPx = with(density) { maxWidth.toPx() }
            val mapHeightPx = with(density) { maxHeight.toPx() }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Tactical coordinate grid
                val gridColor = if (isDark) Color(0x1638BDF8) else Color(0x180284C7)
                for (i in 1..7) {
                    val x = w * (i / 8f)
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                }
                for (j in 1..4) {
                    val y = h * (j / 5f)
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }

                // Nile River curve passing through Zamalek & Maadi
                val nilePath = Path().apply {
                    moveTo(w * 0.47f, 0f)
                    cubicTo(
                        w * 0.44f, h * 0.28f,
                        w * 0.48f, h * 0.55f,
                        w * 0.52f, h
                    )
                }
                drawPath(
                    path = nilePath,
                    color = if (isDark) Color(0x380EA5E9) else Color(0x450284C7),
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = nilePath,
                    color = if (isDark) Color(0x8838BDF8) else Color(0xAA0284C7),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Transit ring corridor connecting Sheikh Zayed -> Zamalek -> CFC -> AUC
                val corridorPath = Path().apply {
                    moveTo(w * 0.14f, h * 0.61f)
                    lineTo(w * 0.19f, h * 0.36f)
                    lineTo(w * 0.46f, h * 0.39f)
                    lineTo(w * 0.67f, h * 0.37f)
                    lineTo(w * 0.77f, h * 0.44f)
                    lineTo(w * 0.87f, h * 0.62f)
                }
                drawPath(
                    path = corridorPath,
                    color = if (isDark) Color(0x33A855F7) else Color(0x337C3AED),
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )

                // Designated green parking zone geofence rings around every hub
                hubs.forEach { hub ->
                    val center = Offset(w * hub.mapNormX, h * hub.mapNormY)
                    val isSelected = hub.id == selectedHub.id
                    if (hub.isDesignatedParkingZone) {
                        val ringRadius = (if (isSelected) 22.dp.toPx() * pulseRadius else 14.dp.toPx())
                        drawCircle(
                            color = RabbitMint.copy(alpha = if (isSelected) 0.28f else 0.12f),
                            radius = ringRadius,
                            center = center
                        )
                        drawCircle(
                            color = RabbitMint.copy(alpha = if (isSelected) 0.85f else 0.40f),
                            radius = ringRadius,
                            center = center,
                            style = Stroke(width = if (isSelected) 1.8.dp.toPx() else 1.dp.toPx())
                        )
                    }
                }
            }

            // Legend Pill Top-Start
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDark) Color(0xCC060C1A) else Color(0xDDFFFFFF))
                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(RabbitMint))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isArabic) "منطقة ركن خضراء" else "Parking Zone",
                        color = textPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(ZynxCyanGlow))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isArabic) "نهر النيل" else "Nile Axis",
                        color = ZynxCyanGlow,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Interactive Pin Badges positioned by normalized map coords
            val pinHalfW = with(density) { 21.dp.toPx() }
            val pinHalfH = with(density) { 15.dp.toPx() }
            hubs.forEach { hub ->
                val isSelected = hub.id == selectedHub.id
                val pinScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.15f else 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    label = "PinScale_${hub.id}"
                )
                val pinBg by animateColorAsState(
                    targetValue = if (isSelected) ZynxCyanGlow else Color(0xEE0B162C),
                    label = "PinBg_${hub.id}"
                )

                val xPx = (mapWidthPx * hub.mapNormX - pinHalfW).roundToInt().coerceIn(4, (mapWidthPx - pinHalfW * 2 - 4).roundToInt().coerceAtLeast(4))
                val yPx = (mapHeightPx * hub.mapNormY - pinHalfH).roundToInt().coerceIn(4, (mapHeightPx - pinHalfH * 2 - 4).roundToInt().coerceAtLeast(4))

                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .graphicsLayer {
                            scaleX = pinScale
                            scaleY = pinScale
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .background(pinBg)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color.White else RabbitMint,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            haptics.click()
                            internalSelectedId = hub.id
                            onSelectHub(hub)
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag("map_pin_${hub.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ElectricScooter,
                            contentDescription = hub.name,
                            tint = if (isSelected) Color(0xFF040814) else RabbitMint,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${hub.activeEscooters}",
                            color = if (isSelected) Color(0xFF040814) else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        // Selected Hub Live Detail Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isDark) Color(0xFF0D1830) else LightSurfaceElevated)
                .border(1.dp, if (isDark) Color(0x3838BDF8) else LightBorder, RoundedCornerShape(14.dp))
                .padding(12.dp)
                .testTag("map_selected_hub_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedHub.name,
                        color = textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${selectedHub.district} • ${selectedHub.parkingZoneLabel}",
                        color = ZynxCyanGlow,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selectedHub.isDesignatedParkingZone) Color(0x2210D876) else Color(0x22F59E0B))
                        .border(
                            1.dp,
                            if (selectedHub.isDesignatedParkingZone) RabbitMint else Color(0xFFF59E0B),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalParking,
                            contentDescription = "Parking Zone",
                            tint = RabbitMint,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isArabic) "ركن معتمد" else "Green Zone",
                            color = RabbitMint,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MapMetricChip(
                    icon = Icons.Default.ElectricScooter,
                    label = "${selectedHub.activeEscooters} ${if (isArabic) "سكوتر" else "Scooters"}",
                    tint = RabbitMint,
                    textPrimary = textPrimary
                )
                MapMetricChip(
                    icon = Icons.AutoMirrored.Filled.DirectionsBike,
                    label = "${selectedHub.activeEbikes} ${if (isArabic) "دراجة" else "E-Bikes"}",
                    tint = Color(0xFFA3E635),
                    textPrimary = textPrimary
                )
                MapMetricChip(
                    icon = Icons.Default.BatteryChargingFull,
                    label = "${selectedHub.batteryAvgPercent}% ${if (isArabic) "بطارية" else "Avg"}",
                    tint = ZynxCyanGlow,
                    textPrimary = textPrimary
                )
                MapMetricChip(
                    icon = Icons.Default.Speed,
                    label = "${selectedHub.speedLimitKm} km/h",
                    tint = RabbitCyan,
                    textPrimary = textPrimary
                )
            }

            if (onQuickActionClick != null && !quickActionLabel.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.horizontalGradient(listOf(ZynxCyanGlow, RabbitMint)))
                        .clickable {
                            haptics.click()
                            onQuickActionClick(selectedHub)
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = quickActionLabel,
                        color = Color(0xFF040814),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun MapMetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    textPrimary: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            color = textPrimary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
