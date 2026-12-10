package com.shubham.engimaths.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shubham.engimaths.data.Module
import com.shubham.engimaths.data.Routes
import com.shubham.engimaths.data.Syllabus
import com.shubham.engimaths.ui.ComingSoonBody
import com.shubham.engimaths.ui.FormulaCard
import com.shubham.engimaths.ui.ScreenScaffold

@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    ScreenScaffold("EngiMaths", onBack = null) {
        Card(
            Modifier.fillMaxWidth().clickable { onOpen(Routes.PLOTTER) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.ShowChart, null, Modifier.size(36.dp))
                Column(Modifier.padding(start = 14.dp)) {
                    Text("Graph Plotter", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Plot up to 4 functions, pinch to zoom, tap to read values")
                }
            }
        }
        Syllabus.subjects.forEach { subject ->
            Text(
                "${subject.code} · ${subject.title}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            subject.modules.forEach { m ->
                ModuleCard(m) {
                    onOpen(if (m.id != null) "${Routes.MODULE}/${m.id}" else "${Routes.COMING_SOON}/${android.net.Uri.encode(m.title)}")
                }
            }
        }
    }
}

@Composable
private fun ModuleCard(m: Module, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${m.number}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 14.dp)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(m.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (m.problems.isEmpty()) m.blurb else "${m.problems.size} problem types · ${m.blurb}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** A module = a list of problem types (sections), plus its formula sheet. */
@Composable
fun ModuleScreen(id: String, onBack: () -> Unit, onProblem: (String) -> Unit) {
    val m = Syllabus.module(id)
    ScreenScaffold(m?.title ?: "Module", onBack) {
        if (m == null) { ComingSoonBody(); return@ScreenScaffold }
        Text("Pick the type of question you want to solve:", style = MaterialTheme.typography.bodyMedium)
        m.problems.forEachIndexed { i, p ->
            Card(Modifier.fillMaxWidth().clickable { onProblem(p.id) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${m.number}.${i + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(p.title, style = MaterialTheme.typography.titleMedium)
                        Text(p.blurb, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null)
                }
            }
        }
        if (m.formulas.isNotEmpty()) FormulaCard("Formula sheet", m.formulas)
    }
}

@Composable
fun ComingSoonScreen(name: String, onBack: () -> Unit) {
    ScreenScaffold(name, onBack) { ComingSoonBody() }
}
