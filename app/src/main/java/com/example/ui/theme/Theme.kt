package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalPulseColors = staticCompositionLocalOf { DarkPulseSemanticColors }

private val PulseDarkColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = AmberOnPrimary,
    primaryContainer = AmberPrimaryDark,
    onPrimaryContainer = Color(0xFFFFCBA3),
    secondary = CoralSecondary,
    onSecondary = Color(0xFF2B0705),
    secondaryContainer = Color(0xFF3A1614),
    onSecondaryContainer = Color(0xFFFFBDB8),
    tertiary = SkyTertiary,
    onTertiary = Color(0xFF042233),
    tertiaryContainer = Color(0xFF0C2B40),
    onTertiaryContainer = Color(0xFFBAE6FD),
    background = DarkBg,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLowest = DarkEditorBg,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceHigh,
    surfaceContainerHigh = DarkSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2A364C),
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = Color(0xFFF87171),
    onError = Color(0xFF300808),
    errorContainer = Color(0xFF3F1315),
    onErrorContainer = Color(0xFFFECACA),
)

private val PulseLightColorScheme = lightColorScheme(
    primary = LightAmberPrimary,
    onPrimary = Color.White,
    primaryContainer = LightAmberContainer,
    onPrimaryContainer = Color(0xFF5D2100),
    secondary = LightCoralSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEE2E0),
    onSecondaryContainer = Color(0xFF69120D),
    tertiary = LightSkyTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF082F49),
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightOnSurfaceMuted,
    surfaceContainerLowest = LightEditorBg,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD8E0EC),
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

val PulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

object PulseTheme {
    val semantic: PulseSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPulseColors.current
}

@Composable
fun PulseAPITheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) PulseDarkColorScheme else PulseLightColorScheme
    val semanticColors = if (darkTheme) DarkPulseSemanticColors else LightPulseSemanticColors

    CompositionLocalProvider(LocalPulseColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PulseTypography,
            shapes = PulseShapes,
            content = content,
        )
    }
}
