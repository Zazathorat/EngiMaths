package com.shubham.engimaths.math

import kotlin.math.*

/** Composite Simpson's rule. n is rounded up to even. */
fun simpson(f: (Double) -> Double, a: Double, b: Double, n: Int = 2000): Double {
    val m = if (n % 2 == 0) n else n + 1
    val h = (b - a) / m
    // nudge endpoints so removable singularities like sin(t)/t at 0 still work
    fun safe(x: Double, dir: Double): Double { val v = f(x); return if (v.isFinite()) v else f(x + dir * h * 1e-6) }
    var sum = safe(a, 1.0) + safe(b, -1.0)
    for (k in 1 until m) {
        val x = a + k * h
        sum += (if (k % 2 == 1) 4 else 2) * f(x)
    }
    return sum * h / 3
}

// ---------------------------------------------------------------- Laplace

object Laplace {
    /**
     * Numerical Laplace transform F(s) = ∫₀^∞ e^(-st) f(t) dt, truncated where e^(-st) is negligible.
     * Only meaningful for s greater than the growth rate of f.
     */
    fun transform(f: (Double) -> Double, s: Double): Double {
        if (s <= 0) return Double.NaN
        val tMax = min(45.0 / s, 400.0)
        val v = simpson({ t -> exp(-s * t) * f(t) }, 0.0, tMax, 6000)
        return if (v.isFinite()) v else Double.NaN
    }

    data class TableEntry(val time: String, val transform: String, val note: String = "")

    val table = listOf(
        TableEntry("1", "1/s", "s > 0"),
        TableEntry("tⁿ", "n! / sⁿ⁺¹", "n = 0,1,2…"),
        TableEntry("tⁿ (any n > -1)", "Γ(n+1) / sⁿ⁺¹"),
        TableEntry("e^(at)", "1/(s − a)", "s > a"),
        TableEntry("sin(at)", "a/(s² + a²)"),
        TableEntry("cos(at)", "s/(s² + a²)"),
        TableEntry("sinh(at)", "a/(s² − a²)", "s > |a|"),
        TableEntry("cosh(at)", "s/(s² − a²)", "s > |a|"),
        TableEntry("u(t − a)", "e^(−as)/s"),
        TableEntry("δ(t − a)", "e^(−as)"),
        TableEntry("t sin(at)", "2as/(s² + a²)²"),
        TableEntry("t cos(at)", "(s² − a²)/(s² + a²)²"),
    )

    data class Property(val name: String, val rule: String, val tip: String)

    val properties = listOf(
        Property("Linearity", "L{a f + b g} = a F(s) + b G(s)", "Split the function into standard pieces."),
        Property("First shifting", "L{e^(at) f(t)} = F(s − a)", "Find F(s) first, then replace s by s − a."),
        Property("Second shifting", "L{f(t − a) u(t − a)} = e^(−as) F(s)", "Delay by a in time ⇒ multiply by e^(−as)."),
        Property("Change of scale", "L{f(at)} = (1/a) F(s/a)", ""),
        Property("Multiplication by t", "L{tⁿ f(t)} = (−1)ⁿ dⁿF/dsⁿ", "Differentiate F(s) n times."),
        Property("Division by t", "L{f(t)/t} = ∫ₛ^∞ F(s) ds", "Integrate F from s to ∞."),
        Property("Derivative", "L{f′(t)} = sF(s) − f(0)", "L{f″} = s²F − s f(0) − f′(0)"),
        Property("Integral", "L{∫₀ᵗ f(u) du} = F(s)/s", ""),
        Property("Evaluating integrals", "∫₀^∞ e^(−st) f(t) dt = F(s)", "Put the given s value straight into F(s)."),
    )
}

// ---------------------------------------------------------------- Fourier

/** One piece of a piecewise function: expr valid on [from, to). */
data class Piece(val from: Double, val to: Double, val f: (Double) -> Double)

class FourierResult(
    val c: Double,          // interval start
    val l: Double,          // half-period (period = 2l)
    val a0: Double,         // using f(x) ≈ a0/2 + Σ(an cos + bn sin)
    val an: DoubleArray,    // index 1..N (index 0 unused)
    val bn: DoubleArray,
) {
    val n get() = an.size - 1

    fun partialSum(x: Double, terms: Int): Double {
        var s = a0 / 2
        val w = PI / l
        for (k in 1..min(terms, n)) s += an[k] * cos(k * w * x) + bn[k] * sin(k * w * x)
        return s
    }
}

object Fourier {
    /** Full-range series over [c, c + 2l]. */
    fun series(pieces: List<Piece>, terms: Int): FourierResult {
        require(pieces.isNotEmpty())
        val c = pieces.minOf { it.from }
        val end = pieces.maxOf { it.to }
        val l = (end - c) / 2
        val w = PI / l
        fun integ(g: (Double) -> Double) = pieces.sumOf { p -> simpson({ x -> p.f(x) * g(x) }, p.from, p.to, 2000) }
        val a0 = integ { 1.0 } / l
        val an = DoubleArray(terms + 1)
        val bn = DoubleArray(terms + 1)
        for (k in 1..terms) {
            an[k] = integ { x -> cos(k * w * x) } / l
            bn[k] = integ { x -> sin(k * w * x) } / l
        }
        clean(an); clean(bn)
        return FourierResult(c, l, if (abs(a0) < 1e-9) 0.0 else a0, an, bn)
    }

    /** Half-range series on (0, l): cosine (even extension) or sine (odd extension). */
    fun halfRange(pieces: List<Piece>, terms: Int, cosine: Boolean): FourierResult {
        val l = pieces.maxOf { it.to }
        val w = PI / l
        fun integ(g: (Double) -> Double) = pieces.sumOf { p -> simpson({ x -> p.f(x) * g(x) }, p.from, p.to, 2000) }
        val an = DoubleArray(terms + 1)
        val bn = DoubleArray(terms + 1)
        var a0 = 0.0
        if (cosine) {
            a0 = 2 * integ { 1.0 } / l
            for (k in 1..terms) an[k] = 2 * integ { x -> cos(k * w * x) } / l
        } else {
            for (k in 1..terms) bn[k] = 2 * integ { x -> sin(k * w * x) } / l
        }
        clean(an); clean(bn)
        return FourierResult(-l, l, a0, an, bn)
    }

    private fun clean(arr: DoubleArray) {
        for (k in arr.indices) if (abs(arr[k]) < 1e-7) arr[k] = 0.0
    }

    /** Evaluate the original (periodically extended) piecewise function. */
    fun evalPeriodic(pieces: List<Piece>, x: Double, halfRange: Boolean? = null): Double {
        // halfRange: null = full range, true = even ext (cosine), false = odd ext (sine)
        if (halfRange == null) {
            val c = pieces.minOf { it.from }
            val p = pieces.maxOf { it.to } - c
            val xx = c + ((x - c) % p + p) % p
            return pieces.firstOrNull { xx >= it.from && xx < it.to }?.f?.invoke(xx) ?: Double.NaN
        }
        val l = pieces.maxOf { it.to }
        val p = 2 * l
        var xx = ((x + l) % p + p) % p - l // into [-l, l)
        val sign = if (xx < 0 && !halfRange) -1.0 else 1.0
        xx = abs(xx)
        val v = pieces.firstOrNull { xx >= it.from && xx < it.to }?.f?.invoke(xx)
            ?: pieces.last().f(xx)
        return sign * v
    }

    val formulas = listOf(
        "Interval (c, c+2l):  f(x) = a₀/2 + Σ [aₙ cos(nπx/l) + bₙ sin(nπx/l)]",
        "a₀ = (1/l) ∫ f(x) dx",
        "aₙ = (1/l) ∫ f(x) cos(nπx/l) dx",
        "bₙ = (1/l) ∫ f(x) sin(nπx/l) dx",
        "Even f on (−l, l):  bₙ = 0, only cosine terms",
        "Odd f on (−l, l):  a₀ = aₙ = 0, only sine terms",
        "Half-range cosine on (0, l):  aₙ = (2/l) ∫₀ˡ f cos(nπx/l) dx",
        "Half-range sine on (0, l):  bₙ = (2/l) ∫₀ˡ f sin(nπx/l) dx",
        "Parseval: (1/l)∫ f² dx = a₀²/2 + Σ (aₙ² + bₙ²)",
        "Useful: sin nπ = 0,  cos nπ = (−1)ⁿ",
    )
}

// ---------------------------------------------------------------- Matrices (for EM-IV style work)

object Matrices {
    fun det(m: Array<DoubleArray>): Double {
        val n = m.size
        if (n == 1) return m[0][0]
        if (n == 2) return m[0][0] * m[1][1] - m[0][1] * m[1][0]
        var d = 0.0
        for (j in 0 until n) {
            val minor = Array(n - 1) { r -> DoubleArray(n - 1) { c -> m[r + 1][if (c < j) c else c + 1] } }
            d += (if (j % 2 == 0) 1 else -1) * m[0][j] * det(minor)
        }
        return d
    }

    fun trace(m: Array<DoubleArray>) = m.indices.sumOf { m[it][it] }

    /** Characteristic polynomial coefficients for λⁿ + c1 λⁿ⁻¹ + ... (Faddeev–LeVerrier), returned [1, c1, ..., cn]. */
    fun charPoly(m: Array<DoubleArray>): DoubleArray {
        val n = m.size
        val coeffs = DoubleArray(n + 1); coeffs[0] = 1.0
        var mk = Array(n) { DoubleArray(n) } // M0 = 0
        for (k in 1..n) {
            val next = Array(n) { i -> DoubleArray(n) { j ->
                var s = 0.0
                for (t in 0 until n) s += m[i][t] * mk[t][j]
                s + if (i == j) coeffs[k - 1] else 0.0
            } }
            mk = next
            var tr = 0.0
            for (i in 0 until n) { var s = 0.0; for (t in 0 until n) s += m[i][t] * mk[t][i]; tr += s }
            coeffs[k] = -tr / k
        }
        return coeffs
    }

    /** Real roots of a polynomial (coeffs highest first) by Durand–Kerner, keeping roots with tiny imaginary part. */
    fun roots(coeffs: DoubleArray): List<Pair<Double, Double>> {
        val n = coeffs.size - 1
        if (n < 1) return emptyList()
        val a = coeffs.map { it / coeffs[0] }
        var re = DoubleArray(n) { cos(2 * PI * it / n + 0.4) * 1.3.pow(it) }
        var im = DoubleArray(n) { sin(2 * PI * it / n + 0.4) * 1.3.pow(it) }
        repeat(500) {
            val nr = re.copyOf(); val ni = im.copyOf()
            for (i in 0 until n) {
                // p(z)
                var pr = 1.0; var pi = 0.0
                for (k in 1..n) { val tr = pr * re[i] - pi * im[i] + a[k]; val ti = pr * im[i] + pi * re[i]; pr = tr; pi = ti }
                var dr = 1.0; var di = 0.0
                for (j in 0 until n) if (j != i) {
                    val xr = re[i] - re[j]; val xi = im[i] - im[j]
                    val tr = dr * xr - di * xi; val ti = dr * xi + di * xr; dr = tr; di = ti
                }
                val den = dr * dr + di * di
                if (den > 0) { nr[i] = re[i] - (pr * dr + pi * di) / den; ni[i] = im[i] - (pi * dr - pr * di) / den }
            }
            re = nr; im = ni
        }
        fun snap(v: Double) = if (abs(v - round(v)) < 1e-5) round(v) else v
        return (0 until n).map { Pair(snap(re[it]), if (abs(im[it]) < 1e-6) 0.0 else snap(im[it])) }
    }
}
