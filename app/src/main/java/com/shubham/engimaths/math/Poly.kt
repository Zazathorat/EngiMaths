package com.shubham.engimaths.math

import kotlin.math.*

/** One step of a worked solution. */
data class Step(val title: String, val lines: List<String>)

// ---------------------------------------------------------------- complex numbers

data class Cx(val re: Double, val im: Double = 0.0) {
    operator fun plus(o: Cx) = Cx(re + o.re, im + o.im)
    operator fun minus(o: Cx) = Cx(re - o.re, im - o.im)
    operator fun times(o: Cx) = Cx(re * o.re - im * o.im, re * o.im + im * o.re)
    operator fun times(d: Double) = Cx(re * d, im * d)
    operator fun div(o: Cx): Cx {
        val d = o.re * o.re + o.im * o.im
        return Cx((re * o.re + im * o.im) / d, (im * o.re - re * o.im) / d)
    }
    fun abs() = hypot(re, im)
    fun conj() = Cx(re, -im)
    companion object { val ZERO = Cx(0.0); val ONE = Cx(1.0) }
}

// ---------------------------------------------------------------- polynomials (coefficients highest power first)

object Poly {
    fun trim(p: DoubleArray): DoubleArray {
        val mx = p.maxOfOrNull { abs(it) } ?: 0.0
        var i = 0
        while (i < p.size - 1 && abs(p[i]) <= 1e-9 * max(1.0, mx)) i++
        return p.copyOfRange(i, p.size).map { snap(it) }.toDoubleArray()
    }

    fun snap(v: Double): Double {
        val r = round(v)
        if (abs(v - r) < 1e-7) return r + 0.0
        for (d in 2..12) { val n = v * d; val rn = round(n); if (abs(n - rn) < 1e-7) return rn / d }
        return v
    }

    fun deg(p: DoubleArray) = trim(p).size - 1

    fun eval(p: DoubleArray, x: Double): Double { var r = 0.0; for (c in p) r = r * x + c; return r }
    fun evalC(p: DoubleArray, z: Cx): Cx { var r = Cx.ZERO; for (c in p) r = r * z + Cx(c); return r }

    fun add(a: DoubleArray, b: DoubleArray): DoubleArray {
        val n = max(a.size, b.size)
        return trim(DoubleArray(n) { i ->
            val ia = i - (n - a.size); val ib = i - (n - b.size)
            (if (ia >= 0) a[ia] else 0.0) + (if (ib >= 0) b[ib] else 0.0)
        })
    }

    fun scale(a: DoubleArray, k: Double) = trim(a.map { it * k }.toDoubleArray())
    fun sub(a: DoubleArray, b: DoubleArray) = add(a, scale(b, -1.0))

    fun mul(a: DoubleArray, b: DoubleArray): DoubleArray {
        val r = DoubleArray(a.size + b.size - 1)
        for (i in a.indices) for (j in b.indices) r[i + j] += a[i] * b[j]
        return trim(r)
    }

    fun pow(a: DoubleArray, k: Int): DoubleArray { var r = doubleArrayOf(1.0); repeat(k) { r = mul(r, a) }; return r }

    fun derivative(p: DoubleArray): DoubleArray {
        val n = p.size - 1
        if (n == 0) return doubleArrayOf(0.0)
        return trim(DoubleArray(n) { i -> p[i] * (n - i) })
    }

    /** p(s − b): substitute s → s − b. */
    fun shift(p: DoubleArray, b: Double): DoubleArray {
        var r = doubleArrayOf(0.0)
        val lin = doubleArrayOf(1.0, -b)
        for (c in p) r = add(mul(r, lin), doubleArrayOf(c))
        return r
    }

    /** Taylor coefficients of p around z: p(z + h) = Σ c_k h^k, returned lowest first. */
    fun taylorAt(p: DoubleArray, z: Cx): Array<Cx> {
        var cur = p.map { Cx(it) }.toTypedArray()
        val out = mutableListOf<Cx>()
        while (cur.isNotEmpty()) {
            // synthetic division by (s − z): remainder is p(z)
            val q = Array(cur.size - 1) { Cx.ZERO }
            var acc = Cx.ZERO
            for (i in cur.indices) {
                acc = acc * z + cur[i]
                if (i < cur.size - 1) q[i] = acc
            }
            out += acc
            cur = q
        }
        return out.toTypedArray()
    }

    /** Pretty polynomial like "2s³ − 3s + 1". */
    fun str(p: DoubleArray, v: String = "s"): String {
        val t = trim(p)
        val n = t.size - 1
        val sb = StringBuilder()
        for (i in t.indices) {
            val c = t[i]; val e = n - i
            if (c == 0.0 && t.size > 1) continue
            val mag = abs(c)
            val coef = when {
                e == 0 -> pretty(mag)
                mag == 1.0 -> ""
                else -> wrapCoef(pretty(mag))
            }
            val pw = when (e) { 0 -> ""; 1 -> v; else -> v + NumberTheory.superscript(e) }
            val term = coef + pw
            if (sb.isEmpty()) sb.append(if (c < 0) "−$term" else term)
            else sb.append(if (c < 0) " − $term" else " + $term")
        }
        return if (sb.isEmpty()) "0" else sb.toString()
    }

    private fun wrapCoef(s: String) = if (s.contains('/') && !s.startsWith("(")) "($s)" else s

    /**
     * Read a polynomial typed as an expression, e.g. "(s+1)(s-2)^2" or "s^2 + 4s + 13".
     * Works by sampling and interpolation, so any expression that really is a polynomial (degree ≤ 8) works.
     */
    fun parse(text: String, v: String = "s"): DoubleArray {
        val f = Expr.function(text, v)
        val xs = DoubleArray(9) { it - 4.0 }
        val ys = DoubleArray(9) { f(xs[it]) }
        if (ys.any { !it.isFinite() }) throw ParseException("That doesn't look like a polynomial in $v")
        // Newton divided differences
        val coef = ys.copyOf()
        for (j in 1 until 9) for (i in 8 downTo j) coef[i] = (coef[i] - coef[i - 1]) / (xs[i] - xs[i - j])
        var p = doubleArrayOf(coef[8])
        for (i in 7 downTo 0) p = add(mul(p, doubleArrayOf(1.0, -xs[i])), doubleArrayOf(coef[i]))
        p = trim(p)
        for (x in listOf(0.37, -2.71, 5.5, 7.0)) {
            val a = f(x); val b = eval(p, x)
            if (abs(a - b) > 1e-6 * max(1.0, abs(a))) throw ParseException("That doesn't look like a polynomial in $v (degree ≤ 8)")
        }
        return p
    }
}

/** Format Σ coef·basis nicely: [(2.0,"e^(3t)"), (-1.0, "cos 2t")] → "2e^(3t) − cos 2t". */
fun joinTerms(terms: List<Pair<Double, String>>): String {
    val sb = StringBuilder()
    for ((c, b) in terms) {
        if (abs(c) < 1e-10) continue
        val mag = abs(c)
        val pm = pretty(mag)
        val coefStr = when {
            b.isEmpty() -> pm
            pm == "1" -> ""
            else -> pm.let { if (it.contains('/') || it.contains(' ')) "($it)" else it }
        }
        val sep = when {
            coefStr.isEmpty() || b.isEmpty() -> ""
            b[0].isDigit() -> "·"
            (coefStr.last().isLetter() || coefStr.last() == 'π') && b[0].isLetter() -> " "
            else -> ""
        }
        val term = coefStr + sep + b
        if (sb.isEmpty()) sb.append(if (c < 0) "−$term" else term)
        else sb.append(if (c < 0) " − $term" else " + $term")
    }
    return if (sb.isEmpty()) "0" else sb.toString()
}

/** "(s + 2)" style linear factor for a root r: s − r. */
fun linFactor(r: Double, v: String = "s"): String = when {
    r == 0.0 -> v
    r > 0 -> "($v − ${pretty(r)})"
    else -> "($v + ${pretty(-r)})"
}

/** e^(rt) display, "" when r = 0. */
fun expStr(r: Double, v: String = "t"): String = when {
    abs(r) < 1e-12 -> ""
    r == 1.0 -> "e^$v"
    r == -1.0 -> "e^(−$v)"
    r < 0 -> "e^(−${pretty(-r)}$v)"
    else -> "e^(${pretty(r)}$v)"
}

/** "2t" / "t" / "(√3/2)t" for trig arguments. */
fun argStr(w: Double, v: String = "t"): String {
    val p = pretty(w)
    return when { w == 1.0 -> v; p.contains('/') || p.contains('√') -> "($p)$v"; else -> "$p$v" }
}
