package com.example.ledgerapp.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class PieSlice(
    val label: String,
    val value: Long,
    val color: Color,
    val unspent: Boolean = false,
)

/** Keeps a slice label short enough to sit beside the pie. */
private fun shortLabel(label: String, max: Int = 14): String =
    if (label.length <= max) label else label.take(max - 1) + "…"

/**
 * Pie chart that turns when dragged. The slices turn; their labels stay upright and readable, placed at the
 * slice's current angle. Each label shows the name and the share of [base]. Colours come from the theme.
 */
@Composable
fun RotatingPie(slices: List<PieSlice>, base: Long, modifier: Modifier = Modifier) {
    var rotation by remember { mutableFloatStateOf(0f) }
    val total = slices.sumOf { it.value }
    val nameColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val shareColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier = modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val a1 = atan2(change.previousPosition.y - cy, change.previousPosition.x - cx)
                        val a2 = atan2(change.position.y - cy, change.position.x - cx)
                        val pi = kotlin.math.PI.toFloat()
                        var delta = a2 - a1
                        if (delta > pi) delta -= 2 * pi
                        if (delta < -pi) delta += 2 * pi
                        rotation += Math.toDegrees(delta.toDouble()).toFloat()
                        change.consume()
                    }
                },
        ) {
            val radius = size.minDimension * 0.24f
            val center = Offset(size.width / 2f, size.height / 2f)
            if (total <= 0L || base <= 0L) {
                drawCircle(color = trackColor, radius = radius, center = center)
                return@Canvas
            }
            val nameSize = 12.sp.toPx()
            val shareSize = 11.sp.toPx()
            val gap = 10.dp.toPx()
            val namePaint = Paint().apply { isAntiAlias = true; textSize = nameSize; isFakeBoldText = true }
            val sharePaint = Paint().apply { isAntiAlias = true; textSize = shareSize }
            val labels = mutableListOf<() -> Unit>()

            rotate(degrees = rotation, pivot = center) {
                var start = -90f
                slices.forEach { slice ->
                    if (slice.value <= 0L) return@forEach
                    val sweep = (slice.value.toDouble() / total * 360.0).toFloat()
                    drawArc(
                        color = slice.color,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2),
                    )
                    val share = slice.value.toDouble() / base * 100.0
                    if (share >= 2.0) {
                        // Work out where the label goes at the slice's current angle, so it can be drawn upright.
                        val angleDeg = start + sweep / 2f + rotation
                        val mid = Math.toRadians(angleDeg.toDouble())
                        val labelRadius = radius + gap
                        val x = center.x + labelRadius * cos(mid).toFloat()
                        val y = center.y + labelRadius * sin(mid).toFloat()
                        val rightSide = cos(mid) >= 0
                        val text = shortLabel(slice.label)
                        val percent = "%.0f%%".format(share)
                        labels += {
                            namePaint.textAlign = if (rightSide) Paint.Align.LEFT else Paint.Align.RIGHT
                            sharePaint.textAlign = namePaint.textAlign
                            namePaint.color = nameColor
                            sharePaint.color = shareColor
                            drawContext.canvas.nativeCanvas.drawText(text, x, y, namePaint)
                            drawContext.canvas.nativeCanvas.drawText(percent, x, y + nameSize + 2.dp.toPx(), sharePaint)
                        }
                    }
                    start += sweep
                }
            }
            // Labels are drawn outside the rotation so they stay upright and readable.
            labels.forEach { it() }
        }
    }
}
