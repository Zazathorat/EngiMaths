package com.shubham.engimaths.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Colours used for plotted curves, chosen to stay readable in light and dark mode. */
object PlotColors {
    val blue = Color(0xFF3B82F6)
    val orange = Color(0xFFF59E0B)
    val green = Color(0xFF10B981)
    val pink = Color(0xFFEC4899)
    val gray = Color(0xFF9CA3AF)
    val all = listOf(blue, orange, green, pink)
}

@Composable
fun EngiTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> darkColorScheme(primary = Color(0xFF8AB4F8), secondary = Color(0xFFFBBF24))
        else -> lightColorScheme(primary = Color(0xFF1D4ED8), secondary = Color(0xFFB45309))
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
