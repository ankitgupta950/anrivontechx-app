package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SaasRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = SaasRoyalBlueSoft,
    onPrimaryContainer = SaasRoyalBlueDeep,
    secondary = SaasPurple,
    onSecondary = Color.White,
    secondaryContainer = SaasPurpleSoft,
    onSecondaryContainer = SaasPurpleDark,
    tertiary = SaasCyanDeep,
    onTertiary = Color.White,
    tertiaryContainer = SaasCyanSoft,
    onTertiaryContainer = SaasCyanDeep,
    background = SaasBgLight,
    onBackground = SaasTextPrimary,
    surface = SaasSurfaceLight,
    onSurface = SaasTextPrimary,
    surfaceVariant = SaasSurfaceMuted,
    onSurfaceVariant = SaasTextSecondary,
    outline = SaasBorderLight,
    outlineVariant = SaasBorderLight,
    error = StatusRose,
    onError = Color.White,
    errorContainer = StatusRoseBg,
    onErrorContainer = StatusRose,
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = SaasSlate950,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFA78BFA),
    onSecondary = SaasSlate950,
    secondaryContainer = Color(0xFF3B1D7A),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = SaasCyan,
    onTertiary = SaasSlate950,
    tertiaryContainer = Color(0xFF164E63),
    onTertiaryContainer = SaasCyanLight,
    background = AnrivonDarkBg,
    onBackground = AnrivonDarkTextPrimary,
    surface = AnrivonDarkSurface,
    onSurface = AnrivonDarkTextPrimary,
    surfaceVariant = AnrivonDarkSurfaceVariant,
    onSurfaceVariant = AnrivonDarkTextSecondary,
    outline = AnrivonDarkBorder,
    outlineVariant = AnrivonDarkBorder,
    error = Color(0xFFFB7185),
    onError = SaasSlate950,
    errorContainer = Color(0xFF4C0519),
    onErrorContainer = Color(0xFFFFE4E6),
)

private val AnrivonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AnrivonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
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
