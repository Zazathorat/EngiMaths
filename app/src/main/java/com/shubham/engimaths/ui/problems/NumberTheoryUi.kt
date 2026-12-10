package com.shubham.engimaths.ui.problems

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.shubham.engimaths.math.NumberTheory
import com.shubham.engimaths.math.Step
import com.shubham.engimaths.ui.ErrorText
import com.shubham.engimaths.ui.ExprField
import com.shubham.engimaths.ui.PlotColors
import com.shubham.engimaths.ui.SectionCard
import com.shubham.engimaths.ui.SimpleTable
import com.shubham.engimaths.ui.SolveButton
import com.shubham.engimaths.ui.StepsView
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private fun String.long(): Long? = trim().toLongOrNull()

/** Inputs that are only read when the user presses Solve. */
@Composable
private fun Inputs(labels: List<String>, values: MutableList<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, l -> ExprField(values[i], { values[i] = it }, l, Modifier.weight(1f), numeric = true) }
    }
}

@Composable
private fun rememberInputs(vararg init: String) = remember { androidx.compose.runtime.mutableStateListOf(*init) }

// ------------------------------------------------------------------ GCD

@Composable
fun GcdProblem() {
    val v = rememberInputs("252", "198")
    var solved by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    SectionCard("Your numbers") {
        Inputs(listOf("a", "b"), v)
        SolveButton {
            val a = v[0].long(); val b = v[1].long()
            if (a == null || b == null || a <= 0 || b <= 0) { err = "Enter two positive whole numbers"; solved = null } else { err = null; solved = a to b }
        }
        ErrorText(err)
    }
    val (a, b) = solved ?: return
    val (g, steps) = NumberTheory.gcdSteps(a, b)
    StepsView(
        listOf(
            Step("Method", listOf("gcd(a, b) = gcd(b, a mod b). Keep dividing until the remainder is 0.")),
            Step("Divide repeatedly", steps.map { it.toString().replace("×", "×") }),
            Step("Read off the gcd", listOf("The last non-zero remainder is $g.", "gcd($a, $b) = $g", "lcm = ab / gcd = $a × $b / $g = ${NumberTheory.lcm(a, b)}")),
        ),
        "gcd($a, $b) = $g,  lcm = ${NumberTheory.lcm(a, b)}"
    )
    if (a <= 5000 && b <= 5000) SectionCard("Picture: tiling an $a × $b rectangle") {
        Text("Cut off the biggest squares you can, then repeat on what's left. The smallest square's side is the gcd — every step above is one colour.")
        EuclidTiles(a, b)
    }
}

@Composable
private fun EuclidTiles(a0: Long, b0: Long) {
    val outline = MaterialTheme.colorScheme.onSurface
    val big = maxOf(a0, b0).toFloat(); val small = minOf(a0, b0).toFloat()
    Canvas(Modifier.fillMaxWidth().aspectRatio((big / small).coerceIn(1f, 4f))) {
        val scale = min(size.width / big, size.height / small)
        var x = 0f; var y = 0f; var w = big; var h = small; var level = 0
        while (w > 0.5f && h > 0.5f && level < 12) {
            val c = PlotColors.all[level % PlotColors.all.size].copy(alpha = 0.55f)
            if (w >= h) {
                val n = (w / h).toInt()
                repeat(n) { k ->
                    drawRect(c, Offset((x + k * h) * scale, y * scale), Size(h * scale, h * scale))
                    drawRect(outline, Offset((x + k * h) * scale, y * scale), Size(h * scale, h * scale), style = Stroke(1.5f))
                }
                x += n * h; w -= n * h
            } else {
                val n = (h / w).toInt()
                repeat(n) { k ->
                    drawRect(c, Offset(x * scale, (y + k * w) * scale), Size(w * scale, w * scale))
                    drawRect(outline, Offset(x * scale, (y + k * w) * scale), Size(w * scale, w * scale), style = Stroke(1.5f))
                }
                y += n * w; h -= n * w
            }
            level++
        }
    }
}

// ------------------------------------------------------------------ Bézout

@Composable
fun BezoutProblem() {
    val v = rememberInputs("240", "46")
    var solved by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    SectionCard("Your numbers") {
        Inputs(listOf("a", "b"), v)
        SolveButton {
            val a = v[0].long(); val b = v[1].long()
            if (a == null || b == null || a <= 0 || b <= 0) { err = "Enter two positive whole numbers"; solved = null } else { err = null; solved = a to b }
        }
        ErrorText(err)
    }
    val (a, b) = solved ?: return
    val (s, t, rows) = NumberTheory.extendedEuclid(a, b)
    val g = rows[rows.size - 2].r
    val (_, div) = NumberTheory.gcdSteps(a, b)
    // back substitution text
    val back = mutableListOf<String>()
    if (div.size >= 2) {
        val rev = div.dropLast(1).reversed()
        back += "Rewrite each division as remainder = dividend − divisor × quotient:"
        rev.forEach { d -> back += "${d.r} = ${d.a} − ${d.b} × ${d.q}" }
        back += "Substitute upwards, starting from the last line, until only $a and $b remain."
    }
    StepsView(
        listOf(
            Step("Euclid's algorithm", div.map { it.toString() } + "gcd = $g"),
            Step("Back-substitution", back.ifEmpty { listOf("The gcd appears in the first step, so it's immediate.") }),
            Step("Table method (each row: r = s·a + t·b)", listOf("New row = (row two above) − q × (row above)")),
        ),
        "$g = ($s)·$a + ($t)·$b"
    )
    SectionCard("Extended Euclid table") {
        SimpleTable(
            listOf("r", "q", "s", "t"),
            rows.dropLast(1).map { listOf("${it.r}", it.q?.toString() ?: "", "${it.s}", "${it.t}") },
            highlightRow = rows.size - 2
        )
        Text("Check: $s × $a + $t × $b = ${s * a + t * b}")
    }
}

// ------------------------------------------------------------------ inverse

@Composable
fun InverseModProblem() {
    val v = rememberInputs("17", "43")
    var solved by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    SectionCard("Find a⁻¹ mod m") {
        Inputs(listOf("a", "m"), v)
        SolveButton {
            val a = v[0].long(); val m = v[1].long()
            if (a == null || m == null || m <= 1) { err = "Enter whole numbers with m > 1"; solved = null } else { err = null; solved = a to m }
        }
        ErrorText(err)
    }
    val (a, m) = solved ?: return
    val g = NumberTheory.gcd(a, m)
    val inv = NumberTheory.modInverse(a, m)
    val (s, t, _) = NumberTheory.extendedEuclid(((a % m) + m) % m, m)
    val steps = mutableListOf(Step("Does an inverse exist?", listOf("gcd($a, $m) = $g", if (g == 1L) "gcd = 1 ⇒ inverse exists" else "gcd ≠ 1 ⇒ no inverse exists")))
    if (inv != null) {
        steps += Step("Extended Euclid", listOf("1 = ($s)·${((a % m) + m) % m} + ($t)·$m", "Taking this mod $m: ($s)·$a ≡ 1 (mod $m)"))
        steps += Step("Make it positive", listOf("$s mod $m = $inv"))
        steps += Step("Check", listOf("$a × $inv = ${a * inv} = ${(a * inv) / m} × $m + ${(a * inv) % m} ≡ 1 (mod $m) ✓"))
    }
    StepsView(steps, if (inv != null) "$a⁻¹ ≡ $inv (mod $m)" else "No inverse: gcd($a, $m) = $g")
}

// ------------------------------------------------------------------ congruence

@Composable
fun CongruenceProblem() {
    val v = rememberInputs("6", "9", "15")
    var solved by remember { mutableStateOf<Triple<Long, Long, Long>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    SectionCard("Solve a·x ≡ b (mod m)") {
        Inputs(listOf("a", "b", "m"), v)
        SolveButton {
            val a = v[0].long(); val b = v[1].long(); val m = v[2].long()
            if (a == null || b == null || m == null || m <= 1) { err = "Enter whole numbers with m > 1"; solved = null } else { err = null; solved = Triple(a, b, m) }
        }
        ErrorText(err)
    }
    val (a, b, m) = solved ?: return
    val (sols, lines) = NumberTheory.linearCongruence(a, b, m)
    StepsView(
        if (sols.isEmpty()) listOf(Step("Check solvability", lines))
        else listOf(Step("Check solvability", lines.take(2)), Step("Reduce and use the inverse", lines.drop(2).dropLast(1)), Step("All solutions", lines.takeLast(1))),
        if (sols.isEmpty()) "No solution" else "x ≡ ${sols.joinToString(", ")} (mod $m)"
    )
    if (sols.isNotEmpty() && m <= 60) SectionCard("Clock picture") {
        Text("The arrows jump by $a each time around a clock of $m. Solutions (orange) are the x values where $a·x lands on ${((b % m) + m) % m}.")
        ModClock(m.toInt(), (0 until m.toInt()).map { (((a * it) % m + m) % m).toInt() }, sols.map { it.toInt() }.toSet())
    }
}

// ------------------------------------------------------------------ mod power

@Composable
fun ModPowProblem() {
    val v = rememberInputs("7", "222", "13")
    var solved by remember { mutableStateOf<Triple<Long, Long, Long>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    SectionCard("Find bᵉ mod m") {
        Inputs(listOf("base", "exponent", "mod"), v)
        SolveButton {
            val b = v[0].long(); val e = v[1].long(); val m = v[2].long()
            if (b == null || e == null || m == null || e < 0 || m <= 1) { err = "Whole numbers, exponent ≥ 0, mod > 1"; solved = null } else { err = null; solved = Triple(b, e, m) }
        }
        ErrorText(err)
    }
    val (b, e, m) = solved ?: return
    val (r, table) = NumberTheory.modPow(b, e, m)
    val steps = mutableListOf<Step>()
    if (NumberTheory.gcd(b, m) == 1L) {
        val ph = NumberTheory.phi(m)
        val prime = NumberTheory.isPrime(m)
        steps += Step(if (prime) "Fermat's little theorem" else "Euler's theorem", listOf(
            if (prime) "$m is prime and $m ∤ $b ⇒ $b^${m - 1} ≡ 1 (mod $m)" else "gcd($b, $m) = 1, φ($m) = $ph ⇒ $b^$ph ≡ 1 (mod $m)",
            "$e = $ph × ${e / ph} + ${e % ph}",
            "$b^$e = ($b^$ph)^${e / ph} · $b^${e % ph} ≡ 1 · $b^${e % ph} (mod $m)",
        ))
    }
    steps += Step("Repeated squaring", listOf(
        "Write $e in binary: ${java.lang.Long.toBinaryString(e)}",
        "Square $b again and again mod $m; multiply in the powers whose bit is 1 (table below).",
    ))
    steps += Step("Result", listOf("$b^$e ≡ $r (mod $m)"))
    StepsView(steps, "$b^$e ≡ $r (mod $m)")
    SectionCard("Squaring table") {
        SimpleTable(listOf("bit", "power", "$b^power mod $m", "running result"), table.map { listOf("${it.bit}", "${it.power}", "${it.square}", "${it.result}") })
    }
    if (m <= 60) SectionCard("Clock picture: powers of $b mod $m") {
        val seq = mutableListOf<Int>()
        var cur = 1L % m
        repeat(m.toInt() + 1) { seq += cur.toInt(); cur = (cur * (((b % m) + m) % m)) % m }
        val order = (1..m.toInt()).firstOrNull { seq[it] == seq[0] }
        Text("Start at green (b⁰ = 1) and follow the arrows. " + if (order != null) "The path repeats every $order step(s) — the order of $b." else "")
        ModClock(m.toInt(), seq, setOf(r.toInt()))
    }
}

@Composable
private fun ModClock(m: Int, seq: List<Int>, highlight: Set<Int>) {
    val fg = MaterialTheme.colorScheme.onSurface
    val paint = remember { Paint().apply { isAntiAlias = true; textAlign = Paint.Align.CENTER } }
    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
        val c = Offset(size.width / 2, size.height / 2)
        val rad = size.minDimension / 2 * 0.82f
        fun pos(k: Int): Offset {
            val ang = -PI / 2 + 2 * PI * k / m
            return Offset(c.x + rad * cos(ang).toFloat(), c.y + rad * sin(ang).toFloat())
        }
        drawCircle(fg.copy(alpha = 0.15f), rad, c, style = Stroke(2f))
        for (i in 0 until seq.size - 1) drawLine(PlotColors.blue.copy(alpha = 0.7f), pos(seq[i]), pos(seq[i + 1]), 4f)
        paint.textSize = if (m > 30) 22f else 30f
        for (k in 0 until m) {
            val p = pos(k)
            val hit = k in highlight
            drawCircle(if (hit) PlotColors.orange else fg.copy(alpha = 0.6f), if (hit) 14f else 6f, p)
            val lp = Offset(c.x + (p.x - c.x) * 1.12f, c.y + (p.y - c.y) * 1.12f)
            paint.color = (if (hit) PlotColors.orange else fg).toArgb()
            drawIntoCanvas { it.nativeCanvas.drawText("$k", lp.x, lp.y + 9f, paint) }
        }
        if (seq.isNotEmpty()) drawCircle(PlotColors.green, 12f, pos(seq[0]))
    }
}

// ------------------------------------------------------------------ CRT

@Composable
fun CrtProblem() {
    var aText by remember { mutableStateOf("2, 3, 2") }
    var mText by remember { mutableStateOf("3, 5, 7") }
    var solved by remember { mutableStateOf<Pair<List<Long>, List<Long>>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    SectionCard("x ≡ aᵢ (mod mᵢ)") {
        ExprField(aText, { aText = it }, "remainders a₁, a₂, … (comma separated)")
        ExprField(mText, { mText = it }, "moduli m₁, m₂, …")
        SolveButton {
            val a = aText.split(',').mapNotNull { it.long() }; val m = mText.split(',').mapNotNull { it.long() }
            if (a.isEmpty() || a.size != m.size || m.any { it <= 1 }) { err = "Same number of remainders and moduli, moduli > 1"; solved = null }
            else { err = null; solved = a to m }
        }
        ErrorText(err)
    }
    val (a, m) = solved ?: return
    val r = NumberTheory.crt(a, m)
    val x = r.x
    val steps = mutableListOf(Step("Check moduli are pairwise coprime", listOf(if (x != null) "All pairs have gcd 1 ✓" else r.lines.first())))
    if (x != null) {
        steps += Step("Compute M and each Mᵢ, yᵢ", r.lines.dropLast(2))
        steps += Step("Combine", r.lines.takeLast(2))
        steps += Step("Check", m.indices.map { i -> "$x mod ${m[i]} = ${x % m[i]}  (want ${((a[i] % m[i]) + m[i]) % m[i]}) ✓" })
    }
    StepsView(steps, if (x != null) "x ≡ $x (mod ${r.modulus})" else "CRT doesn't apply directly")
}

// ------------------------------------------------------------------ primes

@Composable
fun PrimeProblem() {
    val v = rememberInputs("360")
    var solved by remember { mutableStateOf<Long?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    SectionCard("Your number") {
        Inputs(listOf("n"), v)
        SolveButton { val n = v[0].long(); if (n == null || n < 2) { err = "Enter a whole number ≥ 2"; solved = null } else { err = null; solved = n } }
        ErrorText(err)
    }
    val n = solved ?: return
    val f = NumberTheory.factorize(n)
    val trial = mutableListOf<String>()
    var rest = n
    for ((p, e) in f) repeat(e) { trial += "$rest ÷ $p = ${rest / p}"; rest /= p }
    val tau = f.fold(1L) { acc, p -> acc * (p.second + 1) }
    StepsView(
        listOf(
            Step("Divide by primes", trial),
            Step("Prime factorisation", listOf("$n = ${NumberTheory.factorString(n)}", if (NumberTheory.isPrime(n)) "$n is prime" else "$n is composite")),
            Step("Euler's φ", listOf("φ(n) = n Π(1 − 1/p)", "φ($n) = $n" + f.joinToString("") { " × (1 − 1/${it.first})" } + " = ${NumberTheory.phi(n)}")),
            Step("Number of divisors", listOf("τ(n) = Π(eᵢ + 1) = " + f.joinToString(" × ") { "(${it.second}+1)" } + " = $tau")),
        ),
        "$n = ${NumberTheory.factorString(n)},  φ($n) = ${NumberTheory.phi(n)},  τ($n) = $tau"
    )
}
