package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CommandaDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = Color.White,
    primaryContainer = ElectricPurpleDark,
    onPrimaryContainer = Color.White,
    secondary = CyberCyan,
    onSecondary = Color(0xFF00222B),
    secondaryContainer = Color(0xFF004D5B),
    onSecondaryContainer = CyberCyan,
    tertiary = NeonRed,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF5A0019),
    onTertiaryContainer = NeonRedGlow,
    background = CyberDarkBg,
    onBackground = TextPrimary,
    surface = CyberSurface,
    onSurface = TextPrimary,
    surfaceVariant = CyberSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = CyberBorder,
    outlineVariant = Color(0xFF282442)
)

@Composable
fun CommandaBotTheme(
    content: @Composable () -> Unit
) {
    // COMMANDA BOT enforces the custom modern cyberpunk dark interface
    MaterialTheme(
        colorScheme = CommandaDarkColorScheme,
        typography = Typography,
        content = content
    )
}
