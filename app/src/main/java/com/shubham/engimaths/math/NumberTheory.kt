package com.shubham.engimaths.math

import kotlin.math.abs

object NumberTheory {

    data class DivStep(val a: Long, val b: Long, val q: Long, val r: Long) {
        override fun toString() = "$a = $b × $q + $r"
    }

    /** Euclid's algorithm with every division step. */
    fun gcdSteps(a0: Long, b0: Long): Pair<Long, List<DivStep>> {
        var a = abs(a0); var b = abs(b0)
        if (a < b) { val t = a; a = b; b = t }
        val steps = mutableListOf<DivStep>()
        while (b != 0L) {
            val q = a / b; val r = a % b
            steps += DivStep(a, b, q, r)
            a = b; b = r
        }
        return a to steps
    }

    fun gcd(a: Long, b: Long): Long = gcdSteps(a, b).first
    fun lcm(a: Long, b: Long): Long = if (a == 0L || b == 0L) 0 else abs(a / gcd(a, b) * b)

    data class ExtRow(val r: Long, val q: Long?, val s: Long, val t: Long)

    /** Extended Euclid table: each row r = s·a + t·b. Last non-zero r is gcd. */
    fun extendedEuclid(a: Long, b: Long): Triple<Long, Long, List<ExtRow>> {
        val rows = mutableListOf(ExtRow(a, null, 1, 0), ExtRow(b, null, 0, 1))
        while (rows.last().r != 0L) {
            val p = rows[rows.size - 2]; val c = rows.last()
            val q = p.r / c.r
            rows[rows.size - 1] = c.copy(q = q)
            rows += ExtRow(p.r - q * c.r, null, p.s - q * c.s, p.t - q * c.t)
        }
        val g = rows[rows.size - 2]
        return Triple(g.s, g.t, rows)
    }

    /** a⁻¹ mod m, or null if gcd(a, m) ≠ 1. */
    fun modInverse(a: Long, m: Long): Long? {
        val aa = ((a % m) + m) % m
        val (s, _, rows) = extendedEuclid(aa, m)
        val g = rows[rows.size - 2].r
        if (g != 1L) return null
        return ((s % m) + m) % m
    }

    data class PowStep(val bit: Int, val power: Long, val square: Long, val result: Long)

    /** Fast modular exponentiation by repeated squaring, with a table of steps. */
    fun modPow(base: Long, exp: Long, m: Long): Pair<Long, List<PowStep>> {
        var result = 1L % m
        var sq = ((base % m) + m) % m
        var e = exp
        var p = 1L
        val steps = mutableListOf<PowStep>()
        while (e > 0) {
            val bit = (e and 1L).toInt()
            if (bit == 1) result = mulMod(result, sq, m)
            steps += PowStep(bit, p, sq, result)
            sq = mulMod(sq, sq, m)
            e = e shr 1
            p *= 2
        }
        return result to steps
    }

    private fun mulMod(a: Long, b: Long, m: Long): Long =
        java.math.BigInteger.valueOf(a).multiply(java.math.BigInteger.valueOf(b)).mod(java.math.BigInteger.valueOf(m)).toLong()

    fun factorize(n0: Long): List<Pair<Long, Int>> {
        var n = abs(n0)
        val out = mutableListOf<Pair<Long, Int>>()
        var d = 2L
        while (d * d <= n) {
            var c = 0
            while (n % d == 0L) { n /= d; c++ }
            if (c > 0) out += d to c
            d += if (d == 2L) 1 else 2
        }
        if (n > 1) out += n to 1
        return out
    }

    fun isPrime(n: Long): Boolean = n >= 2 && factorize(n).let { it.size == 1 && it[0].second == 1 }

    /** Euler's totient via φ(n) = n Π(1 − 1/p). */
    fun phi(n: Long): Long {
        var r = n
        for ((p, _) in factorize(n)) r = r / p * (p - 1)
        return r
    }

    fun factorString(n: Long): String =
        factorize(n).joinToString(" × ") { (p, e) -> if (e == 1) "$p" else "$p${superscript(e)}" }

    fun superscript(n: Int): String = n.toString().map { "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString("")

    data class CrtResult(val x: Long?, val modulus: Long, val lines: List<String>)

    /** Chinese Remainder Theorem: x ≡ aᵢ (mod mᵢ), moduli pairwise coprime. */
    fun crt(a: List<Long>, m: List<Long>): CrtResult {
        val lines = mutableListOf<String>()
        for (i in m.indices) for (j in i + 1 until m.size)
            if (gcd(m[i], m[j]) != 1L) return CrtResult(null, 0, listOf("m${i + 1} = ${m[i]} and m${j + 1} = ${m[j]} are not coprime, so CRT does not apply directly."))
        val M = m.fold(1L) { acc, v -> acc * v }
        lines += "M = ${m.joinToString(" × ")} = $M"
        var x = 0L
        for (i in m.indices) {
            val Mi = M / m[i]
            val yi = modInverse(Mi, m[i])!!
            lines += "M${i + 1} = $M / ${m[i]} = $Mi,   y${i + 1} = $Mi⁻¹ mod ${m[i]} = $yi"
            x = (x + java.math.BigInteger.valueOf(a[i]).multiply(java.math.BigInteger.valueOf(Mi)).multiply(java.math.BigInteger.valueOf(yi)).mod(java.math.BigInteger.valueOf(M)).toLong()) % M
        }
        lines += "x = Σ aᵢ Mᵢ yᵢ mod M = " + m.indices.joinToString(" + ") { "${a[it]}·${M / m[it]}·${modInverse(M / m[it], m[it])}" } + "  (mod $M)"
        lines += "x ≡ $x (mod $M)"
        return CrtResult(x, M, lines)
    }

    /** Solve a x ≡ b (mod m). Returns explanation lines and solutions. */
    fun linearCongruence(a: Long, b: Long, m: Long): Pair<List<Long>, List<String>> {
        val lines = mutableListOf<String>()
        val g = gcd(a, m)
        lines += "d = gcd($a, $m) = $g"
        if (((b % g) + g) % g != 0L) {
            lines += "$g does not divide $b ⇒ no solution."
            return emptyList<Long>() to lines
        }
        lines += "$g | $b ⇒ exactly $g solution(s) modulo $m"
        val a1 = a / g; val b1 = b / g; val m1 = m / g
        if (g != 1L) lines += "Divide by $g: ${a1}x ≡ $b1 (mod $m1)"
        val inv = modInverse(a1, m1) ?: 0L
        lines += "Inverse of $a1 mod $m1 is $inv"
        val x0 = (((b1 % m1) + m1) % m1 * inv) % m1
        lines += "x ≡ $b1 × $inv ≡ $x0 (mod $m1)"
        val sols = (0 until g).map { x0 + it * m1 }
        lines += "Solutions mod $m: " + sols.joinToString(", ")
        return sols to lines
    }

    val formulas = listOf(
        "Division algorithm: a = bq + r, 0 ≤ r < b",
        "gcd(a, b) = gcd(b, a mod b)",
        "Bézout: gcd(a, b) = sa + tb for some integers s, t",
        "gcd(a, b) · lcm(a, b) = a · b",
        "a ≡ b (mod m) ⇔ m | (a − b)",
        "a⁻¹ mod m exists ⇔ gcd(a, m) = 1",
        "ax ≡ b (mod m) solvable ⇔ d = gcd(a, m) divides b; then d solutions",
        "Fermat: aᵖ⁻¹ ≡ 1 (mod p), p prime, p ∤ a",
        "Euler: a^φ(n) ≡ 1 (mod n) when gcd(a, n) = 1",
        "φ(n) = n Π (1 − 1/p) over primes p | n",
        "CRT: x = Σ aᵢ Mᵢ yᵢ (mod M), Mᵢ = M/mᵢ, yᵢ = Mᵢ⁻¹ mod mᵢ",
    )
}
