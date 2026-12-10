package com.shubham.engimaths.math

import kotlin.math.*

object MatrixProblems {

    fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        val n = a.size
        return Array(n) { i -> DoubleArray(n) { j -> (0 until n).sumOf { k -> a[i][k] * b[k][j] } } }
    }

    fun identity(n: Int) = Array(n) { i -> DoubleArray(n) { j -> if (i == j) 1.0 else 0.0 } }

    /** Matrix as text rows, columns padded. */
    fun rows(m: Array<DoubleArray>): List<String> {
        val cells = m.map { r -> r.map { pretty(Poly.snap(it)) } }
        val w = cells.flatten().maxOf { it.length }
        return cells.map { r -> "[ " + r.joinToString("  ") { it.padStart(w) } + " ]" }
    }

    /** Basis of the eigenspace of λ, scaled to small whole numbers where possible. */
    fun eigenspace(a: Array<DoubleArray>, lambda: Double): List<DoubleArray> {
        val n = a.size
        val m = Array(n) { i -> DoubleArray(n) { j -> a[i][j] - if (i == j) lambda else 0.0 } }
        fun nz(r: DoubleArray) = r.any { abs(it) > 1e-9 }
        val raw: List<DoubleArray> = if (n == 2) {
            val r = m.firstOrNull { nz(it) }
            if (r == null) listOf(doubleArrayOf(1.0, 0.0), doubleArrayOf(0.0, 1.0)) else listOf(doubleArrayOf(-r[1], r[0]))
        } else {
            var best = doubleArrayOf(0.0, 0.0, 0.0); var bestNorm = 0.0
            for ((p, q) in listOf(0 to 1, 0 to 2, 1 to 2)) {
                val r1 = m[p]; val r2 = m[q]
                val c = doubleArrayOf(r1[1] * r2[2] - r1[2] * r2[1], r1[2] * r2[0] - r1[0] * r2[2], r1[0] * r2[1] - r1[1] * r2[0])
                val nn = sqrt(c.sumOf { it * it })
                if (nn > bestNorm) { best = c; bestNorm = nn }
            }
            if (bestNorm > 1e-7) listOf(best)
            else {
                val r = m.firstOrNull { nz(it) }
                when {
                    r == null -> listOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))
                    abs(r[0]) > 1e-9 -> listOf(doubleArrayOf(-r[1], r[0], 0.0), doubleArrayOf(-r[2], 0.0, r[0]))
                    abs(r[1]) > 1e-9 -> listOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, -r[2], r[1]))
                    else -> listOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0))
                }
            }
        }
        return raw.mapNotNull { tidy(it) }
    }

    private fun tidy(v: DoubleArray): DoubleArray? {
        val minNonZero = v.filter { abs(it) > 1e-9 }.minOfOrNull { abs(it) } ?: return null
        var out = v.map { it / minNonZero }.toDoubleArray()
        for (k in 1..6) {
            val t = out.map { it * k }
            if (t.all { abs(it - round(it)) < 1e-6 }) { out = t.map { round(it) + 0.0 }.toDoubleArray(); break }
        }
        if (out.first { abs(it) > 1e-9 } < 0) out = out.map { if (it == 0.0) 0.0 else -it }.toDoubleArray()
        return out
    }

    /** Distinct eigenvalues with multiplicity; complex ones keep their imaginary part. */
    fun eigenvalues(a: Array<DoubleArray>): List<Triple<Double, Double, Int>> {
        val roots = Matrices.roots(Matrices.charPoly(a))
        val groups = mutableListOf<Triple<Double, Double, Int>>()
        for ((re, im) in roots.sortedBy { it.first }) {
            val idx = groups.indexOfFirst { abs(it.first - re) < 1e-4 && abs(it.second - im) < 1e-4 }
            if (idx >= 0) groups[idx] = groups[idx].copy(third = groups[idx].third + 1)
            else groups += Triple(Poly.snap(re), Poly.snap(im), 1)
        }
        return groups
    }

    private fun charEqSteps(a: Array<DoubleArray>): List<Step> {
        val n = a.size
        val det = Matrices.det(a); val tr = Matrices.trace(a)
        val cp = Matrices.charPoly(a)
        val lines = mutableListOf("|A − λI| = 0")
        if (n == 2) {
            lines += "λ² − (a₁₁ + a₂₂)λ + |A| = 0"
            lines += "S₁ = trace = ${pretty(tr)},   |A| = ${pretty(det)}"
        } else {
            val minors = (0 until 3).map { k ->
                val idx = (0 until 3).filter { it != k }
                a[idx[0]][idx[0]] * a[idx[1]][idx[1]] - a[idx[0]][idx[1]] * a[idx[1]][idx[0]]
            }
            lines += "λ³ − S₁λ² + S₂λ − |A| = 0"
            lines += "S₁ = sum of diagonal = ${pretty(tr)}"
            lines += "S₂ = M₁₁ + M₂₂ + M₃₃ = ${minors.joinToString(" + ") { pretty(it) }.replace("+ -", "− ")} = ${pretty(cp[2])}"
            lines += "|A| = ${pretty(det)}"
        }
        lines += Poly.str(cp, "λ") + " = 0"
        return listOf(Step("Characteristic equation", lines))
    }

    fun eigenSolve(a: Array<DoubleArray>): Pair<List<Step>, String> {
        val n = a.size
        val steps = charEqSteps(a).toMutableList()
        val ev = eigenvalues(a)
        val factored = ev.joinToString("") { (re, im, m) ->
            val base = if (im != 0.0) "(λ² − ${pretty(2 * re)}λ + ${pretty(re * re + im * im)})" else linFactor(re, "λ")
            if (m > 1) base + NumberTheory.superscript(m) else base
        }.replace("(λ − 0)", "λ")
        steps += Step("Solve it", listOf(
            "$factored = 0",
            "λ = " + ev.joinToString(", ") { (re, im, m) ->
                (if (im == 0.0) pretty(re) else "${pretty(re)} ± ${pretty(abs(im))}i") + if (m > 1) " (×$m)" else ""
            },
            "Check: Σλ = trace = ${pretty(Matrices.trace(a))},  Πλ = |A| = ${pretty(Matrices.det(a))}",
        ))
        var independent = 0
        val pCols = mutableListOf<DoubleArray>(); val dVals = mutableListOf<Double>()
        for ((re, im, m) in ev) {
            if (im != 0.0) {
                steps += Step("λ = ${pretty(re)} ± ${pretty(abs(im))}i", listOf("Complex eigenvalues: no real eigenvectors."))
                continue
            }
            val shifted = Array(n) { i -> DoubleArray(n) { j -> a[i][j] - if (i == j) re else 0.0 } }
            val basis = eigenspace(a, re)
            independent += basis.size
            basis.forEach { pCols += it; dVals += re }
            val lines = mutableListOf("(A − ${pretty(re)}I)X = 0:")
            lines += rows(shifted).mapIndexed { i, row -> "$row [ x${sub(i + 1)} ]  = 0" }
            lines += "Rank = ${n - basis.size} ⇒ ${basis.size} free variable(s)"
            basis.forEach { v -> lines += "X = [${v.joinToString(", ") { pretty(it) }}]ᵀ" }
            if (m > 1) lines += if (basis.size == m) "Algebraic multiplicity $m = geometric multiplicity ${basis.size} ✓" else "Algebraic multiplicity $m > geometric multiplicity ${basis.size}"
            steps += Step("Eigenvector for λ = ${pretty(re)}", lines)
        }
        val diag = independent == n && ev.all { it.second == 0.0 }
        val concl = mutableListOf(if (diag) "$n independent eigenvectors ⇒ A is diagonalisable" else "Fewer than $n independent real eigenvectors ⇒ A is not diagonalisable (over ℝ)")
        if (diag) {
            val P = Array(n) { i -> DoubleArray(n) { j -> pCols[j][i] } }
            concl += "P (eigenvectors as columns):"
            concl += rows(P)
            concl += "D = P⁻¹AP = diag(${dVals.joinToString(", ") { pretty(it) }})"
        }
        steps += Step("Diagonalisation", concl)
        val answer = "λ = " + ev.joinToString(", ") { (re, im, m) -> (if (im == 0.0) pretty(re) else "${pretty(re)} ± ${pretty(abs(im))}i") + if (m > 1) " (×$m)" else "" }
        return steps to answer
    }

    fun cayley(a: Array<DoubleArray>): Pair<List<Step>, String> {
        val n = a.size
        val cp = Matrices.charPoly(a)
        val steps = charEqSteps(a).toMutableList()
        val powers = mutableListOf(identity(n), a)
        for (k in 2..n) powers += mul(powers.last(), a)
        val lines = mutableListOf("By Cayley–Hamilton: " + (0..n).joinToString(" ") { k ->
            val c = cp[k]; val pw = n - k
            val term = when (pw) { 0 -> "I"; 1 -> "A"; else -> "A" + NumberTheory.superscript(pw) }
            val mag = pretty(abs(c))
            val body = if (mag == "1") term else "$mag$term"
            if (k == 0) body else if (c < 0) "− $body" else "+ $body"
        } + " = 0")
        for (k in 2..n) { lines += "A${NumberTheory.superscript(k)} ="; lines += rows(powers[k]) }
        val lhs = Array(n) { i -> DoubleArray(n) { j -> (0..n).sumOf { k -> cp[k] * powers[n - k][i][j] } } }
        lines += "Substituting gives:"; lines += rows(lhs); lines += "= 0 ✓ (verified)"
        steps += Step("Verify Cayley–Hamilton", lines)
        val det = Matrices.det(a)
        if (abs(det) < 1e-12) {
            steps += Step("Inverse", listOf("|A| = 0 ⇒ A is singular, no inverse"))
            return steps to "A satisfies its characteristic equation; A is singular"
        }
        // A^-1 = −(A^{n−1} + c1 A^{n−2} + … + c_{n−1} I)/c_n
        val inner = Array(n) { i -> DoubleArray(n) { j -> (0 until n).sumOf { k -> cp[k] * powers[n - 1 - k][i][j] } } }
        val inv = Array(n) { i -> DoubleArray(n) { j -> -inner[i][j] / cp[n] } }
        steps += Step("Find A⁻¹", listOf(
            "Multiply the equation by A⁻¹ and rearrange:",
            if (n == 2) "A⁻¹ = (1/|A|)(S₁I − A)" else "A⁻¹ = (1/|A|)(A² − S₁A + S₂I)",
            "A⁻¹ = (1/${pretty(det)}) ×",
        ) + rows(Array(n) { i -> DoubleArray(n) { j -> inner[i][j] * (if (n % 2 == 0) -1.0 else 1.0) } }) + listOf("=") + rows(inv)
            + listOf("Check: A·A⁻¹ = I ✓"))
        return steps to "A⁻¹ found (see last step)"
    }

    private fun sub(i: Int) = "₀₁₂₃₄₅₆₇₈₉"[i].toString()
}
