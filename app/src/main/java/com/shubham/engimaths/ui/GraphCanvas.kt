package com.shubham.engimaths.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shubham.engimaths.math.fmt
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

data class PlotSeries(
    val f: (Double) -> Double,
    val color: Color,
    val width: Float = 5f,
    val dashed: Boolean = false,
)

/** A dot drawn on the graph, e.g. a coefficient or a sample point. */
data class PlotPoint(val x: Double, val y: Double, val color: Color)

class GraphState(
    private val x0: Double, private val x1: Double,
    private val y0: Double, private val y1: Double,
) {
    var xMin by mutableDoubleStateOf(x0)
    var xMax by mutableDoubleStateOf(x1)
    var yMin by mutableDoubleStateOf(y0)
    var yMax by mutableDoubleStateOf(y1)
    var tapX by mutableStateOf<Double?>(null)

    fun reset() { xMin = x0; xMax = x1; yMin = y0; yMax = y1; tapX = null }
}

@Composable
fun rememberGraphState(xMin: Double, xMax: Double, yMin: Double, yMax: Double, vararg keys: Any?): GraphState =
    remember(*keys) { GraphState(xMin, xMax, yMin, yMax) }

/** Pick a "nice" grid step (1, 2, 5 × 10ⁿ). */
private fun niceStep(range: Double): Double {
    val raw = range / 6
    val mag = 10.0.pow(floor(log10(raw)))
    val r = raw / mag
    return mag * when { r < 1.5 -> 1.0; r < 3.5 -> 2.0; r < 7.5 -> 5.0; else -> 10.0 }
}

/**
 * Pinch to zoom, drag to pan, tap to read values. The button in the corner resets the view.
 */
@Composable
fun GraphCanvas(
    state: GraphState,
    series: List<PlotSeries>,
    modifier: Modifier = Modifier,
    height: Dp = 280.dp,
    points: List<PlotPoint> = emptyList(),
    showTapReadout: Boolean = true,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val axisColor = MaterialTheme.colorScheme.onSurface
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val bg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val paint = remember { Paint().apply { isAntiAlias = true; textSize = 26f } }

    Box(modifier.fillMaxWidth().height(height)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .clipToBounds()
                .pointerInput(state) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val w = size.width.toDouble(); val h = size.height.toDouble()
                        val xr = state.xMax - state.xMin; val yr = state.yMax - state.yMin
                        val cxU = state.xMin + centroid.x / w * xr
                        val cyU = state.yMax - centroid.y / h * yr
                        val nxr = xr / zoom; val nyr = yr / zoom
                        val dx = -pan.x / w * nxr; val dy = pan.y / h * nyr
                        val newXMin = cxU - centroid.x / w * nxr + dx
                        val newYMax = cyU + centroid.y / h * nyr + dy
                        state.xMin = newXMin; state.xMax = newXMin + nxr
                        state.yMax = newYMax; state.yMin = newYMax - nyr
                    }
                }
                .pointerInput(state) {
                    detectTapGestures { p ->
                        val xr = state.xMax - state.xMin
                        state.tapX = state.xMin + p.x / size.width * xr
                    }
                }
        ) {
            val w = size.width; val h = size.height
            val xr = state.xMax - state.xMin; val yr = state.yMax - state.yMin
            if (xr <= 0 || yr <= 0) return@Canvas
            fun sx(x: Double) = ((x - state.xMin) / xr * w).toFloat()
            fun sy(y: Double) = (h - (y - state.yMin) / yr * h).toFloat()
            paint.color = labelColor

            // grid + labels
            val stepX = niceStep(xr)
            var gx = ceil(state.xMin / stepX) * stepX
            val labelY = sy(0.0).coerceIn(28f, h - 6f)
            while (gx <= state.xMax) {
                val px = sx(gx)
                drawLine(gridColor, Offset(px, 0f), Offset(px, h), 1f)
                if (abs(gx) > stepX / 2) drawIntoCanvas { it.nativeCanvas.drawText(fmt(gx, 3), px + 4f, labelY - 6f, paint) }
                gx += stepX
            }
            val stepY = niceStep(yr)
            var gy = ceil(state.yMin / stepY) * stepY
            val labelX = sx(0.0).coerceIn(4f, w - 80f)
            while (gy <= state.yMax) {
                val py = sy(gy)
                drawLine(gridColor, Offset(0f, py), Offset(w, py), 1f)
                if (abs(gy) > stepY / 2) drawIntoCanvas { it.nativeCanvas.drawText(fmt(gy, 3), labelX + 6f, py - 6f, paint) }
                gy += stepY
            }
            // axes
            if (state.yMin <= 0 && state.yMax >= 0) drawLine(axisColor, Offset(0f, sy(0.0)), Offset(w, sy(0.0)), 2f)
            if (state.xMin <= 0 && state.xMax >= 0) drawLine(axisColor, Offset(sx(0.0), 0f), Offset(sx(0.0), h), 2f)

            // curves
            val samples = (w / 2).toInt().coerceAtLeast(50)
            for (s in series) {
                val path = Path()
                var penDown = false
                var prevY = 0f
                for (i in 0..samples) {
                    val x = state.xMin + xr * i / samples
                    val y = try { s.f(x) } catch (e: Exception) { Double.NaN }
                    if (!y.isFinite()) { penDown = false; continue }
                    val py = sy(y).coerceIn(-4 * h, 5 * h)
                    val px = sx(x)
                    if (penDown && abs(py - prevY) > 1.2f * h) penDown = false // discontinuity / asymptote
                    if (penDown) path.lineTo(px, py) else path.moveTo(px, py)
                    penDown = true
                    prevY = py
                }
                drawPath(
                    path, s.color,
                    style = Stroke(
                        width = s.width,
                        pathEffect = if (s.dashed) PathEffect.dashPathEffect(floatArrayOf(18f, 12f)) else null
                    )
                )
            }
            for (p in points) drawCircle(p.color, 8f, Offset(sx(p.x), sy(p.y)))

            // tap readout
            val tx = state.tapX
            if (showTapReadout && tx != null) {
                val px = sx(tx)
                drawLine(axisColor.copy(alpha = 0.5f), Offset(px, 0f), Offset(px, h), 2f)
                var line = 0
                paint.color = axisColor.toArgb()
                drawIntoCanvas { it.nativeCanvas.drawText("x = ${fmt(tx, 3)}", 12f, 32f, paint) }
                for (s in series) {
                    val y = try { s.f(tx) } catch (e: Exception) { Double.NaN }
                    line++
                    if (y.isFinite()) {
                        drawCircle(s.color, 9f, Offset(px, sy(y)))
                        paint.color = s.color.toArgb()
                        drawIntoCanvas { it.nativeCanvas.drawText("y = ${fmt(y, 4)}", 12f, 32f + 30f * line, paint) }
                    }
                }
                paint.color = labelColor
            }
        }
        FilledTonalIconButton(
            onClick = { state.reset() },
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
        ) { Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Reset view") }
    }
}
