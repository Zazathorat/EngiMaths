package com.shubham.engimaths.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.shubham.engimaths.data.Syllabus
import com.shubham.engimaths.math.FourierProblems
import com.shubham.engimaths.ui.ComingSoonBody
import com.shubham.engimaths.ui.ScreenScaffold
import com.shubham.engimaths.ui.problems.BezoutProblem
import com.shubham.engimaths.ui.problems.ClosureProblem
import com.shubham.engimaths.ui.problems.CongruenceProblem
import com.shubham.engimaths.ui.problems.ConvolutionProblem
import com.shubham.engimaths.ui.problems.CrtProblem
import com.shubham.engimaths.ui.problems.DigraphProblem
import com.shubham.engimaths.ui.problems.DivByTProblem
import com.shubham.engimaths.ui.problems.EigenProblem
import com.shubham.engimaths.ui.problems.CayleyProblem
import com.shubham.engimaths.ui.problems.EquivalenceProblem
import com.shubham.engimaths.ui.problems.FourierProblem
import com.shubham.engimaths.ui.problems.GcdProblem
import com.shubham.engimaths.ui.problems.InverseLaplaceProblem
import com.shubham.engimaths.ui.problems.InverseModProblem
import com.shubham.engimaths.ui.problems.LaplaceComboProblem
import com.shubham.engimaths.ui.problems.LaplaceNumericProblem
import com.shubham.engimaths.ui.problems.ModPowProblem
import com.shubham.engimaths.ui.problems.OdeProblem
import com.shubham.engimaths.ui.problems.PathsProblem
import com.shubham.engimaths.ui.problems.PrimeProblem
import com.shubham.engimaths.ui.problems.PropertiesProblem
import com.shubham.engimaths.ui.problems.ShiftVisualiserProblem
import com.shubham.engimaths.ui.problems.TransformProblem
import com.shubham.engimaths.ui.problems.WarshallProblem

/** Opens the solver for one problem type. Add new problem ids here. */
@Composable
fun ProblemScreen(id: String, onBack: () -> Unit) {
    val p = Syllabus.problem(id)
    ScreenScaffold(p?.title ?: "Problem", onBack) {
        if (p != null) Text(p.blurb, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        when (id) {
            "laplace.combo" -> LaplaceComboProblem(evaluate = false)
            "laplace.integral" -> LaplaceComboProblem(evaluate = true)
            "laplace.divt" -> DivByTProblem()
            "laplace.inverse" -> InverseLaplaceProblem()
            "laplace.convolution" -> ConvolutionProblem()
            "laplace.ode" -> OdeProblem()
            "laplace.numeric" -> LaplaceNumericProblem()
            "laplace.shift" -> ShiftVisualiserProblem()

            "fourier.full" -> FourierProblem(FourierProblems.Kind.FULL)
            "fourier.cosine" -> FourierProblem(FourierProblems.Kind.COSINE)
            "fourier.sine" -> FourierProblem(FourierProblems.Kind.SINE)

            "nt.gcd" -> GcdProblem()
            "nt.bezout" -> BezoutProblem()
            "nt.inverse" -> InverseModProblem()
            "nt.congruence" -> CongruenceProblem()
            "nt.modpow" -> ModPowProblem()
            "nt.crt" -> CrtProblem()
            "nt.prime" -> PrimeProblem()

            "rel.properties" -> PropertiesProblem()
            "rel.digraph" -> DigraphProblem()
            "rel.closure" -> ClosureProblem()
            "rel.warshall" -> WarshallProblem()
            "rel.paths" -> PathsProblem()
            "rel.equivalence" -> EquivalenceProblem()

            "mat.eigen" -> EigenProblem()
            "mat.cayley" -> CayleyProblem()
            "mat.visual" -> TransformProblem()

            else -> ComingSoonBody()
        }
    }
}
