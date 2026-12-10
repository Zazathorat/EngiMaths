package com.shubham.engimaths.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.shubham.engimaths.ui.screens.HomeScreen
import com.shubham.engimaths.ui.screens.ModuleScreen
import com.shubham.engimaths.ui.screens.PlotterScreen
import com.shubham.engimaths.ui.screens.ProblemScreen

/**
 * Design previews for Android Studio's Preview pane (Split / Design view).
 * Open this file and click "Build & Refresh" to see every screen side by side.
 * These are only for the editor — they are not part of the app's navigation.
 */

private const val W = 411
private const val H = 891

@Preview(name = "Home", showBackground = true, widthDp = W, heightDp = H)
@Composable
fun PreviewHome() = EngiTheme { HomeScreen(onOpen = {}) }

@Preview(name = "Home · dark", showBackground = true, widthDp = W, heightDp = H, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewHomeDark() = EngiTheme { HomeScreen(onOpen = {}) }

@Preview(name = "Module · Laplace", showBackground = true, widthDp = W, heightDp = H)
@Composable
fun PreviewLaplaceModule() = EngiTheme { ModuleScreen("laplace", onBack = {}, onProblem = {}) }

@Preview(name = "Problem · L{e^(at) tⁿ f(t)}", showBackground = true, widthDp = W, heightDp = H)
@Composable
fun PreviewLaplaceCombo() = EngiTheme { ProblemScreen("laplace.combo", onBack = {}) }

@Preview(name = "Problem · Fourier full range", showBackground = true, widthDp = W, heightDp = H)
@Composable
fun PreviewFourier() = EngiTheme { ProblemScreen("fourier.full", onBack = {}) }

@Preview(name = "Problem · Relations properties", showBackground = true, widthDp = W, heightDp = H)
@Composable
fun PreviewRelations() = EngiTheme { ProblemScreen("rel.properties", onBack = {}) }

@Preview(name = "Problem · Eigenvalues", showBackground = true, widthDp = W, heightDp = H)
@Composable
fun PreviewEigen() = EngiTheme { ProblemScreen("mat.eigen", onBack = {}) }

@Preview(name = "Graph plotter", showBackground = true, widthDp = W, heightDp = H)
@Composable
fun PreviewPlotter() = EngiTheme { PlotterScreen(onBack = {}) }

@Preview(name = "Worked steps", showBackground = true, widthDp = W)
@Composable
fun PreviewSteps() = EngiTheme {
    StepsView(
        listOf(
            com.shubham.engimaths.math.Step("Standard transform", listOf("L{sin 3t} = 3/(s² + 9)")),
            com.shubham.engimaths.math.Step("Multiplication by t", listOf("L{t sin 3t} = 6s/(s² + 9)²")),
        ),
        "6(s + 2)/((s + 2)² + 9)²"
    )
}
