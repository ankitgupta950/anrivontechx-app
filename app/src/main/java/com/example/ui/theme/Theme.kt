package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Aurora Prism Color Scheme (Iridescent Lavender/Indigo/Pink/Cyan — Zero Plain White)
private val LightColorScheme = lightColorScheme(
    primary = SaasIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCD6FF),
    onPrimaryContainer = SaasIndigoDeep,
    secondary = SaasPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3D8FF),
    onSecondaryContainer = SaasMagentaDeep,
    tertiary = SaasCyanDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCBF4FF),
    onTertiaryContainer = Color(0xFF0E4F66),
    background = SaasBgLight,
    onBackground = SaasTextPrimary,
    surface = SaasSurfaceLight,
    onSurface = SaasTextPrimary,
    surfaceVariant = SaasSurfaceMuted,
    onSurfaceVariant = SaasTextSecondary,
    outline = SaasPurple.copy(alpha = 0.42f),
    outlineVariant = SaasBorderLight,
    error = SaasPinkDeep,
    onError = Color.White,
    errorContainer = Color(0xFFFFD9EA),
    onErrorContainer = Color(0xFF7D0E44),
)

// Cosmic Aurora Dark Color Scheme (Default International Tech Theme)
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = SaasSlate950,
    primaryContainer = Color(0xFF28206E),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFFE879F9),
    onSecondary = SaasSlate950,
    secondaryContainer = Color(0xFF4B166B),
    onSecondaryContainer = Color(0xFFFAE8FF),
    tertiary = SaasCyanGlow,
    onTertiary = SaasSlate950,
    tertiaryContainer = Color(0xFF103F5C),
    onTertiaryContainer = SaasCyanLight,
    background = AnrivonDarkBg,
    onBackground = AnrivonDarkTextPrimary,
    surface = AnrivonDarkSurface,
    onSurface = AnrivonDarkTextPrimary,
    surfaceVariant = AnrivonDarkSurfaceVariant,
    onSurfaceVariant = AnrivonDarkTextSecondary,
    outline = Color(0xFF6359B8),
    outlineVariant = AnrivonDarkBorder,
    error = Color(0xFFFB7185),
    onError = SaasSlate950,
    errorContainer = Color(0xFF500724),
    onErrorContainer = Color(0xFFFFE4E6),
)

private val AnrivonShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun AnrivonTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AnrivonShapes,
        content = content
    )
}
