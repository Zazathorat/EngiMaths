package com.shubham.engimaths.ui.problems

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.shubham.engimaths.math.Relation
import com.shubham.engimaths.math.Step
import com.shubham.engimaths.ui.BoolMatrix
import com.shubham.engimaths.ui.ChipRow
import com.shubham.engimaths.ui.ErrorText
import com.shubham.engimaths.ui.ExprField
import com.shubham.engimaths.ui.Legend
import com.shubham.engimaths.ui.Mono
import com.shubham.engimaths.ui.PlotColors
import com.shubham.engimaths.ui.SectionCard
import com.shubham.engimaths.ui.SimpleTable
import com.shubham.engimaths.ui.SolveButton
import com.shubham.engimaths.ui.StepsView
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Input card shared by every relations problem. Calls onSolved with the parsed relation. */
@Composable
private fun RelationInput(
    defaultSet: String = "1, 2, 3, 4",
    defaultRel: String = "(1,1), (1,2), (2,3), (3,4)",
    onSolved: (Relation?) -> Unit,
) {
    var setText by remember { mutableStateOf(defaultSet) }
    var relText by remember { mutableStateOf(defaultRel) }
    var rule by remember { mutableStateOf<String?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    SectionCard("Your relation R on A") {
        ExprField(setText, { setText = it }, "A = { … }")
        ExprField(relText, { relText = it; rule = null }, "R = (a,b), (c,d), …")
        Text("…or build R from a rule on A:")
        ChipRow(Relation.rules, rule) { rule = if (rule == it) null else it }
        SolveButton {
            try {
                val r = if (rule != null) Relation.fromRule(setText, rule!!) else Relation.parse(setText, relText)
                err = null; onSolved(r)
            } catch (e: Exception) { err = e.message; onSolved(null) }
        }
        ErrorText(err)
    }
}

private fun pairsStr(r: Relation) = "{ " + r.pairs.joinToString(", ") { "(${it.first},${it.second})" } + " }"

// ------------------------------------------------------------------ properties

@Composable
fun PropertiesProblem() {
    var r by remember { mutableStateOf<Relation?>(null) }
    RelationInput { r = it }
    val rel = r ?: return
    fun line(name: String, ok: Boolean, why: String?, test: String) =
        Step(name, listOf(test, if (ok) "✓ $name" else "✗ Not ${name.lowercase()}" + (why?.let { " — $it" } ?: "")))
    val eq = rel.isEquivalence(); val po = rel.isPartialOrder()
    StepsView(
        listOf(
            Step("Write R", listOf("R = ${pairsStr(rel)}")),
            line("Reflexive", rel.isReflexive(), rel.why("reflexive"), "Need (a, a) ∈ R for every a ∈ A (all 1s on the diagonal of M_R)."),
            line("Symmetric", rel.isSymmetric(), rel.why("symmetric"), "Need (b, a) ∈ R whenever (a, b) ∈ R (M_R = M_Rᵀ)."),
            line("Antisymmetric", rel.isAntisymmetric(), rel.why("antisymmetric"), "(a, b) and (b, a) both in R only if a = b."),
            line("Transitive", rel.isTransitive(), rel.why("transitive"), "(a, b), (b, c) ∈ R ⇒ (a, c) ∈ R."),
            Step("Conclusion", listOf(
                "Irreflexive: ${if (rel.isIrreflexive()) "yes" else "no"},  Asymmetric: ${if (rel.isAsymmetric()) "yes" else "no"}",
                when { eq -> "R is an equivalence relation"; po -> "R is a partial order"; else -> "R is neither an equivalence relation nor a partial order" }
            )),
        ),
        when { eq -> "Equivalence relation"; po -> "Partial order"; else -> "Neither equivalence nor partial order" }
    )
    SectionCard("Matrix and digraph") {
        BoolMatrix(rel.elements, rel.m)
        Digraph(rel, rel)
    }
}

// ------------------------------------------------------------------ digraph

@Composable
fun DigraphProblem() {
    var r by remember { mutableStateOf<Relation?>(null) }
    RelationInput { r = it }
    val rel = r ?: return
    StepsView(
        listOf(
            Step("Relation matrix", listOf("Row a, column b is 1 if (a, b) ∈ R, else 0. See the matrix below.")),
            Step("Draw the digraph", listOf("One vertex per element; an arrow a → b for each pair; a loop at a for (a, a).")),
            Step("Degrees", rel.elements.indices.map { "${rel.elements[it]}: in-degree ${rel.inDegree(it)} (column sum), out-degree ${rel.outDegree(it)} (row sum)" }),
        ),
        null
    )
    SectionCard("M_R") { BoolMatrix(rel.elements, rel.m) }
    SectionCard("Digraph") { Digraph(rel, rel) }
    SectionCard("Degrees") {
        SimpleTable(listOf("vertex", "in-degree", "out-degree"), rel.elements.indices.map { listOf(rel.elements[it], "${rel.inDegree(it)}", "${rel.outDegree(it)}") })
    }
}

// ------------------------------------------------------------------ closures

@Composable
fun ClosureProblem() {
    var r by remember { mutableStateOf<Relation?>(null) }
    var which by remember { mutableStateOf("Transitive") }
    RelationInput { r = it }
    val rel = r ?: return
    ChipRow(listOf("Reflexive", "Symmetric", "Transitive"), which) { which = it }
    val closed = when (which) {
        "Reflexive" -> rel.reflexiveClosure()
        "Symmetric" -> rel.symmetricClosure()
        else -> rel.transitiveClosure()
    }
    val added = closed.pairs - rel.pairs.toSet()
    val how = when (which) {
        "Reflexive" -> "Add (a, a) for every a ∈ A:  R ∪ Δ"
        "Symmetric" -> "Add (b, a) for every (a, b) ∈ R:  R ∪ R⁻¹"
        else -> "Use Warshall's algorithm (see its own section for each W step), or keep adding (a, c) whenever (a, b), (b, c) are present."
    }
    StepsView(
        listOf(
            Step("Rule", listOf(how)),
            Step("Pairs to add", listOf(if (added.isEmpty()) "Nothing — R already has this property." else added.joinToString(", ") { "(${it.first},${it.second})" })),
            Step("$which closure", listOf("R* = ${pairsStr(closed)}")),
        ),
        "R* = ${pairsStr(closed)}"
    )
    val highlight = closed.elements.indices.flatMap { i -> closed.elements.indices.filter { j -> closed.m[i][j] && !rel.m[i][j] }.map { i to it } }.toSet()
    SectionCard("Matrix of the closure (new 1s in orange)") { BoolMatrix(closed.elements, closed.m, highlight) }
    SectionCard("Digraph (new edges in orange)") {
        Digraph(rel, closed)
        Legend(listOf(PlotColors.blue to "edge in R", PlotColors.orange to "added by closure"))
    }
}

// ------------------------------------------------------------------ Warshall

@Composable
fun WarshallProblem() {
    var r by remember { mutableStateOf<Relation?>(null) }
    var k by remember { mutableFloatStateOf(0f) }
    RelationInput { r = it; k = 0f }
    val rel = r ?: return
    val steps = remember(rel) { rel.warshall() }
    val workSteps = (1..rel.n).map { s ->
        val prev = steps[s - 1]; val cur = steps[s]
        val kk = rel.elements[s - 1]
        val col = rel.elements.indices.filter { prev[it][s - 1] }.map { rel.elements[it] }
        val row = rel.elements.indices.filter { prev[s - 1][it] }.map { rel.elements[it] }
        val add = rel.elements.indices.flatMap { i -> rel.elements.indices.filter { j -> cur[i][j] && !prev[i][j] }.map { "(${rel.elements[i]},${rel.elements[it]})" } }
        Step("W$s  (k = $kk)", listOf(
            "Column $kk of W${s - 1} has 1s in rows: ${col.joinToString(", ").ifEmpty { "none" }}",
            "Row $kk of W${s - 1} has 1s in columns: ${row.joinToString(", ").ifEmpty { "none" }}",
            "Put 1 at every (row, column) pair from those lists" + if (add.isEmpty()) " — nothing new." else ": new " + add.joinToString(", "),
        ))
    }
    StepsView(listOf(Step("W₀ = M_R", listOf("Start with the relation matrix."))) + workSteps, "Transitive closure = ${pairsStr(rel.transitiveClosure())}")

    val step = k.toInt().coerceIn(0, steps.size - 1)
    val prev = steps[(step - 1).coerceAtLeast(0)]
    val added = buildSet { if (step > 0) for (i in prev.indices) for (j in prev.indices) if (steps[step][i][j] && !prev[i][j]) add(i to j) }
    SectionCard("Matrix at each step") {
        Mono(if (step == 0) "W₀ = M_R" else "W$step  (k = ${rel.elements[step - 1]})", bold = true)
        BoolMatrix(rel.elements, steps[step], highlight = added)
        Slider(k, { k = it }, valueRange = 0f..rel.n.toFloat(), steps = (rel.n - 1).coerceAtLeast(0))
        Text("Slide to move through W₀ … W${rel.n}. Orange = 1s added at this step.")
    }
}

// ------------------------------------------------------------------ paths of length 2

@Composable
fun PathsProblem() {
    var r by remember { mutableStateOf<Relation?>(null) }
    RelationInput { r = it }
    val rel = r ?: return
    val sq = rel.square()
    val lines = sq.pairs.map { (a, c) ->
        val i = rel.elements.indexOf(a); val j = rel.elements.indexOf(c)
        val via = rel.elements.indices.filter { rel.m[i][it] && rel.m[it][j] }.map { rel.elements[it] }
        "$a → ${via.first()} → $c" + if (via.size > 1) "  (also via ${via.drop(1).joinToString(", ")})" else ""
    }
    StepsView(
        listOf(
            Step("Boolean product", listOf("M_R² [i][j] = OR over k of (M_R[i][k] AND M_R[k][j])", "A 1 means there's a path of length 2 from i to j.")),
            Step("Paths found", lines.ifEmpty { listOf("No paths of length 2.") }),
        ),
        "R² = ${pairsStr(sq)}"
    )
    SectionCard("M_R ⊙ M_R") { BoolMatrix(rel.elements, sq.m) }
    SectionCard("Digraph of R") { Digraph(rel, rel) }
}

// ------------------------------------------------------------------ equivalence classes

@Composable
fun EquivalenceProblem() {
    var r by remember { mutableStateOf<Relation?>(null) }
    RelationInput("1, 2, 3, 4, 5, 6", "(1,1),(2,2),(3,3),(4,4),(5,5),(6,6),(1,4),(4,1),(2,5),(5,2),(3,6),(6,3)") { r = it }
    val rel = r ?: return
    val ok = rel.isEquivalence()
    val steps = mutableListOf(
        Step("Check it is an equivalence relation", listOf(
            "Reflexive: ${if (rel.isReflexive()) "✓" else "✗ " + rel.why("reflexive")}",
            "Symmetric: ${if (rel.isSymmetric()) "✓" else "✗ " + rel.why("symmetric")}",
            "Transitive: ${if (rel.isTransitive()) "✓" else "✗ " + rel.why("transitive")}",
        ))
    )
    if (ok) {
        val classes = rel.equivalenceClasses()
        steps += Step("Find each class [a] = { x : (a, x) ∈ R }", rel.elements.map { a ->
            val i = rel.elements.indexOf(a)
            "[$a] = { " + rel.elements.indices.filter { rel.m[i][it] }.joinToString(", ") { rel.elements[it] } + " }"
        })
        steps += Step("Partition", listOf("Distinct classes: " + classes.joinToString("  ") { "{${it.joinToString(", ")}}" }, "They are disjoint and cover A — a partition of A."))
    }
    StepsView(steps, if (ok) "A/R = { " + rel.equivalenceClasses().joinToString(", ") { "{${it.joinToString(", ")}}" } + " }" else "Not an equivalence relation, so no classes")
    SectionCard("Digraph — each class is a cluster of mutually connected vertices") { Digraph(rel, rel) }
}

// ------------------------------------------------------------------ digraph drawing

/** Vertices on a circle; arrows for pairs; loops for (a, a). Edges only in `closed` are orange. */
@Composable
fun Digraph(r: Relation, closed: Relation) {
    val fg = MaterialTheme.colorScheme.onSurface
    val nodeFill = MaterialTheme.colorScheme.primaryContainer
    val paint = remember { Paint().apply { isAntiAlias = true; textAlign = Paint.Align.CENTER; textSize = 34f } }
    Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
        val n = r.n
        val c = Offset(size.width / 2, size.height / 2)
        val rad = size.minDimension / 2 * 0.70f
        val nodeR = 30f
        fun pos(i: Int): Offset {
            if (n == 1) return c
            val ang = -PI / 2 + 2 * PI * i / n
            return Offset(c.x + rad * cos(ang).toFloat(), c.y + rad * sin(ang).toFloat())
        }
        for (i in 0 until n) for (j in 0 until n) {
            if (!closed.m[i][j]) continue
            val color = if (r.m[i][j]) PlotColors.blue else PlotColors.orange
            if (i == j) {
                val p = pos(i)
                val dir = if (n == 1) Offset(0f, -1f) else (p - c) / hypot(p.x - c.x, p.y - c.y)
                drawCircle(color, nodeR * 0.9f, p + dir * (nodeR * 1.6f), style = Stroke(4f))
            } else {
                arrow(pos(i), pos(j), color, nodeR, bend = if (closed.m[j][i]) 0.18f else 0f)
            }
        }
        for (i in 0 until n) {
            val p = pos(i)
            drawCircle(nodeFill, nodeR, p)
            drawCircle(fg, nodeR, p, style = Stroke(3f))
            paint.color = fg.toArgb()
            drawIntoCanvas { it.nativeCanvas.drawText(r.elements[i], p.x, p.y + 12f, paint) }
        }
    }
}

private fun DrawScope.arrow(from: Offset, to: Offset, color: Color, nodeR: Float, bend: Float) {
    val d = to - from
    val len = hypot(d.x, d.y)
    if (len < 1f) return
    val u = d / len
    val normal = Offset(-u.y, u.x)
    val mid = (from + to) / 2f + normal * (len * bend)
    fun edge(p: Offset, toward: Offset): Offset {
        val v = toward - p; val l = hypot(v.x, v.y)
        return if (l < 1f) p else p + v / l * nodeR
    }
    val s = edge(from, mid); val e = edge(to, mid)
    drawPath(Path().apply { moveTo(s.x, s.y); quadraticTo(mid.x, mid.y, e.x, e.y) }, color, style = Stroke(4f))
    val hv = e - mid; val hl = hypot(hv.x, hv.y)
    if (hl < 1f) return
    val ang = atan2(hv.y / hl, hv.x / hl)
    val head = 22f
    val left = Offset(e.x - head * cos(ang - 0.45f), e.y - head * sin(ang - 0.45f))
    val right = Offset(e.x - head * cos(ang + 0.45f), e.y - head * sin(ang + 0.45f))
    drawPath(Path().apply { moveTo(e.x, e.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close() }, color)
}
