package com.northfield.pielab.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.northfield.pielab.domain.FermentCurvePoint
import kotlin.math.roundToInt

/**
 * Interactive Cold/Room-Temp Yeast Decay Curve Canvas:
 * Plots cold-retard hours (0..96h) vs yeast percentage with optimal window shading.
 */
@Composable
fun YeastCurveCanvas(
    curvePoints: List<FermentCurvePoint>,
    selectedColdHours: Int,
    onSelectColdHours: (Int) -> Unit,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val curveColor = MaterialTheme.colorScheme.primary
    val optimalBandColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
    val markerRingColor = MaterialTheme.colorScheme.secondary
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .testTag("yeast_curve_canvas"),
    ) {
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .semantics { contentDescription = accessibilityLabel }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val padH = 24.dp.toPx()
                            val usableW = (size.width - padH * 2).coerceAtLeast(1f)
                            val frac = ((offset.x - padH) / usableW).coerceIn(0f, 1f)
                            onSelectColdHours((frac * 96f).roundToInt())
                        }
                    },
        ) {
            if (curvePoints.isEmpty()) return@Canvas
            val padH = 24.dp.toPx()
            val padV = 18.dp.toPx()
            val chartW = (size.width - padH * 2).coerceAtLeast(1f)
            val chartH = (size.height - padV * 2).coerceAtLeast(1f)

            val optStartX = padH + (18f / 96f) * chartW
            val optEndX = padH + (72f / 96f) * chartW
            drawRect(
                color = optimalBandColor,
                topLeft = Offset(optStartX, padV),
                size = Size(optEndX - optStartX, chartH),
            )

            for (i in 0..3) {
                val y = padV + chartH * (i / 3f)
                drawLine(gridColor, Offset(padH, y), Offset(padH + chartW, y), strokeWidth = 1f)
            }

            val maxPct = (curvePoints.maxOf { it.yeastPct }).coerceAtLeast(0.25)
            val mapped =
                curvePoints.map { pt ->
                    val x = padH + (pt.coldHours.toFloat() / 96f) * chartW
                    val normY = (pt.yeastPct / maxPct).toFloat().coerceIn(0f, 1f)
                    val y = padV + chartH * (1f - normY)
                    Offset(x, y)
                }

            val linePath = Path()
            val fillPath = Path()
            mapped.forEachIndexed { idx, offset ->
                if (idx == 0) {
                    linePath.moveTo(offset.x, offset.y)
                    fillPath.moveTo(offset.x, padV + chartH)
                    fillPath.lineTo(offset.x, offset.y)
                } else {
                    linePath.lineTo(offset.x, offset.y)
                    fillPath.lineTo(offset.x, offset.y)
                }
            }
            fillPath.lineTo(mapped.last().x, padV + chartH)
            fillPath.close()

            drawPath(path = fillPath, color = fillColor)
            drawPath(
                path = linePath,
                color = curveColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )

            val selFrac = (selectedColdHours.coerceIn(0, 96) / 96f)
            val selX = padH + selFrac * chartW
            val nearest =
                curvePoints.minByOrNull { kotlin.math.abs(it.coldHours - selectedColdHours) }
                    ?: curvePoints.first()
            val selY = padV + chartH * (1f - (nearest.yeastPct / maxPct).toFloat().coerceIn(0f, 1f))

            drawLine(
                color = markerRingColor.copy(alpha = 0.55f),
                start = Offset(selX, padV),
                end = Offset(selX, padV + chartH),
                strokeWidth = 1.5.dp.toPx(),
            )
            drawCircle(color = markerRingColor, radius = 7.dp.toPx(), center = Offset(selX, selY))
            drawCircle(color = curveColor, radius = 3.5.dp.toPx(), center = Offset(selX, selY))
        }
    }
}
