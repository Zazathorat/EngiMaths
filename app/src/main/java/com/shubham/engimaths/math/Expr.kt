package com.shubham.engimaths.math

import kotlin.math.*

/**
 * A tiny expression parser for things students type, like:
 *   "3sin(2x) + e^(-t)"   "x^2 - 4x + 3"   "sqrt(1 - x^2)"   "pi/2"
 *
 * Supports + - * / ^, unary minus, implicit multiplication (2x, 3sin(x), (x+1)(x-1)),
 * constants pi and e, any single-letter or word variable (x, t, s, n...), and functions:
 * sin cos tan asin acos atan sinh cosh tanh exp ln log sqrt abs sign floor ceil u (unit step).
 */
class ParseException(message: String) : Exception(message)

sealed interface Expr {
    fun eval(vars: Map<String, Double>): Double

    data class Num(val v: Double) : Expr {
        override fun eval(vars: Map<String, Double>) = v
    }

    data class Var(val name: String) : Expr {
        override fun eval(vars: Map<String, Double>): Double =
            vars[name] ?: throw ParseException("Unknown variable '$name'")
    }

    data class Neg(val a: Expr) : Expr {
        override fun eval(vars: Map<String, Double>) = -a.eval(vars)
    }

    data class Bin(val op: Char, val a: Expr, val b: Expr) : Expr {
        override fun eval(vars: Map<String, Double>): Double {
            val x = a.eval(vars)
            val y = b.eval(vars)
            return when (op) {
                '+' -> x + y
                '-' -> x - y
                '*' -> x * y
                '/' -> x / y
                '^' -> x.pow(y)
                else -> throw ParseException("Bad operator $op")
            }
        }
    }

    data class Fn(val name: String, val arg: Expr) : Expr {
        override fun eval(vars: Map<String, Double>): Double {
            val x = arg.eval(vars)
            return when (name) {
                "sin" -> sin(x); "cos" -> cos(x); "tan" -> tan(x)
                "asin" -> asin(x); "acos" -> acos(x); "atan" -> atan(x)
                "sinh" -> sinh(x); "cosh" -> cosh(x); "tanh" -> tanh(x)
                "exp" -> exp(x); "ln" -> ln(x); "log" -> log10(x)
                "sqrt" -> sqrt(x); "abs" -> abs(x); "sign" -> sign(x)
                "floor" -> floor(x); "ceil" -> ceil(x)
                "u" -> if (x >= 0) 1.0 else 0.0
                else -> throw ParseException("Unknown function '$name'")
            }
        }
    }

    companion object {
        val FUNCTIONS = setOf(
            "sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh",
            "exp", "ln", "log", "sqrt", "abs", "sign", "floor", "ceil", "u"
        )

        fun parse(text: String): Expr = Parser(text).parseAll()

        /** Parse and turn into a one-variable function. */
        fun function(text: String, variable: String = "x"): (Double) -> Double {
            val e = parse(text)
            val names = e.variables()
            val bad = names - setOf(variable)
            if (bad.isNotEmpty()) throw ParseException("Use only '$variable' here (found ${bad.joinToString()})")
            val map = HashMap<String, Double>(2)
            return { v -> map[variable] = v; e.eval(map) }
        }
    }
}

fun Expr.variables(): Set<String> = when (this) {
    is Expr.Num -> emptySet()
    is Expr.Var -> setOf(name)
    is Expr.Neg -> a.variables()
    is Expr.Bin -> a.variables() + b.variables()
    is Expr.Fn -> arg.variables()
}

private class Parser(private val src: String) {
    private var i = 0

    fun parseAll(): Expr {
        if (src.isBlank()) throw ParseException("Empty expression")
        val e = parseSum()
        skipWs()
        if (i < src.length) throw ParseException("Unexpected '${src[i]}' at position ${i + 1}")
        return e
    }

    private fun skipWs() { while (i < src.length && src[i].isWhitespace()) i++ }
    private fun peek(): Char? { skipWs(); return if (i < src.length) src[i] else null }

    private fun parseSum(): Expr {
        var left = parseProduct()
        while (true) {
            val c = peek()
            if (c == '+' || c == '-') { i++; left = Expr.Bin(c, left, parseProduct()) } else return left
        }
    }

    private fun parseProduct(): Expr {
        var left = parseUnary()
        while (true) {
            val c = peek()
            when {
                c == '*' || c == '/' -> { i++; left = Expr.Bin(c, left, parseUnary()) }
                // implicit multiplication: 2x, 3sin(x), (x+1)(x-1), x y
                c != null && (c.isLetterOrDigit() || c == '(' || c == '.' || c == 'π') ->
                    left = Expr.Bin('*', left, parsePower())
                else -> return left
            }
        }
    }

    private fun parseUnary(): Expr {
        val c = peek()
        if (c == '-') { i++; return Expr.Neg(parseUnary()) }
        if (c == '+') { i++; return parseUnary() }
        return parsePower()
    }

    // right-associative: 2^3^2 = 2^9
    private fun parsePower(): Expr {
        val base = parseAtom()
        if (peek() == '^') {
            i++
            val exp = parseUnaryPowerOperand()
            return Expr.Bin('^', base, exp)
        }
        return base
    }

    private fun parseUnaryPowerOperand(): Expr {
        val c = peek()
        if (c == '-') { i++; return Expr.Neg(parseUnaryPowerOperand()) }
        return parsePower()
    }

    private fun parseAtom(): Expr {
        val c = peek() ?: throw ParseException("Expression ended too early")
        if (c == '(') {
            i++
            val e = parseSum()
            if (peek() != ')') throw ParseException("Missing ')'")
            i++
            return e
        }
        if (c == 'π') { i++; return Expr.Num(PI) }
        if (c.isDigit() || c == '.') {
            val start = i
            while (i < src.length && (src[i].isDigit() || src[i] == '.')) i++
            return Expr.Num(src.substring(start, i).toDoubleOrNull()
                ?: throw ParseException("Bad number '${src.substring(start, i)}'"))
        }
        if (c.isLetter()) {
            val start = i
            while (i < src.length && src[i].isLetter()) i++
            val word = src.substring(start, i)
            return wordToExpr(word, start)
        }
        throw ParseException("Unexpected '$c' at position ${i + 1}")
    }

    /** "pi", "e", function names, or variables. Splits glued words like "xsin" sensibly. */
    private fun wordToExpr(word: String, start: Int): Expr {
        val lower = word.lowercase()
        if (lower == "pi") return Expr.Num(PI)
        if (lower in Expr.FUNCTIONS && peek() == '(') {
            i++
            val arg = parseSum()
            if (peek() != ')') throw ParseException("Missing ')' after $word(")
            i++
            return Expr.Fn(lower, arg)
        }
        if (lower in Expr.FUNCTIONS) {
            // allow "sin x" / "sin2x" style: function applied to the next power term
            return Expr.Fn(lower, parsePower())
        }
        if (lower == "e") return Expr.Num(E)
        if (word.length == 1) return Expr.Var(word)
        // glued word like "xt" or "tsin" -> peel off first letter as variable / constant
        i = start + 1
        val first = word.substring(0, 1)
        return if (first == "e") Expr.Num(E) else Expr.Var(first)
    }
}

/** Nicely format a number for display. */
fun fmt(v: Double, digits: Int = 4): String {
    if (v.isNaN()) return "undefined"
    if (v.isInfinite()) return if (v > 0) "∞" else "-∞"
    if (abs(v) < 1e-10) return "0"
    val r = round(v)
    if (abs(v - r) < 1e-9 && abs(r) < 1e12) return r.toLong().toString()
    val s = "%.${digits}f".format(v).trimEnd('0').trimEnd('.')
    return if (s == "-0") "0" else s
}

/** Try to recognise a decimal as a simple fraction or multiple of π (for exam-style answers). */
fun pretty(v: Double): String {
    if (v.isNaN() || v.isInfinite()) return fmt(v)
    if (abs(v) < 1e-9) return "0"
    fraction(v)?.let { return it }
    surd(v)?.let { return it }
    val overPi = v / PI
    fraction(overPi)?.let { f ->
        return when (f) { "1" -> "π"; "-1" -> "-π"; else -> if (f.contains('/')) {
            val (n, d) = f.split('/'); "${if (n == "1") "" else if (n == "-1") "-" else n}π/$d"
        } else "${f}π" }
    }
    fraction(v / (PI * PI))?.let { f -> return piForm(f, "π²", true) }
    fraction(v * PI / sinh(PI))?.let { f -> if (f.length <= 6) return sinhForm(f, true) }
    fraction(v / sinh(PI))?.let { f -> if (f.length <= 6) return sinhForm(f, false) }
    fraction(v * PI)?.let { f -> return piForm(f, "π", false) }
    fraction(v * PI * PI)?.let { f -> return piForm(f, "π²", false) }
    return fmt(v)
}

/** f is "n" or "n/d". times=true → (n/d)·sym ; times=false → n/(d·sym). */
private fun piForm(f: String, sym: String, times: Boolean): String {
    val parts = f.split('/')
    val n = parts[0]; val d = parts.getOrNull(1)
    return if (times) {
        val num = when (n) { "1" -> sym; "-1" -> "-$sym"; else -> "$n$sym" }
        if (d == null) num else "$num/$d"
    } else {
        if (d == null) "$n/$sym" else "$n/($d$sym)"
    }
}

private fun fraction(v: Double): String? {
    for (d in 1..64) {
        val n = v * d
        val rn = round(n)
        if (abs(n - rn) < 1e-7 && abs(rn) < 1e6) {
            val g = gcdL(abs(rn.toLong()), d.toLong()).coerceAtLeast(1)
            val nn = rn.toLong() / g
            val dd = d / g
            return if (dd == 1L) "$nn" else "$nn/$dd"
        }
    }
    return null
}

private fun gcdL(a: Long, b: Long): Long = if (b == 0L) a else gcdL(b, a % b)

/** Recognise k·√m / d, e.g. √3/2, 2√5. */
private fun surd(v: Double): String? {
    val sq = v * v
    for (d in 1..12) {
        val n2 = sq * d * d
        val r = round(n2)
        if (abs(n2 - r) < 1e-6 && r >= 2 && r < 100000) {
            var m = r.toLong(); var k = 1L
            var f = 2L
            while (f * f <= m) { while (m % (f * f) == 0L) { m /= f * f; k *= f }; f++ }
            if (m == 1L) return null // perfect square: plain fraction handles it
            val g = gcdL(k, d.toLong())
            val kk = k / g; val dd = d / g
            val sign = if (v < 0) "-" else ""
            val num = (if (kk == 1L) "" else "$kk") + "√$m"
            return sign + if (dd == 1L) num else "$num/$dd"
        }
    }
    return null
}

private fun sinhForm(f: String, overPi: Boolean): String {
    val parts = f.split('/')
    var n = parts[0]; val d = parts.getOrNull(1)
    val neg = n.startsWith("-"); n = n.removePrefix("-")
    val num = (if (n == "1") "" else n) + "sinh π"
    val den = listOfNotNull(d, if (overPi) "π" else null).joinToString("")
    return (if (neg) "-" else "") + when {
        den.isEmpty() -> num
        den.length == 1 || den == "π" -> "$num/$den"
        else -> "$num/($den)"
    }
}
