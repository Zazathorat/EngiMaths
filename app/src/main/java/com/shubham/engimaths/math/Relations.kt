package com.shubham.engimaths.math

/** A relation R on a finite set A, stored as a boolean matrix. */
class Relation(val elements: List<String>, val m: Array<BooleanArray>) {
    val n get() = elements.size

    val pairs: List<Pair<String, String>>
        get() = buildList { for (i in 0 until n) for (j in 0 until n) if (m[i][j]) add(elements[i] to elements[j]) }

    fun isReflexive() = (0 until n).all { m[it][it] }
    fun isIrreflexive() = (0 until n).none { m[it][it] }
    fun isSymmetric() = (0 until n).all { i -> (0 until n).all { j -> !m[i][j] || m[j][i] } }
    fun isAsymmetric() = (0 until n).all { i -> (0 until n).all { j -> !(m[i][j] && m[j][i]) } }
    fun isAntisymmetric() = (0 until n).all { i -> (0 until n).all { j -> i == j || !(m[i][j] && m[j][i]) } }
    fun isTransitive(): Boolean {
        for (i in 0 until n) for (j in 0 until n) if (m[i][j]) for (k in 0 until n) if (m[j][k] && !m[i][k]) return false
        return true
    }
    fun isEquivalence() = isReflexive() && isSymmetric() && isTransitive()
    fun isPartialOrder() = isReflexive() && isAntisymmetric() && isTransitive()

    /** Counterexample text for a failed property, for explaining "why not". */
    fun why(prop: String): String? = when (prop) {
        "reflexive" -> (0 until n).firstOrNull { !m[it][it] }?.let { "(${elements[it]}, ${elements[it]}) ∉ R" }
        "symmetric" -> firstPair { i, j -> m[i][j] && !m[j][i] }?.let { (i, j) -> "(${elements[i]}, ${elements[j]}) ∈ R but (${elements[j]}, ${elements[i]}) ∉ R" }
        "antisymmetric" -> firstPair { i, j -> i != j && m[i][j] && m[j][i] }?.let { (i, j) -> "(${elements[i]}, ${elements[j]}) and (${elements[j]}, ${elements[i]}) both ∈ R" }
        "transitive" -> {
            var out: String? = null
            loop@ for (i in 0 until n) for (j in 0 until n) if (m[i][j]) for (k in 0 until n)
                if (m[j][k] && !m[i][k]) { out = "(${elements[i]}, ${elements[j]}), (${elements[j]}, ${elements[k]}) ∈ R but (${elements[i]}, ${elements[k]}) ∉ R"; break@loop }
            out
        }
        else -> null
    }

    private fun firstPair(p: (Int, Int) -> Boolean): Pair<Int, Int>? {
        for (i in 0 until n) for (j in 0 until n) if (p(i, j)) return i to j
        return null
    }

    fun inDegree(j: Int) = (0 until n).count { m[it][j] }
    fun outDegree(i: Int) = (0 until n).count { m[i][it] }

    /** Boolean product M ⊙ M  (paths of length 2). */
    fun square(): Relation = Relation(elements, Array(n) { i -> BooleanArray(n) { j -> (0 until n).any { k -> m[i][k] && m[k][j] } } })

    /** Warshall's algorithm: returns W0, W1, ..., Wn. Wn is the transitive closure. */
    fun warshall(): List<Array<BooleanArray>> {
        val steps = mutableListOf(Array(n) { m[it].copyOf() })
        for (k in 0 until n) {
            val prev = steps.last()
            steps += Array(n) { i -> BooleanArray(n) { j -> prev[i][j] || (prev[i][k] && prev[k][j]) } }
        }
        return steps
    }

    fun reflexiveClosure() = Relation(elements, Array(n) { i -> BooleanArray(n) { j -> m[i][j] || i == j } })
    fun symmetricClosure() = Relation(elements, Array(n) { i -> BooleanArray(n) { j -> m[i][j] || m[j][i] } })
    fun transitiveClosure() = Relation(elements, warshall().last())

    fun equivalenceClasses(): List<List<String>> {
        val seen = BooleanArray(n)
        val out = mutableListOf<List<String>>()
        for (i in 0 until n) if (!seen[i]) {
            val cls = (0 until n).filter { m[i][it] }
            cls.forEach { seen[it] = true }
            out += cls.map { elements[it] }
        }
        return out
    }

    companion object {
        /** Parse A = "1,2,3,4" and R = "(1,2),(2,3)" or "1 2, 2 3". */
        fun parse(setText: String, relText: String): Relation {
            val elems = setText.replace("{", "").replace("}", "").split(',', ' ', ';')
                .map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (elems.isEmpty()) throw ParseException("The set A is empty")
            if (elems.size > 12) throw ParseException("Keep A to 12 elements or fewer")
            val idx = elems.withIndex().associate { it.value to it.index }
            val m = Array(elems.size) { BooleanArray(elems.size) }
            val cleaned = relText.replace("{", "").replace("}", "").trim()
            if (cleaned.isNotEmpty()) {
                val pairRegex = Regex("""\(?\s*([^,()\s]+)\s*[, ]\s*([^,()\s]+)\s*\)?""")
                val chunks = if (cleaned.contains('(')) Regex("""\(([^)]*)\)""").findAll(cleaned).map { it.groupValues[1] }.toList()
                             else cleaned.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }
                for (c in chunks) {
                    val mt = pairRegex.matchEntire(c.trim()) ?: throw ParseException("Couldn't read pair '$c'")
                    val a = mt.groupValues[1]; val b = mt.groupValues[2]
                    val i = idx[a] ?: throw ParseException("'$a' is not in A")
                    val j = idx[b] ?: throw ParseException("'$b' is not in A")
                    m[i][j] = true
                }
            }
            return Relation(elems, m)
        }

        /** Build a relation from a rule like "a divides b", "a < b", "a+b even". */
        fun fromRule(setText: String, rule: String): Relation {
            val elems = setText.replace("{", "").replace("}", "").split(',', ' ')
                .map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            val nums = elems.map { it.toLongOrNull() ?: throw ParseException("Rules need a set of numbers") }
            val test: (Long, Long) -> Boolean = when (rule) {
                "a divides b" -> { a, b -> a != 0L && b % a == 0L }
                "a < b" -> { a, b -> a < b }
                "a ≤ b" -> { a, b -> a <= b }
                "a = b" -> { a, b -> a == b }
                "a + b even" -> { a, b -> (a + b) % 2 == 0L }
                "a − b divisible by 3" -> { a, b -> (a - b) % 3 == 0L }
                else -> throw ParseException("Unknown rule")
            }
            val m = Array(nums.size) { i -> BooleanArray(nums.size) { j -> test(nums[i], nums[j]) } }
            return Relation(elems, m)
        }

        val rules = listOf("a divides b", "a < b", "a ≤ b", "a = b", "a + b even", "a − b divisible by 3")
    }
}

val RELATION_FORMULAS = listOf(
        "Reflexive: (a, a) ∈ R ∀a  ⇔ diagonal of M_R all 1",
        "Symmetric: (a, b) ∈ R ⇒ (b, a) ∈ R  ⇔ M_R = M_Rᵀ",
        "Antisymmetric: (a,b),(b,a) ∈ R ⇒ a = b",
        "Transitive: (a,b),(b,c) ∈ R ⇒ (a,c) ∈ R  ⇔ M_R⊙M_R ≤ M_R",
        "Equivalence = reflexive + symmetric + transitive",
        "Partial order = reflexive + antisymmetric + transitive",
        "Paths of length 2: M_R ⊙ M_R (boolean product)",
        "Warshall: Wₖ[i][j] = Wₖ₋₁[i][j] ∨ (Wₖ₋₁[i][k] ∧ Wₖ₋₁[k][j])",
        "In-degree = column sum, out-degree = row sum of M_R",
    )
