package com.shubham.engimaths.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(
    title: String,
    onBack: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { pad: PaddingValues ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
fun FormulaCard(title: String, lines: List<String>) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            lines.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Serif) }
        }
    }
}

@Composable
fun ExprField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    numeric: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Ascii),
        modifier = modifier,
    )
}

@Composable
fun ErrorText(msg: String?) {
    if (msg != null) Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun Mono(text: String, color: Color = Color.Unspecified, bold: Boolean = false) {
    Text(
        text, fontFamily = FontFamily.Monospace, fontSize = 14.sp, color = color,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
    )
}

@Composable
fun Tabs(titles: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    ScrollableTabRow(selectedTabIndex = selected, edgePadding = 0.dp) {
        titles.forEachIndexed { i, t -> Tab(selected = i == selected, onClick = { onSelect(i) }, text = { Text(t) }) }
    }
}

@Composable
fun ChipRow(options: List<String>, selected: String?, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { FilterChip(selected = it == selected, onClick = { onSelect(it) }, label = { Text(it) }) }
    }
}

/** A simple table; header row bold. Scrolls sideways if wide. */
@Composable
fun SimpleTable(header: List<String>, rows: List<List<String>>, highlightRow: Int = -1) {
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        Row { header.forEach { Cell(it, bold = true) } }
        rows.forEachIndexed { i, r ->
            Row(
                if (i == highlightRow) Modifier.background(MaterialTheme.colorScheme.primaryContainer) else Modifier
            ) { r.forEach { Cell(it) } }
        }
    }
}

@Composable
private fun Cell(text: String, bold: Boolean = false) {
    Box(
        Modifier
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) { Mono(text, bold = bold) }
}

/** 0/1 matrix as coloured cells. highlight cells are drawn in the accent colour. */
@Composable
fun BoolMatrix(labels: List<String>, m: Array<BooleanArray>, highlight: Set<Pair<Int, Int>> = emptySet()) {
    val cell = 34.dp
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        Row {
            Box(Modifier.size(cell))
            labels.forEach { Box(Modifier.size(cell), contentAlignment = Alignment.Center) { Mono(it, bold = true) } }
        }
        m.forEachIndexed { i, row ->
            Row {
                Box(Modifier.size(cell), contentAlignment = Alignment.Center) { Mono(labels[i], bold = true) }
                row.forEachIndexed { j, v ->
                    val bg = when {
                        (i to j) in highlight -> PlotColors.orange.copy(alpha = 0.55f)
                        v -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else -> Color.Transparent
                    }
                    Box(
                        Modifier
                            .size(cell)
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) { Mono(if (v) "1" else "0") }
                }
            }
        }
    }
}

@Composable
fun Legend(items: List<Pair<Color, String>>) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items.forEach { (c, s) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 16.dp, height = 4.dp).background(c))
                Spacer(Modifier.size(6.dp))
                Text(s, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun Gap(h: Int = 4) = Spacer(Modifier.height(h.dp))

// ---------------------------------------------------------------- worked solutions

/**
 * Shows a worked solution one step at a time (like a teacher revealing the board),
 * with "Next step" and "Show all" buttons.
 */
@Composable
fun StepsView(steps: List<com.shubham.engimaths.math.Step>, answer: String?) {
    var shown by androidx.compose.runtime.remember(steps) { androidx.compose.runtime.mutableIntStateOf(1) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        steps.take(shown).forEachIndexed { i, st ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Step ${i + 1} · ${st.title}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    st.lines.forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Serif)
                    }
                }
            }
        }
        if (shown < steps.size) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.Button(onClick = { shown++ }) { Text("Next step (${shown + 1}/${steps.size})") }
                androidx.compose.material3.OutlinedButton(onClick = { shown = steps.size }) { Text("Show all") }
            }
        } else if (answer != null) {
            AnswerCard(answer)
        }
    }
}

@Composable
fun AnswerCard(answer: String) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("Answer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(answer, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif)
        }
    }
}

@Composable
fun ProblemHeader(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
}

/** Parse a number the user typed; allows pi, fractions, sqrt(2) etc. */
fun num(text: String): Double? = try {
    com.shubham.engimaths.math.Expr.parse(text).eval(emptyMap()).takeIf { it.isFinite() }
} catch (e: Exception) { null }

@Composable
fun SolveButton(onClick: () -> Unit) {
    androidx.compose.material3.Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text("Solve step by step") }
}
