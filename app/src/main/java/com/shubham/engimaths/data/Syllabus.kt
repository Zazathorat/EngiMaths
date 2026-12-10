package com.shubham.engimaths.data

import com.shubham.engimaths.math.Fourier
import com.shubham.engimaths.math.NumberTheory
import com.shubham.engimaths.math.RELATION_FORMULAS

object Routes {
    const val HOME = "home"
    const val PLOTTER = "plotter"
    const val MODULE = "module"     // module/{id}
    const val PROBLEM = "problem"   // problem/{id}
    const val COMING_SOON = "soon"  // soon/{name}
}

/** One type of question the user can solve inside a module. */
data class Problem(val id: String, val title: String, val blurb: String)

data class Module(
    val id: String?,           // null = not built yet
    val number: Int,
    val title: String,
    val blurb: String,
    val problems: List<Problem> = emptyList(),
    val formulas: List<String> = emptyList(),
)

data class Subject(val code: String, val title: String, val modules: List<Module>)

/**
 * The whole app is driven from here.
 * To add a module: add a Module with its problems, then handle each problem id in ui/screens/ProblemScreen.kt.
 */
object Syllabus {
    private val laplace = Module(
        "laplace", 1, "Laplace Transform", "Forward, inverse, convolution, ODEs",
        listOf(
            Problem("laplace.combo", "L{ k·e^(at)·tⁿ·f(t) }", "First shifting + multiplication by t, e.g. L{t e^(−2t) sin 3t}"),
            Problem("laplace.integral", "Evaluate ∫₀^∞ e^(−pt) f(t) dt", "Integrals solved using Laplace transforms"),
            Problem("laplace.divt", "L{ f(t)/t }", "Division by t, e.g. L{(1 − cos 2t)/t}"),
            Problem("laplace.inverse", "Inverse Laplace (partial fractions)", "Any proper fraction, also with e^(−as)"),
            Problem("laplace.convolution", "Inverse by convolution", "L⁻¹{G(s)·H(s)} = ∫₀ᵗ g(u) h(t − u) du"),
            Problem("laplace.ode", "Solve ODE by Laplace", "y″ + ay′ + by = r(t) with initial conditions"),
            Problem("laplace.numeric", "Check any answer numerically", "Type any f(t) and get F(s) at a value of s"),
            Problem("laplace.shift", "Visualise shifting theorems", "See e^(at)f(t) and f(t − a)u(t − a)"),
        ),
        listOf(
            "L{1} = 1/s,  L{tⁿ} = n!/sⁿ⁺¹,  L{e^(at)} = 1/(s − a)",
            "L{sin at} = a/(s² + a²),  L{cos at} = s/(s² + a²)",
            "L{sinh at} = a/(s² − a²),  L{cosh at} = s/(s² − a²)",
            "First shifting: L{e^(at) f(t)} = F(s − a)",
            "Second shifting: L{f(t − a) u(t − a)} = e^(−as) F(s)",
            "L{tⁿ f(t)} = (−1)ⁿ dⁿF/dsⁿ,  L{f(t)/t} = ∫ₛ^∞ F(s) ds",
            "L{f′} = sF − f(0),  L{f″} = s²F − s f(0) − f′(0)",
            "Convolution: L⁻¹{F·G} = ∫₀ᵗ f(u) g(t − u) du",
        )
    )

    private val fourier = Module(
        "fourier", 2, "Fourier Series", "Full range, half-range, deductions",
        listOf(
            Problem("fourier.full", "Full-range Fourier series", "Any interval (c, c + 2l), piecewise allowed"),
            Problem("fourier.cosine", "Half-range cosine series", "On (0, l), even extension"),
            Problem("fourier.sine", "Half-range sine series", "On (0, l), odd extension"),
        ),
        Fourier.formulas
    )

    private val numberTheory = Module(
        "number", 4, "Number Theory", "Euclid, inverses, congruences, CRT",
        listOf(
            Problem("nt.gcd", "GCD by Euclid's algorithm", "With the square-tiling picture"),
            Problem("nt.bezout", "Extended Euclid / Bézout", "Express gcd as sa + tb"),
            Problem("nt.inverse", "Multiplicative inverse mod m", "a⁻¹ mod m"),
            Problem("nt.congruence", "Solve ax ≡ b (mod m)", "Linear congruences, all solutions"),
            Problem("nt.modpow", "Modular exponentiation", "Repeated squaring + Fermat/Euler shortcut"),
            Problem("nt.crt", "Chinese Remainder Theorem", "System of congruences"),
            Problem("nt.prime", "Prime factors & Euler φ", "Factorisation, φ(n), number of divisors"),
        ),
        NumberTheory.formulas
    )

    private val relations = Module(
        "relations", 5, "Relations & Digraphs", "Properties, closures, Warshall",
        listOf(
            Problem("rel.properties", "Check properties of a relation", "Reflexive, symmetric, transitive… with reasons"),
            Problem("rel.digraph", "Matrix & digraph", "M_R, digraph, in/out-degree"),
            Problem("rel.closure", "Closures", "Reflexive, symmetric, transitive closure"),
            Problem("rel.warshall", "Warshall's algorithm", "Step-by-step W₀ … Wₙ"),
            Problem("rel.paths", "Paths of length 2", "M_R ⊙ M_R"),
            Problem("rel.equivalence", "Equivalence classes / partition", "Classes of an equivalence relation"),
        ),
        RELATION_FORMULAS
    )

    private val matrices = Module(
        "matrices", 1, "Matrices & Eigenvalues", "Characteristic equation, eigenvectors, Cayley–Hamilton",
        listOf(
            Problem("mat.eigen", "Eigenvalues & eigenvectors", "Characteristic equation, eigenvectors, diagonalisable?"),
            Problem("mat.cayley", "Cayley–Hamilton: verify & find A⁻¹", "A⁻¹ from the characteristic equation"),
            Problem("mat.visual", "See a 2×2 transformation", "Grid, unit circle and eigen-directions"),
        ),
        listOf(
            "Σλ = trace(A),  Πλ = |A|",
            "Eigenvalues of A⁻¹ are 1/λ, of Aᵏ are λᵏ, of kA are kλ",
            "Triangular / diagonal A: eigenvalues are the diagonal entries",
            "Symmetric A: real eigenvalues, orthogonal eigenvectors",
            "Diagonalisable ⇔ n independent eigenvectors; then D = P⁻¹AP",
            "Cayley–Hamilton: A satisfies its own characteristic equation",
        )
    )

    val subjects = listOf(
        Subject(
            "EM-III", "Engineering Mathematics III",
            listOf(
                laplace, fourier,
                Module(null, 3, "Module 3", "Add once the syllabus is in"),
                numberTheory, relations,
                Module(null, 6, "Module 6", "Add once the syllabus is in"),
            )
        ),
        Subject(
            "EM-IV", "Engineering Mathematics IV",
            listOf(matrices, Module(null, 2, "More modules", "Add once the syllabus is in"))
        ),
    )

    fun module(id: String): Module? = subjects.flatMap { it.modules }.firstOrNull { it.id == id }
    fun problem(id: String): Problem? = subjects.flatMap { it.modules }.flatMap { it.problems }.firstOrNull { it.id == id }
}
