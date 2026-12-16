package com.example.ui.components

import com.rabbitmobility.rabbitai.R
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Contour 1: Ear apex sweeping down outer ear to rounded nose, chin curve,
 * and C-shaped front leg/paw hook on the bottom-right.
 */
fun createRabbitContour1(width: Float, height: Float): Path {
    val path = Path()
    val scaleX = width / 260f
    val scaleY = height / 260f
    fun tx(x: Float) = x * scaleX
    fun ty(y: Float) = y * scaleY

    path.moveTo(tx(88.0f), ty(33.7f))
    path.cubicTo(tx(94.2f), ty(27.8f), tx(118.8f), ty(48.6f), tx(160.8f), ty(82.7f))
    path.cubicTo(tx(194.4f), ty(110.2f), tx(219.0f), ty(128.9f), tx(220.2f), ty(145.7f))
    path.cubicTo(tx(221.0f), ty(159.7f), tx(205.6f), ty(167.3f), tx(184.6f), ty(167.3f))
    path.cubicTo(tx(162.2f), ty(167.3f), tx(146.2f), ty(179.3f), tx(146.2f), ty(196.1f))
    path.cubicTo(tx(146.2f), ty(206.5f), tx(152.4f), ty(212.9f), tx(160.2f), ty(215.7f))
    return path
}

/**
 * Contour 2: Ear apex curving down inner ear to crisp shoulder cusp, back arch,
 * and inward spiral curl on the bottom-left.
 */
fun createRabbitContour2(width: Float, height: Float): Path {
    val path = Path()
    val scaleX = width / 260f
    val scaleY = height / 260f
    fun tx(x: Float) = x * scaleX
    fun ty(y: Float) = y * scaleY

    path.moveTo(tx(88.0f), ty(33.7f))
    path.cubicTo(tx(83.0f), ty(38.5f), tx(83.8f), ty(64.5f), tx(98.6f), ty(81.3f))
    path.cubicTo(tx(116.0f), ty(100.9f), tx(145.4f), ty(112.1f), tx(167.8f), ty(116.9f))
    path.cubicTo(tx(149.6f), ty(119.1f), tx(128.6f), ty(118.0f), tx(102.0f), ty(115.8f))
    path.cubicTo(tx(68.4f), ty(113.0f), tx(42.6f), ty(131.7f), tx(41.0f), ty(165.3f))
    path.cubicTo(tx(39.0f), ty(200.3f), tx(64.2f), ty(227.8f), tx(97.8f), ty(218.5f))
    path.cubicTo(tx(130.0f), ty(208.7f), tx(137.0f), ty(172.3f), tx(121.6f), ty(156.9f))
    path.cubicTo(tx(106.2f), ty(141.5f), tx(79.6f), ty(144.8f), tx(74.0f), ty(162.5f))
    return path
}

/**
 * Exact continuous monoline Rabbit silhouette matching the adaptive launcher icon vector:
 * Inner spiral curl (bottom-left) -> back arch -> ear cusp -> tall ear apex -> rounded nose -> bottom-right paw C-hook.
 */
fun createRabbitContinuousLinePath(width: Float, height: Float): Path {
    val path = Path()
    val scaleX = width / 260f
    val scaleY = height / 260f
    fun tx(x: Float) = x * scaleX
    fun ty(y: Float) = y * scaleY

    path.moveTo(tx(74.0f), ty(162.5f))
    path.cubicTo(tx(79.6f), ty(144.8f), tx(106.2f), ty(141.5f), tx(121.6f), ty(156.9f))
    path.cubicTo(tx(137.0f), ty(172.3f), tx(130.0f), ty(208.7f), tx(97.8f), ty(218.5f))
    path.cubicTo(tx(64.2f), ty(227.8f), tx(39.0f), ty(200.3f), tx(41.0f), ty(165.3f))
    path.cubicTo(tx(42.6f), ty(131.7f), tx(68.4f), ty(113.0f), tx(102.0f), ty(115.8f))
    path.cubicTo(tx(128.6f), ty(118.0f), tx(149.6f), ty(119.1f), tx(167.8f), ty(116.9f))
    path.cubicTo(tx(145.4f), ty(112.1f), tx(116.0f), ty(100.9f), tx(98.6f), ty(81.3f))
    path.cubicTo(tx(83.8f), ty(64.5f), tx(83.0f), ty(38.5f), tx(88.0f), ty(33.7f))
    path.cubicTo(tx(94.2f), ty(27.8f), tx(118.8f), ty(48.6f), tx(160.8f), ty(82.7f))
    path.cubicTo(tx(194.4f), ty(110.2f), tx(219.0f), ty(128.9f), tx(220.2f), ty(145.7f))
    path.cubicTo(tx(221.0f), ty(159.7f), tx(205.6f), ty(167.3f), tx(184.6f), ty(167.3f))
    path.cubicTo(tx(162.2f), ty(167.3f), tx(146.2f), ty(179.3f), tx(146.2f), ty(196.1f))
    path.cubicTo(tx(146.2f), ty(206.5f), tx(152.4f), ty(212.9f), tx(160.2f), ty(215.7f))
    return path
}

/**
 * Diagonal gradient matching the Rabbit AI launcher icon:
 * Bright mint-cyan (#2CEAA3 / #18D2D8) -> electric blue (#3B82F6) -> vibrant purple (#A855F7).
 */
fun rabbitRibbonBrush(canvasW: Float, canvasH: Float): Brush = Brush.linearGradient(
    colorStops = arrayOf(
        0.00f to Color(0xFF2CEAA3),
        0.25f to Color(0xFF18D2D8),
        0.58f to Color(0xFF3B82F6),
        1.00f to Color(0xFFA855F7)
    ),
    start = Offset(canvasW * (198f / 260f), canvasH * (28f / 260f)),
    end = Offset(canvasW * (52f / 260f), canvasH * (224f / 260f))
)

/**
 * Unified Rabbit AI Brand Emblem using the exact traced VectorDrawable (`ic_rabbit_logo`)
 * matching the adaptive launcher icon across all app UI surfaces.
 */
@Composable
fun RabbitBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    framed: Boolean = true,
    circular: Boolean = false,
    animateGlow: Boolean = false
) {
    val glowAlpha = if (animateGlow) {
        val transition = rememberInfiniteTransition(label = "RabbitBrandGlow")
        val p by transition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.34f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "GlowAlpha"
        )
        p
    } else {
        0f
    }

    Box(
        modifier = modifier
            .size(size)
            .background(Color.Transparent)
            .padding(if (circular) size * 0.06f else size * 0.02f),
        contentAlignment = Alignment.Center
    ) {
        if (animateGlow) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val r = this.size.minDimension * 0.50f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF2CEAA3).copy(alpha = glowAlpha),
                            Color(0xFFA855F7).copy(alpha = glowAlpha * 0.65f),
                            Color.Transparent
                        ),
                        center = c,
                        radius = r
                    ),
                    radius = r,
                    center = c
                )
            }
        }

        Image(
            painter = painterResource(id = R.drawable.ic_rabbit_logo),
            contentDescription = "Rabbit AI Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun RabbitLineDrawingLogo(
    drawProgress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 190.dp,
    strokeWidth: Dp = 7.5.dp,
    lineColor: Color = Color.White,
    showGlowSpark: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "RabbitSpark")
    val sparkPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SparkPulse"
    )

    val measure = remember { PathMeasure() }
    val drawnSegment = remember { Path() }

    Box(
        modifier = modifier
            .size(size)
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .background(Color.Transparent)
        ) {
            val canvasW = this.size.width
            val canvasH = this.size.height

            val continuousPath = createRabbitContinuousLinePath(canvasW, canvasH)
            measure.setPath(continuousPath, false)
            val totalLen = measure.length

            if (totalLen > 0f && drawProgress > 0f) {
                val clampedProgress = drawProgress.coerceIn(0f, 1f)
                val targetDistance = totalLen * clampedProgress

                drawnSegment.reset()
                measure.getSegment(0f, targetDistance, drawnSegment, true)

                var tipPos: Offset? = null
                if (clampedProgress in 0.01f..0.99f) {
                    tipPos = measure.getPosition(targetDistance)
                }

                val ribbonGradient = rabbitRibbonBrush(canvasW, canvasH)
                val tubePx = strokeWidth.toPx()

                // 1. Soft ambient glow halo
                drawPath(
                    path = drawnSegment,
                    brush = ribbonGradient,
                    style = Stroke(
                        width = tubePx + 10.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    ),
                    alpha = 0.20f
                )

                // 2. Clean solid gradient ribbon matching app icon
                drawPath(
                    path = drawnSegment,
                    brush = ribbonGradient,
                    style = Stroke(
                        width = tubePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    ),
                    alpha = 1.0f
                )

                // 3. Leading radiant drawing spark while animating
                if (showGlowSpark && tipPos != null) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White,
                                Color(0xDD14EAC8),
                                Color(0x44A64BFF),
                                Color.Transparent
                            ),
                            center = tipPos,
                            radius = 18.dp.toPx() * sparkPulse
                        ),
                        center = tipPos,
                        radius = 18.dp.toPx() * sparkPulse
                    )

                    drawCircle(
                        color = Color.White,
                        center = tipPos,
                        radius = 3.8.dp.toPx()
                    )
                }
            }
        }
    }
}
