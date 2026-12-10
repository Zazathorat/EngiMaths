package com.shubham.engimaths.ui.problems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shubham.engimaths.math.Fourier
import com.shubham.engimaths.math.FourierProblems
import com.shubham.engimaths.math.PieceSpec
import com.shubham.engimaths.math.pretty
import com.shubham.engimaths.ui.ChipRow
import com.shubham.engimaths.ui.ErrorText
import com.shubham.engimaths.ui.ExprField
import com.shubham.engimaths.ui.GraphCanvas
import com.shubham.engimaths.ui.Legend
import com.shubham.engimaths.ui.Mono
import com.shubham.engimaths.ui.PlotColors
import com.shubham.engimaths.ui.PlotSeries
import com.shubham.engimaths.ui.ProblemHeader
import com.shubham.engimaths.ui.SectionCard
import com.shubham.engimaths.ui.SimpleTable
import com.shubham.engimaths.ui.SolveButton
import com.shubham.engimaths.ui.StepsView
import com.shubham.engimaths.ui.rememberGraphState
import kotlin.math.abs
import kotlin.math.max

private data class Example(val name: String, val pieces: List<PieceSpec>, val deduce: String = "")

private fun examplesFor(kind: FourierProblems.Kind): List<Example> = when (kind) {
    FourierProblems.Kind.FULL -> listOf(
        Example("x² on (−π, π)", listOf(PieceSpec("-pi", "pi", "x^2")), "pi"),
        Example("x on (−π, π)", listOf(PieceSpec("-pi", "pi", "x")), "pi/2"),
        Example("Square wave", listOf(PieceSpec("-pi", "0", "-1"), PieceSpec("0", "pi", "1")), "pi/2"),
        Example("x + x² on (−π, π)", listOf(PieceSpec("-pi", "pi", "x + x^2")), "pi"),
        Example("x² on (0, 2π)", listOf(PieceSpec("0", "2pi", "x^2")), "0"),
        Example("(π − x)/2 on (0, 2π)", listOf(PieceSpec("0", "2pi", "(pi - x)/2")), "pi/2"),
        Example("|x| on (−1, 1)", listOf(PieceSpec("-1", "1", "abs(x)")), "0"),
        Example("x sin x on (−π, π)", listOf(PieceSpec("-pi", "pi", "x sin(x)")), "pi/2"),
        Example("eˣ on (−π, π)", listOf(PieceSpec("-pi", "pi", "e^x")), ""),
    )
    FourierProblems.Kind.COSINE -> listOf(
        Example("x on (0, π)", listOf(PieceSpec("0", "pi", "x")), "0"),
        Example("x on (0, 2)", listOf(PieceSpec("0", "2", "x")), ""),
        Example("sin x on (0, π)", listOf(PieceSpec("0", "pi", "sin(x)")), ""),
        Example("2-piece on (0, 2)", listOf(PieceSpec("0", "1", "x"), PieceSpec("1", "2", "2 - x")), ""),
    )
    FourierProblems.Kind.SINE -> listOf(
        Example("x on (0, π)", listOf(PieceSpec("0", "pi", "x")), "pi/2"),
        Example("1 on (0, π)", listOf(PieceSpec("0", "pi", "1")), "pi/2"),
        Example("x(π − x) on (0, π)", listOf(PieceSpec("0", "pi", "x(pi - x)")), "pi/2"),
        Example("cos x on (0, π)", listOf(PieceSpec("0", "pi", "cos(x)")), ""),
    )
}

@Composable
fun FourierProblem(kind: FourierProblems.Kind) {
    val ex = examplesFor(kind)
    val pieces = remember(kind) { mutableStateListOf<PieceSpec>().apply { addAll(ex[0].pieces) } }
    var deduce by remember(kind) { mutableStateOf(ex[0].deduce) }
    var sol by remember(kind) { mutableStateOf<FourierProblems.Solution?>(null) }
    var err by remember(kind) { mutableStateOf<String?>(null) }
    var terms by remember { mutableFloatStateOf(3f) }

    SectionCard("Your f(x)") {
        Text("Examples:")
        ChipRow(ex.map { it.name }, null) { name ->
            val e = ex.first { it.name == name }
            pieces.clear(); pieces.addAll(e.pieces); deduce = e.deduce; sol = null
        }
        Text(if (kind == FourierProblems.Kind.FULL) "Define f piece by piece over one full period:" else "Define f on (0, l):")
        pieces.forEachIndexed { i, p ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExprField(p.fromText, { pieces[i] = p.copy(fromText = it) }, "from", Modifier.weight(1f))
                ExprField(p.toText, { pieces[i] = p.copy(toText = it) }, "to", Modifier.weight(1f))
                if (pieces.size > 1) IconButton(onClick = { pieces.removeAt(i) }) { Icon(Icons.Filled.Delete, "Remove piece") }
            }
            ExprField(p.exprText, { pieces[i] = p.copy(exprText = it) }, "f(x) on this piece")
        }
        OutlinedButton(onClick = { pieces.add(PieceSpec(pieces.lastOrNull()?.toText ?: "0", "pi", "0")) }) {
            Icon(Icons.Filled.Add, null); Text(" Add a piece")
        }
        ExprField(deduce, { deduce = it }, "Deduce at x = (optional, e.g. pi/2)")
        Text("Limits accept pi, 2pi, -pi/2, numbers…")
        SolveButton {
            err = null; sol = null
            try { sol = FourierProblems.solve(kind, pieces.toList(), deduce.ifBlank { null }) } catch (e: Exception) { err = e.message ?: "Couldn't solve" }
        }
        ErrorText(err)
    }

    val s = sol ?: return
    ProblemHeader(s.problem)
    StepsView(
        if (kind == FourierProblems.Kind.FULL) s.steps + FourierProblems.parseval(s) else s.steps,
        s.answer
    )

    val r = s.result
    val n = terms.toInt()
    val lMax = s.pieces.maxOf { it.to }
    val start = if (kind == FourierProblems.Kind.FULL) r.c else -lMax
    val period = if (kind == FourierProblems.Kind.FULL) 2 * r.l else 2 * lMax
    var yr = 1.0
    for (p in s.pieces) for (i in 0..40) {
        val v = p.f(p.from + (p.to - p.from) * i / 40)
        if (v.isFinite()) yr = max(yr, abs(v))
    }
    SectionCard("Watch the series build f(x)") {
        GraphCanvas(
            rememberGraphState(start - period * 0.5, start + period * 1.5, -yr * 1.4, yr * 1.4, s.problem),
            listOf(
                PlotSeries({ x -> Fourier.evalPeriodic(s.pieces, x, s.extension) }, PlotColors.gray, 4f),
                PlotSeries({ x -> r.partialSum(x, n) }, PlotColors.blue),
            ),
            height = 300.dp
        )
        Legend(listOf(PlotColors.gray to "f(x), periodic extension", PlotColors.blue to "first $n term(s)"))
        Text("Terms: $n")
        Slider(terms, { terms = it }, valueRange = 1f..30f, steps = 28)
        Text("Near a jump the sum overshoots (Gibbs phenomenon); exactly at the jump it lands on the midpoint.")
    }
    SectionCard("Coefficient values") {
        Mono("a₀ = ${pretty(r.a0)}", bold = true)
        SimpleTable(listOf("n", "aₙ", "bₙ"), (1..8).map { k -> listOf("$k", pretty(r.an[k]), pretty(r.bn[k])) })
    }
}
