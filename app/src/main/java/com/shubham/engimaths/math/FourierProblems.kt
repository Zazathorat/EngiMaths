package com.shubham.engimaths.math

import kotlin.math.*

/** A piece typed by the user, kept as text so we can show it in the working. */
data class PieceSpec(val fromText: String, val toText: String, val exprText: String)

object FourierProblems {

    enum class Kind(val label: String) { FULL("Full range"), COSINE("Half-range cosine"), SINE("Half-range sine") }

    class Solution(
        val problem: String,
        val steps: List<Step>,
        val answer: String,
        val result: FourierResult,
        val pieces: List<Piece>,
        val extension: Boolean?, // null full, true even, false odd
    )

    // ---------------------------------------------------------------- general-term detection

    private const val TOL = 2e-6

    /** Make typed expressions look like maths: pi → π, ^2 → ², * → ·, - → −. */
    fun nice(t: String): String = t.replace("pi", "π").replace("^2", "²").replace("^3", "³")
        .replace("*", "·").replace("-", "−").replace("sqrt", "√")

    private class Basis(val text: String, val f: (Int) -> Double, val p: Int)

    private val bases: List<Basis> = buildList {
        for (p in 0..3) {
            val np = when (p) { 0 -> ""; 1 -> "n"; else -> "n" + NumberTheory.superscript(p) }
            fun over(s: String) = if (np.isEmpty()) s else "$s/$np"
            add(Basis(over("1"), { n -> 1.0 / n.toDouble().pow(p) }, p))
            add(Basis(over("(−1)ⁿ"), { n -> (if (n % 2 == 0) 1.0 else -1.0) / n.toDouble().pow(p) }, p))
            add(Basis(over("sin(nπ/2)"), { n -> sin(n * PI / 2).let { if (abs(it) < 1e-12) 0.0 else it } / n.toDouble().pow(p) }, p))
            add(Basis(over("cos(nπ/2)"), { n -> cos(n * PI / 2).let { if (abs(it) < 1e-12) 0.0 else it } / n.toDouble().pow(p) }, p))
        }
        val alt = { n: Int -> if (n % 2 == 0) 1.0 else -1.0 }
        add(Basis("1/(n² − 1)", { n -> 1.0 / (n * n - 1.0) }, 10))
        add(Basis("(−1)ⁿ/(n² − 1)", { n -> alt(n) / (n * n - 1.0) }, 10))
        add(Basis("n/(n² − 1)", { n -> n / (n * n - 1.0) }, 11))
        add(Basis("(−1)ⁿn/(n² − 1)", { n -> alt(n) * n / (n * n - 1.0) }, 11))
        add(Basis("1/(n² + 1)", { n -> 1.0 / (n * n + 1.0) }, 12))
        add(Basis("(−1)ⁿ/(n² + 1)", { n -> alt(n) / (n * n + 1.0) }, 12))
        add(Basis("n/(n² + 1)", { n -> n / (n * n + 1.0) }, 13))
        add(Basis("(−1)ⁿn/(n² + 1)", { n -> alt(n) * n / (n * n + 1.0) }, 13))
    }

    /** Tries c·B or c1·B1 + c2·B2 over the given n range. Returns display text or null. */
    private fun fit(values: DoubleArray, ns: IntRange): String? {
        val list = ns.toList()
        if (list.all { abs(values[it]) < 1e-9 }) return "0"
        // single basis
        for (b in bases) {
            if (list.any { !b.f(it).isFinite() }) continue
            val n0 = list.firstOrNull { abs(b.f(it)) > 1e-9 } ?: continue
            val c = values[n0] / b.f(n0)
            if (list.all { abs(c * b.f(it) - values[it]) < TOL * max(1.0, abs(values[it])) }) return term(c, b.text)
        }
        // two bases
        for (i in bases.indices) for (j in i + 1 until bases.size) {
            val b1 = bases[i]; val b2 = bases[j]
            if (list.any { !b1.f(it).isFinite() || !b2.f(it).isFinite() }) continue
            // solve on two n values with a non-singular system
            var solved: Pair<Double, Double>? = null
            loop@ for (x in list) for (y in list) if (y > x) {
                val det = b1.f(x) * b2.f(y) - b1.f(y) * b2.f(x)
                if (abs(det) > 1e-6) {
                    val c1 = (values[x] * b2.f(y) - values[y] * b2.f(x)) / det
                    val c2 = (b1.f(x) * values[y] - b1.f(y) * values[x]) / det
                    solved = c1 to c2; break@loop
                }
            }
            val (c1, c2) = solved ?: continue
            if (abs(c1) < 1e-9 || abs(c2) < 1e-9) continue
            if (list.all { abs(c1 * b1.f(it) + c2 * b2.f(it) - values[it]) < TOL * max(1.0, abs(values[it])) }) {
                // nicer forms for A(1 ∓ (−1)ⁿ)/nᵖ
                if (b1.p == b2.p && b1.text.startsWith("1") && b2.text.startsWith("(−1)ⁿ")) {
                    val np = b1.text.removePrefix("1")
                    if (abs(c1 + c2) < 1e-9) return term(c1, "(1 − (−1)ⁿ)$np")
                    if (abs(c1 - c2) < 1e-9) return term(c1, "(1 + (−1)ⁿ)$np")
                }
                val t1 = term(c1, b1.text); val t2 = term(c2, b2.text)
                return (t1 + (if (t2.startsWith("−")) " − " + t2.removePrefix("−") else " + $t2"))
            }
        }
        return null
    }

    private fun term(c: Double, basis: String): String {
        val cs = pretty(abs(c))
        val sign = if (c < 0) "−" else ""
        return when {
            basis == "1" -> sign + cs
            cs == "1" -> sign + basis
            basis.startsWith("1/") -> sign + (if (cs.contains('/')) "($cs)" else cs) + basis.removePrefix("1")
            else -> sign + (if (cs.contains('/') || cs.contains('√')) "($cs)" else cs) + basis
        }
    }

    /** General formula for a coefficient sequence, with an n = 1 exception if needed. */
    private fun general(arr: DoubleArray): Pair<String?, Boolean> {
        if (arr.drop(1).all { it.isFinite() }) fit(arr, 1..12)?.let { return it to false }
        fit(arr, 2..12)?.let { return it to true }
        return null to false
    }

    // ---------------------------------------------------------------- the solver

    fun solve(kind: Kind, specs: List<PieceSpec>, deduceAt: String?): Solution {
        val pieces = specs.map { sp ->
            val a = Expr.parse(sp.fromText).eval(emptyMap())
            val b = Expr.parse(sp.toText).eval(emptyMap())
            if (b <= a) throw ParseException("Each piece needs from < to (${sp.fromText} to ${sp.toText})")
            Piece(a, b, Expr.function(sp.exprText, "x"))
        }
        val order = pieces.indices.sortedBy { pieces[it].from }
        val ps = order.map { pieces[it] }; val ss = order.map { specs[it] }
        for (i in 1 until ps.size) if (abs(ps[i].from - ps[i - 1].to) > 1e-9) throw ParseException("Pieces must join with no gaps")
        if (kind != Kind.FULL && abs(ps.first().from) > 1e-9) throw ParseException("Half-range series need the interval to start at 0")

        val c = ps.first().from; val end = ps.last().to
        val l = if (kind == Kind.FULL) (end - c) / 2 else end
        val lS = pretty(l)
        val arg = when { abs(l - PI) < 1e-12 -> "nx"; l == 1.0 -> "nπx"; else -> "nπx/$lS" }
        val steps = mutableListOf<Step>()

        val fDisplay = ss.joinToString(";   ") { "${nice(it.exprText)},  ${nice(it.fromText)} < x < ${nice(it.toText)}" }
        val problem = when (kind) {
            Kind.FULL -> "Fourier series of f(x) = $fDisplay"
            Kind.COSINE -> "Half-range cosine series of f(x) = $fDisplay"
            Kind.SINE -> "Half-range sine series of f(x) = $fDisplay"
        }

        val terms = 30
        val r = when (kind) {
            Kind.FULL -> Fourier.series(ps, terms)
            Kind.COSINE -> Fourier.halfRange(ps, terms, cosine = true)
            Kind.SINE -> Fourier.halfRange(ps, terms, cosine = false)
        }

        // setup
        val setup = mutableListOf<String>()
        when (kind) {
            Kind.FULL -> {
                setup += "Interval length 2l = ${pretty(end - c)}  ⇒  l = $lS"
                setup += "f(x) = a₀/2 + Σ [aₙ cos($arg) + bₙ sin($arg)]"
            }
            Kind.COSINE -> {
                setup += "Extend f as an even function on (−$lS, $lS); l = $lS"
                setup += "f(x) = a₀/2 + Σ aₙ cos($arg)"
            }
            Kind.SINE -> {
                setup += "Extend f as an odd function on (−$lS, $lS); l = $lS"
                setup += "f(x) = Σ bₙ sin($arg)"
            }
        }
        steps += Step("Set up", setup)

        // even / odd shortcut for symmetric full-range intervals
        var parity = ""
        if (kind == Kind.FULL && abs(c + end) < 1e-9) {
            val xs = (1..9).map { it * end / 10 }
            val fx = { x: Double -> Fourier.evalPeriodic(ps, x, null) }
            val even = xs.all { abs(fx(it) - fx(-it)) < 1e-9 }
            val odd = xs.all { abs(fx(it) + fx(-it)) < 1e-9 }
            parity = when { even -> "even"; odd -> "odd"; else -> "" }
            steps += Step("Check even / odd", listOf(when (parity) {
                "even" -> "f(−x) = f(x) ⇒ f is even ⇒ bₙ = 0, and a₀, aₙ can be found as (2/l)∫₀ˡ"
                "odd" -> "f(−x) = −f(x) ⇒ f is odd ⇒ a₀ = aₙ = 0, and bₙ = (2/l)∫₀ˡ f sin($arg) dx"
                else -> "f(−x) ≠ ±f(x) ⇒ neither even nor odd: find all of a₀, aₙ, bₙ"
            }))
        }

        fun integralText(kernel: String, factor: String): String {
            val parts = ss.joinToString(" + ") { sp ->
                val body = if (kernel.isEmpty()) "(${nice(sp.exprText)})" else "(${nice(sp.exprText)}) $kernel"
                "∫[${nice(sp.fromText)} → ${nice(sp.toText)}] $body dx"
            }
            return "$factor [ $parts ]"
        }
        val fac = if (kind == Kind.FULL) "(1/$lS)" else "(2/$lS)"

        val lines = mutableListOf<String>()
        val a0Needed = kind != Kind.SINE && parity != "odd"
        if (a0Needed) {
            lines += "a₀ = " + integralText("", fac)
            lines += "a₀ = ${pretty(r.a0)}"
            steps += Step("Find a₀", lines.toList()); lines.clear()
        }
        val (aGen, aEx) = general(r.an)
        val (bGen, bEx) = general(r.bn)
        if (kind != Kind.SINE && parity != "odd") {
            lines += "aₙ = " + integralText("cos($arg)", fac)
            lines += "Integrate by parts (use sin nπ = 0, cos nπ = (−1)ⁿ):"
            if (aGen != null) lines += "aₙ = $aGen" + if (aEx) "   for n ≥ 2;   a₁ = ${pretty(r.an[1])}" else ""
            else lines += "(no simple closed form found — values below)"
            lines += "Values: " + (1..5).joinToString(",  ") { "a$it = ${pretty(r.an[it])}" }
            steps += Step("Find aₙ", lines.toList()); lines.clear()
        }
        if (kind != Kind.COSINE && parity != "even") {
            lines += "bₙ = " + integralText("sin($arg)", fac)
            lines += "Integrate by parts (use sin nπ = 0, cos nπ = (−1)ⁿ):"
            if (bGen != null) lines += "bₙ = $bGen" + if (bEx) "   for n ≥ 2;   b₁ = ${pretty(r.bn[1])}" else ""
            else lines += "(no simple closed form found — values below)"
            lines += "Values: " + (1..5).joinToString(",  ") { "b$it = ${pretty(r.bn[it])}" }
            steps += Step("Find bₙ", lines.toList()); lines.clear()
        }

        // final series
        val cosArg = { k: Int ->
            if (arg == "nx") (if (k == 1) "x" else "${k}x")
            else "(" + arg.replace("n", if (k == 1) "" else "$k") + ")"
        }
        val firstTerms = mutableListOf<Pair<Double, String>>()
        if (r.a0 != 0.0) firstTerms += r.a0 / 2 to ""
        for (k in 1..4) {
            if (r.an[k] != 0.0) firstTerms += r.an[k] to "cos ${cosArg(k)}"
            if (r.bn[k] != 0.0) firstTerms += r.bn[k] to "sin ${cosArg(k)}"
        }
        val series = buildString {
            append("f(x) = ")
            val parts = mutableListOf<String>()
            if (r.a0 != 0.0) parts += pretty(r.a0 / 2)
            val aAny = (1..12).any { r.an[it] != 0.0 }; val bAny = (1..12).any { r.bn[it] != 0.0 }
            if (aAny && kind != Kind.SINE) parts += if (aGen != null && !aEx) "Σ [$aGen] cos($arg)" else if (aGen != null) "a₁ cos ${cosArg(1)} + Σₙ₌₂ [$aGen] cos($arg)" else "Σ aₙ cos($arg)"
            if (bAny && kind != Kind.COSINE) parts += if (bGen != null && !bEx) "Σ [$bGen] sin($arg)" else if (bGen != null) "b₁ sin ${cosArg(1)} + Σₙ₌₂ [$bGen] sin($arg)" else "Σ bₙ sin($arg)"
            append(parts.joinToString(" + ").ifEmpty { "0" })
        }
        steps += Step("Write the series", listOf(
            series,
            "= " + joinTerms(firstTerms) + " + …",
        ))

        // deduction at a point
        if (!deduceAt.isNullOrBlank()) {
            val x0 = Expr.parse(deduceAt).eval(emptyMap())
            val ext: Boolean? = when (kind) { Kind.FULL -> null; Kind.COSINE -> true; Kind.SINE -> false }
            val left = Fourier.evalPeriodic(ps, x0 - 1e-9, ext); val right = Fourier.evalPeriodic(ps, x0 + 1e-9, ext)
            val jump = abs(left - right) > 1e-6
            val value = if (jump) (left + right) / 2 else Fourier.evalPeriodic(ps, x0, ext)
            val sum = r.partialSum(x0, 30)
            val dx = nice(deduceAt)
            steps += Step("Deduce by putting x = $dx", listOf(
                if (jump) "x = $dx is a point of discontinuity ⇒ series converges to [f(x−) + f(x+)]/2 = [${pretty(left)} + ${pretty(right)}]/2 = ${pretty(value)}"
                else "f is continuous at x = $dx ⇒ series converges to f($dx) = ${pretty(value)}",
                "Put x = $deduceAt in the series and rearrange to get the required sum.",
                "Check: sum of first 30 terms at x = $dx ≈ ${fmt(sum, 5)}",
            ))
        }
        val ext: Boolean? = when (kind) { Kind.FULL -> null; Kind.COSINE -> true; Kind.SINE -> false }
        return Solution(problem, steps, series, r, ps, ext)
    }

    /** Parseval identity check for full-range series. */
    fun parseval(sol: Solution): Step {
        val r = sol.result
        val lhs = sol.pieces.sumOf { p -> simpson({ x -> p.f(x).pow(2) }, p.from, p.to, 2000) } / r.l
        val rhs = r.a0 * r.a0 / 2 + (1..30).sumOf { r.an[it].pow(2) + r.bn[it].pow(2) }
        return Step("Parseval's identity", listOf(
            "(1/l)∫ f² dx = a₀²/2 + Σ (aₙ² + bₙ²)",
            "LHS = ${pretty(lhs)}  (≈ ${fmt(lhs, 5)})",
            "RHS with 30 terms ≈ ${fmt(rhs, 5)}  → approaches LHS as more terms are added",
        ))
    }
}
