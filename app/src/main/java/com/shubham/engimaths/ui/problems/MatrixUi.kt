package com.shubham.engimaths.ui.problems

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shubham.engimaths.math.Matrices
import com.shubham.engimaths.math.MatrixProblems
import com.shubham.engimaths.math.pretty
import com.shubham.engimaths.ui.ChipRow
import com.shubham.engimaths.ui.ErrorText
import com.shubham.engimaths.ui.Legend
import com.shubham.engimaths.ui.PlotColors
import com.shubham.engimaths.ui.SectionCard
import com.shubham.engimaths.ui.SolveButton
import com.shubham.engimaths.ui.StepsView
import com.shubham.engimaths.ui.num
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

private val presets2 = listOf("2 1 / 1 2", "4 1 / 2 3", "1 2 / 3 4", "1 2 / 0 1", "0 -1 / 1 0")
private val presets3 = listOf("2 1 1 / 1 2 1 / 0 0 1", "6 -2 2 / -2 3 -1 / 2 -1 3", "1 2 0 / 2 -1 0 / 0 0 -1", "2 0 1 / 1 2 0 / 0 0 2")

/** "2 1 / 1 2" → 9 cells laid out row by row for that size (unused cells blank). */
private fun specCells(spec: String): Array<String> {
    val rows = spec.split('/').map { it.trim().split(' ').filter { s -> s.isNotEmpty() } }
    val n = rows.size
    return Array(9) { k -> if (k < n * n) rows[k / n][k % n] else "" }
}

/** Matrix entry grid. Calls onSolved with the matrix when the user presses Solve. */
@Composable
private fun MatrixInput(only2: Boolean = false, onSolved: (Array<DoubleArray>?) -> Unit) {
    var n by remember { mutableStateOf(if (only2) 2 else 3) }
    val cells = remember { mutableStateListOf(*specCells(if (only2) presets2[0] else presets3[0])) }
    var err by remember { mutableStateOf<String?>(null) }
    fun load(spec: String) {
        val v = specCells(spec)
        n = if (spec.split('/').size == 2) 2 else 3
        for (i in v.indices) cells[i] = v[i]
    }

    SectionCard("Your matrix A") {
        if (!only2) ChipRow(listOf("2 × 2", "3 × 3"), if (n == 2) "2 × 2" else "3 × 3") {
            load(if (it.startsWith("2")) presets2[0] else presets3[0])
        }
        Text("Examples:")
        ChipRow(if (n == 2) presets2 else presets3, null) { load(it) }
        for (i in 0 until n) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (j in 0 until n) OutlinedTextField(
                value = cells[i * n + j],
                onValueChange = { cells[i * n + j] = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center),
                modifier = Modifier.width(84.dp)
            )
        }
        SolveButton {
            val vals = (0 until n * n).map { num(cells[it]) }
            if (vals.any { it == null }) { err = "Fill every entry with a number"; onSolved(null) }
            else { err = null; onSolved(Array(n) { i -> DoubleArray(n) { j -> vals[i * n + j]!! } }) }
        }
        ErrorText(err)
    }
}

@Composable
fun EigenProblem() {
    var a by remember { mutableStateOf<Array<DoubleArray>?>(null) }
    MatrixInput { a = it }
    val m = a ?: return
    val (steps, answer) = remember(m) { MatrixProblems.eigenSolve(m) }
    StepsView(steps, answer)
    if (m.size == 2) SectionCard("What A does to the plane") { TransformPicture(m) }
}

@Composable
fun CayleyProblem() {
    var a by remember { mutableStateOf<Array<DoubleArray>?>(null) }
    MatrixInput { a = it }
    val m = a ?: return
    val (steps, answer) = remember(m) { MatrixProblems.cayley(m) }
    StepsView(steps, answer)
}

@Composable
fun TransformProblem() {
    var a by remember { mutableStateOf<Array<DoubleArray>?>(null) }
    MatrixInput(only2 = true) { a = it }
    val m = a ?: return
    val det = Matrices.det(m)
    SectionCard("A acting on the plane") {
        TransformPicture(m)
        Text("Area scale factor = |A| = ${pretty(det)}" + if (det < 0) " (negative: the plane is flipped)" else "")
        val ev = MatrixProblems.eigenvalues(m)
        Text(
            if (ev.any { it.second != 0.0 }) "Complex eigenvalues: A rotates every direction, so no orange lines."
            else "Along each orange line A just stretches by its eigenvalue: λ = " + ev.joinToString(", ") { pretty(it.first) }
        )
    }
}

@Composable
private fun TransformPicture(a: Array<DoubleArray>) {
    val fg = MaterialTheme.colorScheme.onSurface
    val eigen = MatrixProblems.eigenvalues(a).filter { it.second == 0.0 }.map { it.first }
    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
        val c = Offset(size.width / 2, size.height / 2)
        var reach = 1.5
        for ((x, y) in listOf(1.0 to 1.0, 1.0 to -1.0, -1.0 to 1.0, -1.0 to -1.0))
            reach = max(reach, max(abs(a[0][0] * x + a[0][1] * y), abs(a[1][0] * x + a[1][1] * y)))
        val unit = (size.minDimension / 2 / (reach * 1.15)).toFloat()
        fun p(x: Double, y: Double) = Offset(c.x + (x * unit).toFloat(), c.y - (y * unit).toFloat())
        fun t(x: Double, y: Double) = p(a[0][0] * x + a[0][1] * y, a[1][0] * x + a[1][1] * y)
        drawLine(fg.copy(alpha = 0.4f), Offset(0f, c.y), Offset(size.width, c.y), 2f)
        drawLine(fg.copy(alpha = 0.4f), Offset(c.x, 0f), Offset(c.x, size.height), 2f)
        for (k in -1..1) {
            val kd = k.toDouble()
            drawLine(PlotColors.gray.copy(alpha = 0.6f), p(kd, -1.0), p(kd, 1.0), 2f)
            drawLine(PlotColors.gray.copy(alpha = 0.6f), p(-1.0, kd), p(1.0, kd), 2f)
            drawLine(PlotColors.blue.copy(alpha = 0.6f), t(kd, -1.0), t(kd, 1.0), 3f)
            drawLine(PlotColors.blue.copy(alpha = 0.6f), t(-1.0, kd), t(1.0, kd), 3f)
        }
        val circle = Path(); val ellipse = Path()
        for (i in 0..120) {
            val th = 2 * PI * i / 120
            val q = p(cos(th), sin(th)); val r = t(cos(th), sin(th))
            if (i == 0) { circle.moveTo(q.x, q.y); ellipse.moveTo(r.x, r.y) } else { circle.lineTo(q.x, q.y); ellipse.lineTo(r.x, r.y) }
        }
        drawPath(circle, PlotColors.gray, style = Stroke(3f))
        drawPath(ellipse, PlotColors.blue, style = Stroke(5f))
        drawLine(PlotColors.green, c, t(1.0, 0.0), 6f)
        drawLine(PlotColors.pink, c, t(0.0, 1.0), 6f)
        for (l in eigen) for (v in MatrixProblems.eigenspace(a, l)) {
            val len = sqrt(v[0] * v[0] + v[1] * v[1])
            val ux = v[0] / len * reach * 1.2; val uy = v[1] / len * reach * 1.2
            drawLine(PlotColors.orange, p(-ux, -uy), p(ux, uy), 4f)
        }
    }
    Legend(listOf(PlotColors.gray to "before", PlotColors.blue to "after A", PlotColors.green to "A·i", PlotColors.pink to "A·j", PlotColors.orange to "eigen-directions"))
}
