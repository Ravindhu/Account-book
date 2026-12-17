package com.example.ledgerapp.ui

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.rotate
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

/**
 * Pie chart that turns when dragged. Each slice is labelled with its name and its share of [base].
 */
@Composable
fun RotatingPie(slices: List<PieSlice>, base: Long, modifier: Modifier = Modifier) {
    var rotation by remember { mutableFloatStateOf(0f) }
    val total = slices.sumOf { it.value }
    Box(modifier = modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .size(180.dp)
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
            val radius = size.minDimension * 0.30f
            val center = Offset(size.width / 2f, size.height / 2f)
            if (total <= 0L || base <= 0L) {
                drawCircle(color = Color(0xFFE3E7EE), radius = radius, center = center)
                return@Canvas
            }
            val labelPaint = Paint().apply {
                isAntiAlias = true
                textSize = 11.sp.toPx()
            }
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
                        val mid = Math.toRadians((start + sweep / 2f).toDouble())
                        val labelRadius = radius + 14.dp.toPx()
                        val x = center.x + labelRadius * cos(mid).toFloat()
                        val y = center.y + labelRadius * sin(mid).toFloat()
                        labelPaint.textAlign = if (cos(mid) >= 0) Paint.Align.LEFT else Paint.Align.RIGHT
                        labelPaint.isFakeBoldText = true
                        labelPaint.color = android.graphics.Color.rgb(29, 35, 48)
                        drawContext.canvas.nativeCanvas.drawText(slice.label, x, y, labelPaint)
                        labelPaint.isFakeBoldText = false
                        labelPaint.color = android.graphics.Color.rgb(107, 116, 133)
                        drawContext.canvas.nativeCanvas.drawText(
                            "${"%.0f".format(share)}%",
                            x,
                            y + labelPaint.textSize + 2.dp.toPx(),
                            labelPaint,
                        )
                    }
                    start += sweep
                }
            }
        }
    }
}
