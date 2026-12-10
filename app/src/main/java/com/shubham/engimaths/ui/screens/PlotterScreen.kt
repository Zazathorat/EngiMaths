package com.shubham.engimaths.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.shubham.engimaths.math.Expr
import com.shubham.engimaths.ui.ChipRow
import com.shubham.engimaths.ui.ErrorText
import com.shubham.engimaths.ui.ExprField
import com.shubham.engimaths.ui.FormulaCard
import com.shubham.engimaths.ui.GraphCanvas
import com.shubham.engimaths.ui.PlotColors
import com.shubham.engimaths.ui.PlotSeries
import com.shubham.engimaths.ui.ScreenScaffold
import com.shubham.engimaths.ui.rememberGraphState

private val presets = mapOf(
    "sin & cos" to listOf("sin(x)", "cos(x)", "", ""),
    "Exponentials" to listOf("e^x", "e^(-x)", "cosh(x)", "sinh(x)"),
    "Parabolas" to listOf("x^2", "x^2 - 4x + 3", "-(x-1)^2 + 2", ""),
    "Unit step" to listOf("u(x)", "u(x-2)", "(x-2)u(x-2)", ""),
    "Damped wave" to listOf("e^(-0.3x) sin(3x)", "e^(-0.3x)", "-e^(-0.3x)", ""),
)

@Composable
fun PlotterScreen(onBack: () -> Unit) {
    val texts = remember { mutableStateListOf("sin(x)", "x^2/4 - 1", "", "") }
    val graph = rememberGraphState(-7.0, 7.0, -4.0, 4.0)

    val parsed = texts.map { t ->
        if (t.isBlank()) null to null
        else try { Expr.function(t, "x") to null } catch (e: Exception) { null to (e.message ?: "Can't read this") }
    }

    ScreenScaffold("Graph Plotter", onBack) {
        GraphCanvas(
            graph,
            parsed.mapIndexedNotNull { i, (f, _) -> f?.let { PlotSeries(it, PlotColors.all[i]) } },
            height = 340.dp
        )
        Text("Pinch to zoom · drag to move · tap to read y-values")
        ChipRow(presets.keys.toList(), null) { key ->
            presets[key]?.forEachIndexed { i, s -> texts[i] = s }
            graph.reset()
        }
        texts.forEachIndexed { i, t ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(PlotColors.all[i]))
                ExprField(t, { texts[i] = it }, "f${i + 1}(x)", Modifier.fillMaxWidth())
            }
            ErrorText(parsed[i].second)
        }
        FormulaCard(
            "How to type",
            listOf(
                "Powers: x^2, e^(-x)   ·   Roots: sqrt(x)",
                "Multiply without *: 2x, 3sin(2x), (x+1)(x-1)",
                "Functions: sin cos tan sinh cosh tanh exp ln log abs",
                "Constants: pi (or π), e   ·   Unit step: u(x - a)",
            )
        )
    }
}
