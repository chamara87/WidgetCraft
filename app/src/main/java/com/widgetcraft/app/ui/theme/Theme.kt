package com.widgetcraft.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ExecutiveDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF071324),
    primaryContainer = Color(0xFF17253D),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    tertiary = Color(0xFF34D399),
    background = Color(0xFF0B0E14),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF121721),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1A2230),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF252E3F)
)

@Composable
fun WidgetCraftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ExecutiveDarkColorScheme,
        content = content
    )
}
