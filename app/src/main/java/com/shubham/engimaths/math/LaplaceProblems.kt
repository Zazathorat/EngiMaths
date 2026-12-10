package com.shubham.engimaths.math

import kotlin.math.*

/** Worked-solution generators for each Laplace problem type. */
object LaplaceProblems {

    class Solution(
        val problem: String,
        val steps: List<Step>,
        val answer: String,
        val f: ((Double) -> Double)? = null,     // time-domain function, for plotting
        val bigF: ((Double) -> Double)? = null,  // F(s), for plotting
        val extra: ((Double) -> Double)? = null, // e.g. numerical check curve
    )

    // ------------------------------------------------------------------ 1. L{k e^(bt) tⁿ g(ct)}

    enum class G(val label: String) { ONE("1"), SIN("sin ct"), COS("cos ct"), SINH("sinh ct"), COSH("cosh ct") }

    private fun gStr(g: G, c: Double): String = when (g) {
        G.ONE -> ""
        G.SIN -> "sin ${argStr(c)}"
        G.COS -> "cos ${argStr(c)}"
        G.SINH -> "sinh ${argStr(c)}"
        G.COSH -> "cosh ${argStr(c)}"
    }

    private fun gFun(g: G, c: Double): (Double) -> Double = when (g) {
        G.ONE -> { _ -> 1.0 }
        G.SIN -> { t -> sin(c * t) }
        G.COS -> { t -> cos(c * t) }
        G.SINH -> { t -> sinh(c * t) }
        G.COSH -> { t -> cosh(c * t) }
    }

    fun tPow(n: Int) = when (n) { 0 -> ""; 1 -> "t"; else -> "t" + NumberTheory.superscript(n) }

    fun timeStr(k: Double, b: Double, n: Int, g: G, c: Double): String {
        val body = listOf(tPow(n), expStr(b), gStr(g, c)).filter { it.isNotEmpty() }.joinToString(" ")
        return if (body.isEmpty()) pretty(k) else joinTerms(listOf(k to body))
    }

    /** Replace the variable s by "(s − b)" in a display string. */
    private fun shiftText(text: String, b: Double): String {
        if (b == 0.0) return text
        val sub = if (b > 0) "(s − ${pretty(b)})" else "(s + ${pretty(-b)})"
        return text.replace("s", sub)
    }

    private fun ratStr(num: DoubleArray, den: String): String {
        val n = Poly.str(num)
        val nWrapped = if (Poly.deg(num) >= 1 && (n.contains(" + ") || n.contains(" − "))) "($n)" else n
        return "$nWrapped/$den"
    }

    fun combo(k: Double, b: Double, n: Int, g: G, c: Double, evalAt: Double? = null): Solution {
        val steps = mutableListOf<Step>()
        val ft = timeStr(k, b, n, g, c)

        // base transform
        val c2 = c * c
        val (n0, q) = when (g) {
            G.ONE -> doubleArrayOf(1.0) to doubleArrayOf(1.0, 0.0)
            G.SIN -> doubleArrayOf(c) to doubleArrayOf(1.0, 0.0, c2)
            G.COS -> doubleArrayOf(1.0, 0.0) to doubleArrayOf(1.0, 0.0, c2)
            G.SINH -> doubleArrayOf(c) to doubleArrayOf(1.0, 0.0, -c2)
            G.COSH -> doubleArrayOf(1.0, 0.0) to doubleArrayOf(1.0, 0.0, -c2)
        }
        val qs = Poly.str(q)
        val qWrap = if (Poly.deg(q) == 1) qs else "($qs)"
        val baseName = if (g == G.ONE) "1" else gStr(g, c)
        val rule = when (g) {
            G.ONE -> "L{1} = 1/s"
            G.SIN -> "L{sin at} = a/(s² + a²)"
            G.COS -> "L{cos at} = s/(s² + a²)"
            G.SINH -> "L{sinh at} = a/(s² − a²)"
            G.COSH -> "L{cosh at} = s/(s² − a²)"
        }
        steps += Step("Start with the standard transform", listOf(rule, "L{$baseName} = ${ratStr(n0, qWrap)}"))

        // multiplication by t^n
        var num = n0; var m = 1
        if (n > 0) {
            val lines = mutableListOf("L{tⁿ f(t)} = (−1)ⁿ dⁿ/dsⁿ F(s),  here n = $n")
            val dq = Poly.derivative(q)
            for (i in 1..n) {
                // d/ds [num / q^m] = (num' q − m num q') / q^(m+1)
                val newNum = Poly.sub(Poly.mul(Poly.derivative(num), q), Poly.scale(Poly.mul(num, dq), m.toDouble()))
                lines += "d/ds [ ${ratStr(num, qWrap + if (m > 1) NumberTheory.superscript(m) else "")} ]" +
                    " = [(${Poly.str(Poly.derivative(num))})·$qWrap − $m·(${Poly.str(num)})·(${Poly.str(dq)})] / $qWrap${NumberTheory.superscript(m + 1)}" +
                    " = ${ratStr(newNum, qWrap + NumberTheory.superscript(m + 1))}"
                num = newNum; m++
            }
            if (n % 2 == 1) { num = Poly.scale(num, -1.0); lines += "Multiply by (−1)${NumberTheory.superscript(n)} = −1" }
            lines += "L{${tPow(n)} $baseName}".replace("  ", " ") + " = ${ratStr(num, qWrap + if (m > 1) NumberTheory.superscript(m) else "")}"
            steps += Step("Multiplication by ${tPow(n)}", lines)
        }
        val denPow = qWrap + if (m > 1) NumberTheory.superscript(m) else ""

        // first shifting
        var finalNum = num
        var finalDen = Poly.pow(q, m)
        var compact = ratStr(num, denPow)
        if (b != 0.0) {
            finalNum = Poly.shift(num, b)
            finalDen = Poly.shift(finalDen, b)
            val shifted = shiftText(ratStr(num, denPow), b)
            steps += Step("First shifting theorem (multiply by ${expStr(b)})", listOf(
                "L{e^(at) f(t)} = F(s − a),  here a = ${pretty(b)}  ⇒  replace s by ${if (b > 0) "s − ${pretty(b)}" else "s + ${pretty(-b)}"}",
                "= $shifted",
                "Expanded: ${ratStr(finalNum, "(" + Poly.str(Poly.shift(q, b)) + ")" + if (m > 1) NumberTheory.superscript(m) else "")}"
            ))
            compact = shifted
        }

        if (k != 1.0) {
            finalNum = Poly.scale(finalNum, k)
            steps += Step("Multiply by the constant ${pretty(k)} (linearity)", listOf("F(s) = ${pretty(k)} × $compact"))
            compact = "${pretty(k)}·$compact"
        }
        val expanded = ratStr(finalNum, "(" + Poly.str(Poly.shift(q, b)) + ")" + if (m > 1) NumberTheory.superscript(m) else "")
        val answer = "L{$ft} = $compact" + if (expanded != compact) "\n       = $expanded" else ""
        val fn = finalNum; val fd = finalDen
        val bigF: (Double) -> Double = { s -> Poly.eval(fn, s) / Poly.eval(fd, s) }
        val gf = gFun(g, c)
        val f: (Double) -> Double = { t -> if (t < 0) 0.0 else k * exp(b * t) * t.pow(n) * gf(t) }

        if (evalAt != null) {
            val v = bigF(evalAt)
            val integrand = if (evalAt == 0.0) ft else "${expStr(-evalAt)}·$ft"
            steps += Step("Evaluate the integral", listOf(
                "∫₀^∞ e^(−st) f(t) dt = F(s), so put s = ${pretty(evalAt)}:",
                "∫₀^∞ $integrand dt = F(${pretty(evalAt)}) = $expanded  at s = ${pretty(evalAt)}",
                "= ${pretty(v)}   (≈ ${fmt(v, 6)})",
                "Numerical check: ${fmt(Laplace.transform(f, max(evalAt, 1e-9)), 6)}"
            ))
            return Solution("Evaluate ∫₀^∞ $integrand dt", steps, "= ${pretty(v)}", f, bigF)
        }
        steps += Step("Answer", listOf(answer, "Check at s = 3: formula ${fmt(bigF(max(3.0, b + 1)), 6)}, numerical ${fmt(Laplace.transform(f, max(3.0, b + 1)), 6)}"))
        return Solution("Find L{$ft}", steps, answer, f, bigF)
    }

    // ------------------------------------------------------------------ 2. Division by t

    enum class DivT(val label: String) {
        SIN("sin(at)/t"), ONE_MINUS_COS("(1 − cos at)/t"), EXP_DIFF("(e^(−at) − e^(−bt))/t"),
        COS_DIFF("(cos at − cos bt)/t"), EXP_SIN("e^(−at) sin(bt)/t"), SINH("sinh(at)/t"),
    }

    fun divisionByT(type: DivT, a: Double, b: Double, evalAt: Double?): Solution {
        val A = pretty(a); val B = pretty(b)
        val a2 = pretty(a * a); val b2 = pretty(b * b)
        val sA = if (a == 1.0) "" else A
        val sB = if (b == 1.0) "" else B
        val (fName, fT, steps, value) = when (type) {
            DivT.SIN -> Quad(
                "sin ${argStr(a)}/t", { t: Double -> sin(a * t) },
                listOf(
                    "L{sin ${argStr(a)}} = $A/(s² + $a2)",
                    "L{f(t)/t} = ∫ₛ^∞ F(s) ds = ∫ₛ^∞ $A/(s² + $a2) ds",
                    "= [tan⁻¹(s/$A)]ₛ^∞ = π/2 − tan⁻¹(s/$A)",
                    "= cot⁻¹(s/$A)  (= tan⁻¹($A/s))",
                ), { s: Double -> atan2(a, s) }
            )
            DivT.ONE_MINUS_COS -> Quad(
                "(1 − cos ${argStr(a)})/t", { t: Double -> 1 - cos(a * t) },
                listOf(
                    "L{1 − cos ${argStr(a)}} = 1/s − s/(s² + $a2)",
                    "∫ₛ^∞ [1/s − s/(s² + $a2)] ds = [log s − ½ log(s² + $a2)]ₛ^∞",
                    "= [½ log(s²/(s² + $a2))]ₛ^∞ = 0 − ½ log(s²/(s² + $a2))",
                    "= ½ log((s² + $a2)/s²)",
                ), { s: Double -> 0.5 * ln((s * s + a * a) / (s * s)) }
            )
            DivT.EXP_DIFF -> Quad(
                "(e^(−${sA}t) − e^(−${sB}t))/t", { t: Double -> exp(-a * t) - exp(-b * t) },
                listOf(
                    "L{e^(−${sA}t) − e^(−${sB}t)} = 1/(s + $A) − 1/(s + $B)",
                    "∫ₛ^∞ [1/(s + $A) − 1/(s + $B)] ds = [log((s + $A)/(s + $B))]ₛ^∞",
                    "= 0 − log((s + $A)/(s + $B))",
                    "= log((s + $B)/(s + $A))",
                ), { s: Double -> ln((s + b) / (s + a)) }
            )
            DivT.COS_DIFF -> Quad(
                "(cos ${argStr(a)} − cos ${argStr(b)})/t", { t: Double -> cos(a * t) - cos(b * t) },
                listOf(
                    "L{cos ${argStr(a)} − cos ${argStr(b)}} = s/(s² + $a2) − s/(s² + $b2)",
                    "∫ₛ^∞ [...] ds = [½ log((s² + $a2)/(s² + $b2))]ₛ^∞",
                    "= ½ log((s² + $b2)/(s² + $a2))",
                ), { s: Double -> 0.5 * ln((s * s + b * b) / (s * s + a * a)) }
            )
            DivT.EXP_SIN -> Quad(
                "${expStr(-a)} sin ${argStr(b)}/t", { t: Double -> exp(-a * t) * sin(b * t) },
                listOf(
                    "L{sin ${argStr(b)}/t} = cot⁻¹(s/$B)   (division by t on sin)",
                    "First shifting: replace s by s + $A",
                    "L{${expStr(-a)} sin ${argStr(b)}/t} = cot⁻¹((s + $A)/$B) = tan⁻¹($B/(s + $A))",
                ), { s: Double -> atan2(b, s + a) }
            )
            DivT.SINH -> Quad(
                "sinh ${argStr(a)}/t", { t: Double -> sinh(a * t) },
                listOf(
                    "L{sinh ${argStr(a)}} = $A/(s² − $a2) = ½[1/(s − $A) − 1/(s + $A)]",
                    "∫ₛ^∞ ... ds = [½ log((s − $A)/(s + $A))]ₛ^∞",
                    "= ½ log((s + $A)/(s − $A))",
                ), { s: Double -> 0.5 * ln((s + a) / (s - a)) }
            )
        }
        val ff: (Double) -> Double = { t -> if (t <= 0) Double.NaN else fT(t) / t }
        val all = mutableListOf(
            Step("Rule", listOf("L{f(t)/t} = ∫ₛ^∞ F(s) ds   (provided lim f(t)/t exists as t → 0)")),
            Step("Work it out", steps),
        )
        val answer = "L{$fName} = " + steps.last().removePrefix("= ")
        if (evalAt != null) {
            val v = value(evalAt)
            all += Step("Evaluate the integral", listOf(
                "∫₀^∞ e^(−st) f(t)/t dt = F(s); put s = ${pretty(evalAt)}",
                "= ${pretty(v)}  (≈ ${fmt(v, 6)})",
                if (evalAt == 0.0) "(s = 0 gives ∫₀^∞ f(t)/t dt directly)" else "Numerical check: ${fmt(Laplace.transform(ff, evalAt), 6)}",
            ))
            return Solution("Evaluate ∫₀^∞ e^(−${pretty(evalAt)}t) $fName dt", all, "= ${pretty(v)}", ff, value)
        }
        all += Step("Answer", listOf(answer, "Check at s = 2: formula ${fmt(value(2.0 + abs(a)), 6)}, numerical ${fmt(Laplace.transform(ff, 2.0 + abs(a)), 6)}"))
        return Solution("Find L{$fName}", all, answer, ff, value)
    }

    private data class Quad(val a: String, val b: (Double) -> Double, val c: List<String>, val d: (Double) -> Double)

    // ------------------------------------------------------------------ 3. Inverse Laplace

    fun inverse(numText: String, denText: String, delay: Double): Solution {
        val num = Poly.parse(numText); val den = Poly.parse(denText)
        val r = InverseLaplace.solve(num, den, delay)
        val prob = "Find L⁻¹{" + (if (delay > 0) "e^(−${pretty(delay)}s)·" else "") + "(${Poly.str(num)}) / (${Poly.str(den)})}"
        val bigF: (Double) -> Double = { s -> exp(-delay * s) * Poly.eval(num, s) / Poly.eval(den, s) }
        return Solution(prob, r.steps, "f(t) = ${r.answer}", r.f, bigF)
    }

    // ------------------------------------------------------------------ 4. Convolution

    enum class Conv(val label: String) { EXP("1/(s − a)"), S("1/s"), S2("1/s²"), SIN("1/(s² + a²)"), COS("s/(s² + a²)") }

    private fun convPoly(c: Conv, a: Double): Pair<DoubleArray, DoubleArray> = when (c) {
        Conv.EXP -> doubleArrayOf(1.0) to doubleArrayOf(1.0, -a)
        Conv.S -> doubleArrayOf(1.0) to doubleArrayOf(1.0, 0.0)
        Conv.S2 -> doubleArrayOf(1.0) to doubleArrayOf(1.0, 0.0, 0.0)
        Conv.SIN -> doubleArrayOf(1.0) to doubleArrayOf(1.0, 0.0, a * a)
        Conv.COS -> doubleArrayOf(1.0, 0.0) to doubleArrayOf(1.0, 0.0, a * a)
    }

    private fun convTime(c: Conv, a: Double): Pair<String, (Double) -> Double> = when (c) {
        Conv.EXP -> expStr(a).ifEmpty { "1" } to { t -> exp(a * t) }
        Conv.S -> "1" to { _ -> 1.0 }
        Conv.S2 -> "t" to { t -> t }
        Conv.SIN -> joinTerms(listOf(1 / a to "sin ${argStr(a)}")) to { t -> sin(a * t) / a }
        Conv.COS -> "cos ${argStr(a)}" to { t -> cos(a * t) }
    }

    fun convolution(g: Conv, a: Double, h: Conv, b: Double): Solution {
        val (gn, gd) = convPoly(g, a); val (hn, hd) = convPoly(h, b)
        val (gs, gfn) = convTime(g, a); val (hs, hfn) = convTime(h, b)
        if ((g == Conv.SIN && a == 0.0) || (h == Conv.SIN && b == 0.0)) throw ParseException("a must not be 0 for 1/(s² + a²)")
        val num = Poly.mul(gn, hn); val den = Poly.mul(gd, hd)
        val gS = "(${Poly.str(gn)})/(${Poly.str(gd)})"; val hS = "(${Poly.str(hn)})/(${Poly.str(hd)})"
        val steps = mutableListOf(
            Step("Split F(s) into a product", listOf("F(s) = G(s)·H(s) with G(s) = $gS, H(s) = $hS")),
            Step("Invert each factor", listOf("g(t) = L⁻¹{G} = $gs", "h(t) = L⁻¹{H} = $hs")),
            Step("Convolution theorem", listOf(
                "L⁻¹{G(s)H(s)} = ∫₀ᵗ g(u) h(t − u) du",
                "= ∫₀ᵗ [${gs.replace("t", "u")}]·[${hs.replace("t", "(t − u)")}] du",
                "Use product-to-sum formulas (2 sin A cos B = sin(A+B) + sin(A−B), etc.) or combine exponentials, then integrate from 0 to t.",
            )),
        )
        val inv = InverseLaplace.solve(num, den)
        steps += Step("Result of the integral", listOf("f(t) = ${inv.answer}", "(Cross-checked by partial fractions; the dotted curve on the graph is the integral computed numerically.)"))
        // numerical convolution for the graph
        val table = DoubleArray(201) { i ->
            val t = i * 0.05
            if (t == 0.0) 0.0 else simpson({ u -> gfn(u) * hfn(t - u) }, 0.0, t, 200)
        }
        val numeric: (Double) -> Double = { t ->
            if (t < 0 || t > 10) Double.NaN else {
                val p = t / 0.05; val i = p.toInt().coerceIn(0, 199); val fr = p - i
                table[i] * (1 - fr) + table[i + 1] * fr
            }
        }
        return Solution("Find L⁻¹{$gS · $hS} by convolution", steps, "f(t) = ${inv.answer}", inv.f, null, numeric)
    }

    // ------------------------------------------------------------------ 5. ODEs

    enum class Rhs(val label: String) { ZERO("0"), CONST("k"), EXP("k e^(ct)"), SIN("k sin ct"), COS("k cos ct"), T("k t") }

    fun ode(order: Int, a: Double, b: Double, rhs: Rhs, k: Double, c: Double, y0: Double, y1: Double): Solution {
        val steps = mutableListOf<Step>()
        val (rn, rd, rStr, rTime) = when (rhs) {
            Rhs.ZERO -> R(doubleArrayOf(0.0), doubleArrayOf(1.0), "0", { _: Double -> 0.0 })
            Rhs.CONST -> R(doubleArrayOf(k), doubleArrayOf(1.0, 0.0), pretty(k), { _: Double -> k })
            Rhs.EXP -> R(doubleArrayOf(k), doubleArrayOf(1.0, -c), joinTerms(listOf(k to expStr(c).ifEmpty { "1" })), { t: Double -> k * exp(c * t) })
            Rhs.SIN -> R(doubleArrayOf(k * c), doubleArrayOf(1.0, 0.0, c * c), joinTerms(listOf(k to "sin ${argStr(c)}")), { t: Double -> k * sin(c * t) })
            Rhs.COS -> R(doubleArrayOf(k, 0.0), doubleArrayOf(1.0, 0.0, c * c), joinTerms(listOf(k to "cos ${argStr(c)}")), { t: Double -> k * cos(c * t) })
            Rhs.T -> R(doubleArrayOf(k), doubleArrayOf(1.0, 0.0, 0.0), joinTerms(listOf(k to "t")), { t: Double -> k * t })
        }
        val rS = if (rhs == Rhs.ZERO) "0" else "${ratStr(rn, "(" + Poly.str(rd) + ")")}"
        val lhs: String; val charPoly: DoubleArray; val icPoly: DoubleArray
        if (order == 2) {
            lhs = joinTerms(listOf(1.0 to "y″", a to "y′", b to "y"))
            charPoly = doubleArrayOf(1.0, a, b)
            icPoly = doubleArrayOf(y0, a * y0 + y1) // (s + a) y0 + y1
            steps += Step("Problem", listOf("$lhs = $rStr,   y(0) = ${pretty(y0)}, y′(0) = ${pretty(y1)}"))
            steps += Step("Take Laplace of both sides (let L{y} = Y)", listOf(
                "L{y″} = s²Y − s y(0) − y′(0) = " + joinTerms(listOf(1.0 to "s²Y", -y0 to "s", -y1 to "")),
                "L{y′} = sY − y(0) = " + joinTerms(listOf(1.0 to "sY", -y0 to "")),
                "L{$rStr} = $rS",
                "(${Poly.str(charPoly)})Y − (${Poly.str(icPoly)}) = $rS",
            ))
        } else {
            lhs = joinTerms(listOf(1.0 to "y′", a to "y"))
            charPoly = doubleArrayOf(1.0, a)
            icPoly = doubleArrayOf(y0)
            steps += Step("Problem", listOf("$lhs = $rStr,   y(0) = ${pretty(y0)}"))
            steps += Step("Take Laplace of both sides (let L{y} = Y)", listOf(
                "L{y′} = sY − y(0) = " + joinTerms(listOf(1.0 to "sY", -y0 to "")),
                "L{$rStr} = $rS",
                "(${Poly.str(charPoly)})Y − (${pretty(y0)}) = $rS",
            ))
        }
        // Y = (rn + icPoly·rd) / (charPoly·rd)
        val num = Poly.add(rn, Poly.mul(icPoly, rd))
        val den = Poly.mul(charPoly, rd)
        steps += Step("Solve for Y(s)", listOf(
            "Y = [$rS + (${Poly.str(icPoly)})] / (${Poly.str(charPoly)})",
            "Y = (${Poly.str(num)}) / [(${Poly.str(charPoly)})" + (if (rhs != Rhs.ZERO) "(${Poly.str(rd)})" else "") + "]",
        ))
        val inv = InverseLaplace.solve(num, den)
        inv.steps.forEach { st -> steps += Step("Inverse: " + st.title.replaceFirstChar { it.lowercase() }, st.lines.map { it.replace("f(t)", "y(t)") }) }
        // RK4 for verification
        val h = 0.01
        val ys = DoubleArray(1001); val dys = DoubleArray(1001)
        ys[0] = y0; dys[0] = if (order == 2) y1 else 0.0
        for (i in 0 until 1000) {
            val t = i * h
            if (order == 2) {
                fun acc(tt: Double, y: Double, v: Double) = rTime(tt) - a * v - b * y
                val k1y = dys[i]; val k1v = acc(t, ys[i], dys[i])
                val k2y = dys[i] + h / 2 * k1v; val k2v = acc(t + h / 2, ys[i] + h / 2 * k1y, dys[i] + h / 2 * k1v)
                val k3y = dys[i] + h / 2 * k2v; val k3v = acc(t + h / 2, ys[i] + h / 2 * k2y, dys[i] + h / 2 * k2v)
                val k4y = dys[i] + h * k3v; val k4v = acc(t + h, ys[i] + h * k3y, dys[i] + h * k3v)
                ys[i + 1] = ys[i] + h / 6 * (k1y + 2 * k2y + 2 * k3y + k4y)
                dys[i + 1] = dys[i] + h / 6 * (k1v + 2 * k2v + 2 * k3v + k4v)
            } else {
                fun d(tt: Double, y: Double) = rTime(tt) - a * y
                val k1 = d(t, ys[i]); val k2 = d(t + h / 2, ys[i] + h / 2 * k1)
                val k3 = d(t + h / 2, ys[i] + h / 2 * k2); val k4 = d(t + h, ys[i] + h * k3)
                ys[i + 1] = ys[i] + h / 6 * (k1 + 2 * k2 + 2 * k3 + k4)
            }
        }
        val numeric: (Double) -> Double = { t ->
            if (t < 0 || t > 10) Double.NaN else {
                val p = t / h; val i = p.toInt().coerceIn(0, 999); val fr = p - i
                ys[i] * (1 - fr) + ys[i + 1] * fr
            }
        }
        val check = abs(inv.f(1.0) - numeric(1.0))
        steps += Step("Check", listOf("At t = 1: formula gives ${fmt(inv.f(1.0), 5)}, numerical (RK4) gives ${fmt(numeric(1.0), 5)}" + if (check < 1e-3) "  ✓" else "  ✗"))
        return Solution("Solve $lhs = $rStr", steps, "y(t) = ${inv.answer}", inv.f, null, numeric)
    }

    private data class R(val n: DoubleArray, val d: DoubleArray, val s: String, val f: (Double) -> Double)
}
