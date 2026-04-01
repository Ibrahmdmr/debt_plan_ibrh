package com.debt.plan.ibrh.foreign.name.ui.thema

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E6B6A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6F3F2),
    onPrimaryContainer = Color(0xFF072F2F),

    secondary = Color(0xFF2E7D7C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8EEED),
    onSecondaryContainer = Color(0xFF0A3B3A),

    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF0F172A),

    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),

    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF334155),

    outline = Color(0xFFE2E8F0),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF74D1CF),
    onPrimary = Color(0xFF062E2D),
    primaryContainer = Color(0xFF0A3C3B),
    onPrimaryContainer = Color(0xFFBCEEEE),

    secondary = Color(0xFF6BC7C5),
    onSecondary = Color(0xFF062E2D),

    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE2E8F0),

    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFE2E8F0),

    surfaceVariant = Color(0xFF111C33),
    onSurfaceVariant = Color(0xFFB6C2D3),

    outline = Color(0xFF27324A),
    error = Color(0xFFF2B8B5)
)

@Composable
fun DebtPlanTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
