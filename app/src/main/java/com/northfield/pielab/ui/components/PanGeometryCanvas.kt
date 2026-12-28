package com.northfield.pielab.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.pielab.domain.PanShape
import kotlin.math.roundToInt

/**
 * Interactive Pan & Dough-Ball Geometry Canvas:
 * - Horizontal drag updates pan diameter (round) or length (rectangular)
 * - Vertical drag updates thickness factor (or width for rectangular pans)
 * - Renders live cornicione/slab cross-section profile along the bottom deck strip
 */
@Composable
fun PanGeometryCanvas(
    panShape: PanShape,
    diameterCm: Double,
    lengthCm: Double,
    widthCm: Double,
    thicknessFactor: Double,
    ballWeightGrams: Int,
    onGeometryDrag: (deltaHorizontalCm: Double, deltaThicknessOrWidth: Double) -> Unit,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var lastHapticTick by remember { mutableIntStateOf(ballWeightGrams / 10) }

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val rimColor = MaterialTheme.colorScheme.tertiary
    val sauceColor = MaterialTheme.colorScheme.primary
    val doughCoreColor = MaterialTheme.colorScheme.primaryContainer
    val inkColor = MaterialTheme.colorScheme.onSurface
    val steelColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .testTag("pan_geometry_canvas"),
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .semantics { contentDescription = accessibilityLabel }
                    .pointerInput(panShape) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaHoriz = dragAmount.x / 18.0
                            val deltaVert = -dragAmount.y / 420.0
                            onGeometryDrag(deltaHoriz, deltaVert)
                            val tick = ballWeightGrams / 10
                            if (tick != lastHapticTick) {
                                lastHapticTick = tick
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    },
        ) {
            drawStudioGrid(gridColor)

            val mainZoneHeight = size.height * 0.74f
            val center = Offset(size.width / 2f, mainZoneHeight / 2f)

            if (panShape == PanShape.ROUND) {
                drawRoundPan(
                    center = center,
                    maxAvailable = minOf(size.width * 0.76f, mainZoneHeight * 0.84f),
                    diameterCm = diameterCm,
                    thicknessFactor = thicknessFactor,
                    rimColor = rimColor,
                    sauceColor = sauceColor,
                    doughCoreColor = doughCoreColor,
                    inkColor = inkColor,
                )
            } else {
                drawRectangularPan(
                    center = center,
                    maxW = size.width * 0.76f,
                    maxH = mainZoneHeight * 0.80f,
                    lengthCm = lengthCm,
                    widthCm = widthCm,
                    thicknessFactor = thicknessFactor,
                    steelColor = steelColor,
                    rimColor = rimColor,
                    sauceColor = sauceColor,
                    inkColor = inkColor,
                )
            }

            drawCrustProfileStrip(
                topY = mainZoneHeight + 8f,
                thicknessFactor = thicknessFactor,
                rimColor = rimColor,
                doughCoreColor = doughCoreColor,
                inkColor = inkColor,
            )
        }
    }
}

private fun DrawScope.drawStudioGrid(gridColor: Color) {
    val step = 28.dp.toPx()
    var x = step
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

private fun DrawScope.drawRoundPan(
    center: Offset,
    maxAvailable: Float,
    diameterCm: Double,
    thicknessFactor: Double,
    rimColor: Color,
    sauceColor: Color,
    doughCoreColor: Color,
    inkColor: Color,
) {
    val scale = ((diameterCm - 15.0) / 40.0).coerceIn(0.25, 1.0).toFloat()
    val radius = (maxAvailable / 2f) * (0.45f + 0.55f * scale)
    val rimStroke = (10f + (thicknessFactor.toFloat() * 18f)).coerceIn(8f, 26f)

    drawCircle(
        color = doughCoreColor,
        radius = radius,
        center = center,
    )
    drawCircle(
        color = sauceColor.copy(alpha = 0.16f),
        radius = (radius - rimStroke * 0.7f).coerceAtLeast(12f),
        center = center,
    )
    drawCircle(
        color = rimColor,
        radius = radius,
        center = center,
        style = Stroke(width = rimStroke),
    )

    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    drawLine(
        color = inkColor.copy(alpha = 0.7f),
        start = Offset(center.x - radius, center.y),
        end = Offset(center.x + radius, center.y),
        strokeWidth = 2f,
        pathEffect = dash,
    )
    drawCircle(color = sauceColor, radius = 5.dp.toPx(), center = center)
}

private fun DrawScope.drawRectangularPan(
    center: Offset,
    maxW: Float,
    maxH: Float,
    lengthCm: Double,
    widthCm: Double,
    thicknessFactor: Double,
    steelColor: Color,
    rimColor: Color,
    sauceColor: Color,
    inkColor: Color,
) {
    val normL = (lengthCm / 55.0).coerceIn(0.35, 1.0).toFloat()
    val normW = (widthCm / 45.0).coerceIn(0.35, 1.0).toFloat()
    val rectW = maxW * normL
    val rectH = maxH * normW
    val topLeft = Offset(center.x - rectW / 2f, center.y - rectH / 2f)
    val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())

    drawRoundRect(
        color = rimColor.copy(alpha = 0.25f),
        topLeft = topLeft,
        size = Size(rectW, rectH),
        cornerRadius = corner,
    )
    drawRoundRect(
        color = sauceColor.copy(alpha = 0.14f),
        topLeft = Offset(topLeft.x + 10f, topLeft.y + 10f),
        size = Size((rectW - 20f).coerceAtLeast(20f), (rectH - 20f).coerceAtLeast(20f)),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
    )
    drawRoundRect(
        color = steelColor,
        topLeft = topLeft,
        size = Size(rectW, rectH),
        cornerRadius = corner,
        style = Stroke(width = (3f + thicknessFactor.toFloat() * 6f)),
    )

    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    drawLine(
        color = inkColor.copy(alpha = 0.6f),
        start = Offset(topLeft.x, topLeft.y + rectH / 2f),
        end = Offset(topLeft.x + rectW, topLeft.y + rectH / 2f),
        strokeWidth = 2f,
        pathEffect = dash,
    )
}

private fun DrawScope.drawCrustProfileStrip(
    topY: Float,
    thicknessFactor: Double,
    rimColor: Color,
    doughCoreColor: Color,
    inkColor: Color,
) {
    val barLeft = size.width * 0.12f
    val barWidth = size.width * 0.76f
    val stripHeight = (size.height - topY - 10f).coerceAtLeast(24f)
    val centerHeight = (stripHeight * ((thicknessFactor - 0.25) / 0.65).coerceIn(0.25, 0.90)).toFloat()
    val rimHeight = (centerHeight * 1.35f).coerceAtMost(stripHeight)
    val baselineY = topY + stripHeight

    drawLine(
        color = inkColor.copy(alpha = 0.45f),
        start = Offset(barLeft, baselineY),
        end = Offset(barLeft + barWidth, baselineY),
        strokeWidth = 2f,
    )
    drawRoundRect(
        color = doughCoreColor,
        topLeft = Offset(barLeft + 18f, baselineY - centerHeight),
        size = Size((barWidth - 36f).coerceAtLeast(20f), centerHeight),
        cornerRadius = CornerRadius(6f, 6f),
    )
    val rimDiameter = (rimHeight.roundToInt()).toFloat().coerceAtLeast(10f)
    drawCircle(
        color = rimColor,
        radius = rimDiameter / 2f,
        center = Offset(barLeft + 18f, baselineY - rimDiameter / 2f),
    )
    drawCircle(
        color = rimColor,
        radius = rimDiameter / 2f,
        center = Offset(barLeft + barWidth - 18f, baselineY - rimDiameter / 2f),
    )
}
