package com.shubham.engimaths.ui.problems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shubham.engimaths.math.Expr
import com.shubham.engimaths.math.Laplace
import com.shubham.engimaths.math.LaplaceProblems
import com.shubham.engimaths.math.LaplaceProblems.Solution
import com.shubham.engimaths.math.fmt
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
import com.shubham.engimaths.ui.num
import com.shubham.engimaths.ui.rememberGraphState
import kotlin.math.exp

/** Shared: show a solution's working, then its graphs. */
@Composable
fun LaplaceSolutionView(sol: Solution, fLabel: String = "f(t)", extraLabel: String = "numerical check") {
    ProblemHeader(sol.problem)
    StepsView(sol.steps, sol.answer)
    sol.f?.let { f ->
        SectionCard("Graph of $fLabel") {
            val series = mutableListOf(PlotSeries(f, PlotColors.blue))
            sol.extra?.let { series += PlotSeries(it, PlotColors.orange, 4f, dashed = true) }
            GraphCanvas(rememberGraphState(-0.5, 8.0, -3.0, 3.0, sol.problem), series)
            Legend(listOfNotNull(PlotColors.blue to fLabel, sol.extra?.let { PlotColors.orange to extraLabel }))
            if (sol.extra != null) Text("The two curves sitting on top of each other confirms the answer.")
        }
    }
    sol.bigF?.let { F ->
        SectionCard("Graph of F(s)") {
            GraphCanvas(rememberGraphState(0.0, 8.0, -1.0, 2.0, sol.problem, "F"), listOf(PlotSeries(F, PlotColors.green)))
            Text("Every Laplace transform F(s) → 0 as s → ∞.")
        }
    }
}

@Composable
private fun Row3(a: String, onA: (String) -> Unit, la: String, b: String, onB: (String) -> Unit, lb: String, c: String? = null, onC: (String) -> Unit = {}, lc: String = "") {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ExprField(a, onA, la, Modifier.weight(1f))
        ExprField(b, onB, lb, Modifier.weight(1f))
        if (c != null) ExprField(c, onC, lc, Modifier.weight(1f))
    }
}

// ------------------------------------------------------------------ L{k e^(at) tⁿ f(t)}

@Composable
fun LaplaceComboProblem(evaluate: Boolean) {
    var k by remember { mutableStateOf("1") }
    var a by remember { mutableStateOf("-2") }
    var n by remember { mutableStateOf("1") }
    var g by remember { mutableStateOf(LaplaceProblems.G.SIN) }
    var c by remember { mutableStateOf("3") }
    var p by remember { mutableStateOf("1") }
    var sol by remember { mutableStateOf<Solution?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    SectionCard(if (evaluate) "Your integral: ∫₀^∞ e^(−pt) · k·e^(at)·tⁿ·f(ct) dt" else "Your function: k · e^(at) · tⁿ · f(ct)") {
        Text("Choose f:")
        ChipRow(LaplaceProblems.G.entries.map { it.label }, g.label) { l -> g = LaplaceProblems.G.entries.first { it.label == l } }
        Row3(k, { k = it }, "k", a, { a = it }, "a (in e^(at))", n, { n = it }, "n (power of t)")
        if (g != LaplaceProblems.G.ONE) ExprField(c, { c = it }, "c (in ${g.label})")
        if (evaluate) ExprField(p, { p = it }, "p (in e^(−pt))")
        val kk = num(k); val aa = num(a); val nn = n.trim().toIntOrNull(); val cc = num(c); val pp = num(p)
        val preview = if (kk != null && aa != null && nn != null && cc != null) LaplaceProblems.timeStr(kk, aa, nn, g, cc) else "…"
        Mono("f(t) = $preview", bold = true)
        SolveButton {
            err = null; sol = null
            when {
                kk == null || aa == null || cc == null -> err = "Enter numbers for k, a and c"
                nn == null || nn !in 0..4 -> err = "n must be a whole number from 0 to 4"
                evaluate && (pp == null || pp <= aa) -> err = "p must be a number bigger than a, otherwise the integral diverges"
                else -> try { sol = LaplaceProblems.combo(kk, aa, nn, g, cc, if (evaluate) pp else null) } catch (e: Exception) { err = e.message }
            }
        }
        ErrorText(err)
    }
    sol?.let { LaplaceSolutionView(it) }
}

// ------------------------------------------------------------------ division by t

@Composable
fun DivByTProblem() {
    var type by remember { mutableStateOf(LaplaceProblems.DivT.ONE_MINUS_COS) }
    var a by remember { mutableStateOf("2") }
    var b by remember { mutableStateOf("3") }
    var evalOn by remember { mutableStateOf(false) }
    var p by remember { mutableStateOf("0") }
    var sol by remember { mutableStateOf<Solution?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    val needsB = type in listOf(LaplaceProblems.DivT.EXP_DIFF, LaplaceProblems.DivT.COS_DIFF, LaplaceProblems.DivT.EXP_SIN)

    SectionCard("Your function f(t)/t") {
        ChipRow(LaplaceProblems.DivT.entries.map { it.label }, type.label) { l -> type = LaplaceProblems.DivT.entries.first { it.label == l } }
        if (needsB) Row3(a, { a = it }, "a", b, { b = it }, "b") else ExprField(a, { a = it }, "a")
        ChipRow(listOf("Find L{f/t}", "Evaluate ∫₀^∞ e^(−pt) f/t dt"), if (evalOn) "Evaluate ∫₀^∞ e^(−pt) f/t dt" else "Find L{f/t}") { evalOn = it.startsWith("Eval") }
        if (evalOn) ExprField(p, { p = it }, "p (use 0 for ∫₀^∞ f(t)/t dt)")
        SolveButton {
            err = null; sol = null
            val aa = num(a); val bb = num(b) ?: 0.0; val pp = num(p)
            when {
                aa == null || aa <= 0 -> err = "a must be a positive number"
                needsB && (num(b) == null || bb <= 0) -> err = "b must be a positive number"
                evalOn && (pp == null || pp < 0) -> err = "p must be ≥ 0"
                else -> try { sol = LaplaceProblems.divisionByT(type, aa, bb, if (evalOn) pp else null) } catch (e: Exception) { err = e.message }
            }
        }
        ErrorText(err)
    }
    sol?.let { LaplaceSolutionView(it, "f(t)/t") }
}

// ------------------------------------------------------------------ inverse Laplace

private val inverseExamples = listOf(
    Triple("2s + 3", "(s+1)(s+2)", "0"),
    Triple("s + 2", "s^2 + 4s + 13", "0"),
    Triple("1", "s^2 (s+1)", "0"),
    Triple("5s^2 + 3s - 16", "(s-1)(s-2)(s+3)", "0"),
    Triple("s", "(s^2 + 4)^2", "0"),
    Triple("1", "s(s^2 + 1)", "2"),
)

@Composable
fun InverseLaplaceProblem() {
    var numT by remember { mutableStateOf("2s + 3") }
    var denT by remember { mutableStateOf("(s+1)(s+2)") }
    var delay by remember { mutableStateOf("0") }
    var sol by remember { mutableStateOf<Solution?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    SectionCard("Your F(s) = e^(−as) · N(s) / D(s)") {
        Text("Examples:")
        ChipRow(inverseExamples.map { "(${it.first})/(${it.second})" + if (it.third != "0") "·e^(−${it.third}s)" else "" }, null) { label ->
            val ex = inverseExamples.first { "(${it.first})/(${it.second})" + (if (it.third != "0") "·e^(−${it.third}s)" else "") == label }
            numT = ex.first; denT = ex.second; delay = ex.third
        }
        ExprField(numT, { numT = it }, "Numerator N(s)")
        ExprField(denT, { denT = it }, "Denominator D(s) — factored or expanded")
        ExprField(delay, { delay = it }, "a in e^(−as) (0 if none)")
        SolveButton {
            err = null; sol = null
            val d = num(delay)
            if (d == null || d < 0) err = "a must be a number ≥ 0"
            else try { sol = LaplaceProblems.inverse(numT, denT, d) } catch (e: Exception) { err = e.message }
        }
        ErrorText(err)
    }
    sol?.let { LaplaceSolutionView(it) }
}

// ------------------------------------------------------------------ convolution

@Composable
fun ConvolutionProblem() {
    var g by remember { mutableStateOf(LaplaceProblems.Conv.SIN) }
    var h by remember { mutableStateOf(LaplaceProblems.Conv.COS) }
    var a by remember { mutableStateOf("2") }
    var b by remember { mutableStateOf("2") }
    var sol by remember { mutableStateOf<Solution?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    SectionCard("Your F(s) = G(s) · H(s)") {
        Text("G(s):")
        ChipRow(LaplaceProblems.Conv.entries.map { it.label }, g.label) { l -> g = LaplaceProblems.Conv.entries.first { it.label == l } }
        Text("H(s) (uses b in place of a):")
        ChipRow(LaplaceProblems.Conv.entries.map { it.label.replace("a", "b") }, h.label.replace("a", "b")) { l ->
            h = LaplaceProblems.Conv.entries.first { it.label.replace("a", "b") == l }
        }
        Row3(a, { a = it }, "a", b, { b = it }, "b")
        SolveButton {
            err = null; sol = null
            val aa = num(a); val bb = num(b)
            if (aa == null || bb == null) err = "Enter numbers for a and b"
            else try { sol = LaplaceProblems.convolution(g, aa, h, bb) } catch (e: Exception) { err = e.message }
        }
        ErrorText(err)
    }
    sol?.let { LaplaceSolutionView(it, "f(t)", "∫₀ᵗ g(u)h(t−u)du, numerically") }
}

// ------------------------------------------------------------------ ODE

@Composable
fun OdeProblem() {
    var order by remember { mutableStateOf(2) }
    var a by remember { mutableStateOf("-3") }
    var b by remember { mutableStateOf("2") }
    var rhs by remember { mutableStateOf(LaplaceProblems.Rhs.EXP) }
    var k by remember { mutableStateOf("4") }
    var c by remember { mutableStateOf("3") }
    var y0 by remember { mutableStateOf("-3") }
    var y1 by remember { mutableStateOf("5") }
    var sol by remember { mutableStateOf<Solution?>(null) }
    var err by remember { mutableStateOf<String?>(null) }

    SectionCard("Your equation") {
        ChipRow(listOf("y″ + ay′ + by = r(t)", "y′ + ay = r(t)"), if (order == 2) "y″ + ay′ + by = r(t)" else "y′ + ay = r(t)") {
            order = if (it.startsWith("y″")) 2 else 1
        }
        if (order == 2) Row3(a, { a = it }, "a", b, { b = it }, "b") else ExprField(a, { a = it }, "a")
        Text("Right-hand side r(t):")
        ChipRow(LaplaceProblems.Rhs.entries.map { it.label }, rhs.label) { l -> rhs = LaplaceProblems.Rhs.entries.first { it.label == l } }
        when (rhs) {
            LaplaceProblems.Rhs.ZERO -> {}
            LaplaceProblems.Rhs.CONST, LaplaceProblems.Rhs.T -> ExprField(k, { k = it }, "k")
            else -> Row3(k, { k = it }, "k", c, { c = it }, "c")
        }
        if (order == 2) Row3(y0, { y0 = it }, "y(0)", y1, { y1 = it }, "y′(0)") else ExprField(y0, { y0 = it }, "y(0)")
        SolveButton {
            err = null; sol = null
            val aa = num(a); val bb = if (order == 2) num(b) else 0.0
            val kk = num(k) ?: 0.0; val cc = num(c) ?: 0.0
            val i0 = num(y0); val i1 = if (order == 2) num(y1) else 0.0
            if (aa == null || bb == null || i0 == null || i1 == null) err = "Fill in every number"
            else try { sol = LaplaceProblems.ode(order, aa, bb, rhs, kk, cc, i0, i1) } catch (e: Exception) { err = e.message }
        }
        ErrorText(err)
    }
    sol?.let { LaplaceSolutionView(it, "y(t)", "numerical solution (RK4)") }
}

// ------------------------------------------------------------------ numeric checker

private val examples = listOf("t sin(2t)", "e^(-t) cos(3t)", "t^2", "(1 - cos t)/t", "sin(t)/t", "e^(2t) t^3")

@Composable
fun LaplaceNumericProblem() {
    var fText by remember { mutableStateOf("t sin(2t)") }
    var sText by remember { mutableStateOf("3") }
    val f = remember(fText) { try { Expr.function(fText, "t") } catch (e: Exception) { null } }
    val fErr = remember(fText) { try { Expr.function(fText, "t"); null } catch (e: Exception) { e.message } }
    val s = num(sText)
    SectionCard("Find F(s) = L{f(t)} at a value of s") {
        ChipRow(examples, fText) { fText = it }
        ExprField(fText, { fText = it }, "f(t)")
        ErrorText(fErr)
        ExprField(sText, { sText = it }, "s =")
        if (f != null && s != null && s > 0) {
            val v = Laplace.transform(f, s)
            Mono("F(${pretty(s)}) ≈ ${fmt(v, 6)}", bold = true)
            Text("Exact form guess: ${pretty(v)}")
            Text("Put the same s into your own F(s): if both numbers match, your answer is right.")
        }
    }
    if (f != null) SectionCard("f(t)") {
        GraphCanvas(rememberGraphState(-0.5, 10.0, -3.0, 3.0, fText), listOf(PlotSeries(f, PlotColors.blue)))
    }
}

// ------------------------------------------------------------------ shifting visualiser

@Composable
fun ShiftVisualiserProblem() {
    var fText by remember { mutableStateOf("sin(t)") }
    var a by remember { mutableFloatStateOf(2f) }
    var b by remember { mutableFloatStateOf(-0.4f) }
    val f = remember(fText) { try { Expr.function(fText, "t") } catch (e: Exception) { null } }

    SectionCard("Second shifting: delay by a") {
        ExprField(fText, { fText = it }, "f(t)")
        Text("a = ${fmt(a.toDouble(), 2)}")
        Slider(a, { a = it }, valueRange = 0f..6f)
        if (f != null) {
            val aa = a.toDouble()
            GraphCanvas(
                rememberGraphState(-1.0, 12.0, -2.0, 2.0, fText),
                listOf(
                    PlotSeries(f, PlotColors.gray, 3f, dashed = true),
                    PlotSeries({ t -> if (t >= aa) f(t - aa) else 0.0 }, PlotColors.blue),
                    PlotSeries({ t -> if (t >= aa) 1.0 else 0.0 }, PlotColors.green, 3f),
                )
            )
            Legend(listOf(PlotColors.gray to "f(t)", PlotColors.blue to "f(t−a)·u(t−a)", PlotColors.green to "u(t−a)"))
            Mono("L{f(t−a) u(t−a)} = e^(−${fmt(aa, 2)}s) · F(s)", bold = true)
        }
    }
    SectionCard("First shifting: multiply by e^(bt)") {
        Text("b = ${fmt(b.toDouble(), 2)}")
        Slider(b, { b = it }, valueRange = -1.5f..1f)
        if (f != null) {
            val bb = b.toDouble()
            GraphCanvas(
                rememberGraphState(-0.5, 12.0, -3.0, 3.0, fText, "first"),
                listOf(
                    PlotSeries(f, PlotColors.gray, 3f, dashed = true),
                    PlotSeries({ t -> exp(bb * t) * f(t) }, PlotColors.pink),
                    PlotSeries({ t -> exp(bb * t) }, PlotColors.orange, 2f, dashed = true),
                )
            )
            Legend(listOf(PlotColors.gray to "f(t)", PlotColors.pink to "e^(bt) f(t)", PlotColors.orange to "envelope e^(bt)"))
            Mono("L{e^(bt) f(t)} = F(s − b)", bold = true)
        }
    }
    SectionCard("Standard transforms") {
        SimpleTable(listOf("f(t)", "F(s)", "note"), Laplace.table.map { listOf(it.time, it.transform, it.note) })
    }
}
