package com.shubham.engimaths.math

import kotlin.math.*

/**
 * Inverse Laplace transform of a proper rational function N(s)/D(s) by partial fractions.
 * Handles real and complex poles of any multiplicity (up to the degree limits of the input).
 */
object InverseLaplace {

    /** A pole and its partial-fraction coefficients A_j for 1/(s − z)^j, j = 1..m. */
    class Pole(val z: Cx, val mult: Int, val coeffs: Array<Cx>)

    class Result(
        val steps: List<Step>,
        val answer: String,
        val f: (Double) -> Double,
        val poles: List<Pole>,
    )

    fun solve(num0: DoubleArray, den0: DoubleArray, delay: Double = 0.0): Result {
        var num = Poly.trim(num0); var den = Poly.trim(den0)
        if (den.size == 1 && den[0] == 0.0) throw ParseException("Denominator is zero")
        if (Poly.deg(num) >= Poly.deg(den)) throw ParseException("Degree of numerator must be less than denominator (proper fraction). Divide first.")
        val lead = den[0]
        num = Poly.scale(num, 1 / lead); den = Poly.scale(den, 1 / lead)
        val steps = mutableListOf<Step>()
        val fText = "(${Poly.str(num)}) / (${Poly.str(den)})"

        // ---- poles
        val raw = if (den.size == 1) emptyList() else Matrices.roots(den)
        val clusters = mutableListOf<MutableList<Cx>>()
        for ((re, im) in raw) {
            val z = Cx(re, im)
            val c = clusters.firstOrNull { (it[0] - z).abs() < 1e-3 * max(1.0, z.abs()) }
            if (c != null) c += z else clusters += mutableListOf(z)
        }
        val polesAll = clusters.map { c ->
            val re = c.sumOf { it.re } / c.size; val im = c.sumOf { it.im } / c.size
            Cx(Poly.snap(re), if (abs(im) < 1e-6) 0.0 else Poly.snap(im)) to c.size
        }
        // keep upper-half-plane representative for complex pairs
        val poles = polesAll.filter { it.first.im >= 0 }.sortedWith(compareBy({ it.first.im != 0.0 }, { it.first.re }))

        steps += Step("Factorise the denominator", listOf(
            "D(s) = ${Poly.str(den)}" + if (lead != 1.0) "   (after dividing through by ${pretty(lead)})" else "",
            "D(s) = " + poles.joinToString(" ") { (z, m) -> factorStr(z) + (if (m > 1) NumberTheory.superscript(m) else "") }
        ))

        // ---- coefficients via Taylor series of N and D around each pole
        val result = poles.map { (z, m) ->
            val nT = Poly.taylorAt(num, z)
            val dT = Poly.taylorAt(den, z)
            // D(z + h) = h^m · (dT[m] + dT[m+1] h + ...)
            val q = (m until dT.size).map { dT[it] }
            val g = seriesDivide(nT.toList(), q, m)
            // A_j = g_{m-j}
            Pole(z, m, Array(m) { j -> g[m - 1 - j].let { Cx(Poly.snap(it.re), Poly.snap(it.im)) } })
        }

        // ---- partial fraction form
        val pfForm = mutableListOf<String>()
        var letter = 'A'
        for (p in result) {
            if (p.z.im == 0.0) for (j in 1..p.mult) pfForm += "${letter++}/${factorStr(p.z)}${if (j > 1) NumberTheory.superscript(j) else ""}"
            else {
                val q = quadStr(p.z)
                for (j in 1..p.mult) { pfForm += "(${letter}s + ${letter + 1})/($q)${if (j > 1) NumberTheory.superscript(j) else ""}"; letter += 2 }
            }
        }
        steps += Step("Write the partial fraction form", listOf("F(s) = $fText", "     = " + pfForm.joinToString(" + ")))

        // ---- values of constants
        val constLines = mutableListOf<String>()
        val pfValues = mutableListOf<String>()
        letter = 'A'
        for (p in result) {
            if (p.z.im == 0.0) {
                val r = p.z.re
                for (j in 1..p.mult) {
                    val a = p.coeffs[j - 1].re
                    val how = if (p.mult == 1) "cover up ${factorStr(p.z)} and put s = ${pretty(r)}"
                              else if (j == p.mult) "multiply by ${factorStr(p.z)}${NumberTheory.superscript(p.mult)} and put s = ${pretty(r)}"
                              else "compare coefficients (or differentiate) at s = ${pretty(r)}"
                    constLines += "${letter} = ${pretty(a)}     ← $how"
                    if (a != 0.0) pfValues += frac(a, factorStr(p.z) + if (j > 1) NumberTheory.superscript(j) else "")
                    letter++
                }
            } else {
                // pair term for power j: (B s + C)/(quad)^j only exact for j = 1; show j = 1 form
                for (j in 1..p.mult) {
                    val A = p.coeffs[j - 1]
                    if (j == 1 && p.mult == 1) {
                        val B = 2 * A.re
                        val C = -2 * (A * p.z.conj()).re
                        constLines += "${letter} = ${pretty(B)},  ${letter + 1} = ${pretty(C)}     ← compare coefficients"
                        pfValues += "(${Poly.str(doubleArrayOf(B, C))})/(${quadStr(p.z)})"
                    } else if (j == 2) {
                        constLines += "Repeated quadratic factor: use L⁻¹{s/(s²+a²)²} = t sin at/(2a), L⁻¹{1/(s²+a²)²} = (sin at − at cos at)/(2a³) — or convolution."
                    }
                    letter += 2
                }
            }
        }
        steps += Step("Find the constants", constLines + if (pfValues.isNotEmpty() && result.none { it.z.im != 0.0 && it.mult > 1 }) listOf("F(s) = " + joinSigned(pfValues)) else emptyList())

        // ---- inverse of each term
        val invLines = mutableListOf<String>()
        val answerTerms = mutableListOf<String>()
        for (p in result) {
            val r = p.z.re; val w = p.z.im
            if (w == 0.0) {
                for (j in 1..p.mult) {
                    val a = p.coeffs[j - 1].re
                    if (a == 0.0) continue
                    val tp = if (j == 1) "" else if (j == 2) "t" else "t${NumberTheory.superscript(j - 1)}"
                    val fact = (1 until j).fold(1L) { acc, k -> acc * k }
                    val c = a / fact
                    val basis = tp + expStr(r)
                    val rule = when {
                        j == 1 && r == 0.0 -> "L⁻¹{1/s} = 1"
                        j == 1 -> "L⁻¹{1/(s − a)} = e^(at)"
                        r == 0.0 -> "L⁻¹{1/sⁿ} = tⁿ⁻¹/(n−1)!"
                        else -> "L⁻¹{1/(s − a)ⁿ} = tⁿ⁻¹e^(at)/(n−1)!  (first shifting)"
                    }
                    val term = joinTerms(listOf(c to basis))
                    invLines += "L⁻¹{${frac(a, factorStr(p.z) + if (j > 1) NumberTheory.superscript(j) else "")}} = $term     [$rule]"
                    answerTerms += term
                }
            } else {
                // pair contribution for power j: 2 t^{j-1}/(j-1)! e^{rt} (Re A cos wt − Im A sin wt)
                for (j in 1..p.mult) {
                    val A = p.coeffs[j - 1]
                    val fact = (1 until j).fold(1L) { acc, k -> acc * k }
                    val cc = 2 * A.re / fact; val ss = -2 * A.im / fact
                    val tp = if (j == 1) "" else if (j == 2) "t" else "t${NumberTheory.superscript(j - 1)}"
                    val e = expStr(r)
                    val pre = listOf(tp, e).filter { it.isNotEmpty() }.joinToString("")
                    val inner = joinTerms(listOf(Poly.snap(cc) to "cos ${argStr(w)}", Poly.snap(ss) to "sin ${argStr(w)}"))
                    if (inner == "0") continue
                    val term = if (pre.isEmpty()) inner else if (inner.contains(" + ") || inner.contains(" − ")) "$pre($inner)" else {
                        // single term: put coefficient in front
                        val single = if (cc != 0.0) Poly.snap(cc) to "cos ${argStr(w)}" else Poly.snap(ss) to "sin ${argStr(w)}"
                        joinTerms(listOf(single.first to (pre + " " + single.second)))
                    }
                    val rule = if (r == 0.0) "L⁻¹{s/(s²+b²)} = cos bt,  L⁻¹{b/(s²+b²)} = sin bt"
                               else "L⁻¹{(s−a)/((s−a)²+b²)} = e^(at)cos bt,  L⁻¹{b/((s−a)²+b²)} = e^(at)sin bt"
                    invLines += "Quadratic factor ${quadStr(p.z)} = ${if (r == 0.0) "s²" else "(s ${if (r > 0) "−" else "+"} ${pretty(abs(r))})²"} + ${pretty(w * w)}  →  $term     [$rule${if (j > 1) "; repeated factor → multiplied by t" else ""}]"
                    answerTerms += term
                }
            }
        }
        steps += Step("Take the inverse transform term by term", invLines)

        var answer = joinSigned(answerTerms).ifEmpty { "0" }
        val base: (Double) -> Double = { t ->
            var sum = 0.0
            for (p in result) {
                val r = p.z.re; val w = p.z.im
                for (j in 1..p.mult) {
                    val A = p.coeffs[j - 1]
                    val fact = (1 until j).fold(1.0) { acc, k -> acc * k }
                    val tp = t.pow(j - 1) / fact
                    sum += if (w == 0.0) A.re * tp * exp(r * t)
                           else 2 * tp * exp(r * t) * (A.re * cos(w * t) - A.im * sin(w * t))
                }
            }
            sum
        }
        val f: (Double) -> Double
        if (delay > 0) {
            val g = answer
            answer = "[${g.replace("t", "(t − ${pretty(delay)})")}] · u(t − ${pretty(delay)})"
            steps += Step("Second shifting theorem (factor e^(−${pretty(delay)}s))", listOf(
                "L⁻¹{e^(−as) F(s)} = f(t − a) u(t − a)",
                "f(t) = $g",
                "Answer = $answer"
            ))
            f = { t -> if (t >= delay) base(t - delay) else 0.0 }
        } else f = { t -> if (t >= 0) base(t) else 0.0 }

        steps += Step("Answer", listOf("f(t) = $answer"))
        return Result(steps, answer, f, result)
    }

    /** Divide power series a/b (lowest first), returning first `count` coefficients. */
    private fun seriesDivide(a: List<Cx>, b: List<Cx>, count: Int): List<Cx> {
        val out = mutableListOf<Cx>()
        for (k in 0 until count) {
            var s = if (k < a.size) a[k] else Cx.ZERO
            for (j in 0 until k) if (k - j < b.size) s = s - out[j] * b[k - j]
            out += s / b[0]
        }
        return out
    }

    /** a/den with a proper sign and bracketed fractional coefficient. */
    private fun frac(a: Double, den: String): String {
        val mag = pretty(abs(a)).let { if (it.contains('/')) "($it)" else it }
        return (if (a < 0) "−" else "") + "$mag/$den"
    }

    private fun joinSigned(parts: List<String>): String =
        parts.filter { it.isNotEmpty() }.joinToString(" + ").replace("+ −", "− ")

    private fun factorStr(z: Cx): String = if (z.im == 0.0) linFactor(z.re) else "(${quadStr(z)})"

    /** (s − a)² + b² expanded: s² − 2a s + (a² + b²). */
    fun quadStr(z: Cx): String = Poly.str(doubleArrayOf(1.0, -2 * z.re, z.re * z.re + z.im * z.im))
}
