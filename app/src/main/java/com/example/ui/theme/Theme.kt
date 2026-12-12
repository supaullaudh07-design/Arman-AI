package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NexoraObsidianColorScheme = darkColorScheme(
    primary = NexoraElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1B2B5E),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = NexoraPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2C1F52),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = NexoraCyanGlow,
    onTertiary = NexoraObsidian,
    tertiaryContainer = Color(0xFF0F2D42),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = NexoraObsidian,
    onBackground = NexoraTextPrimary,
    surface = NexoraSurface,
    onSurface = NexoraTextPrimary,
    surfaceVariant = NexoraSurfaceElevated,
    onSurfaceVariant = NexoraTextSecondary,
    surfaceContainerLowest = NexoraPureBlack,
    surfaceContainerLow = NexoraObsidian,
    surfaceContainer = NexoraSurface,
    surfaceContainerHigh = NexoraSurfaceElevated,
    surfaceContainerHighest = NexoraSurfaceCard,
    outline = NexoraBorderSubtle,
    outlineVariant = Color(0xFF1D233D),
    error = NexoraRoseError,
    onError = Color.White,
    errorContainer = Color(0xFF4C0F1E),
    onErrorContainer = Color(0xFFFFD9DF)
)

private val NexoraAmoledColorScheme = NexoraObsidianColorScheme.copy(
    background = NexoraPureBlack,
    surface = Color(0xFF070912),
    surfaceVariant = Color(0xFF101322),
    surfaceContainer = Color(0xFF090B15),
    surfaceContainerHigh = Color(0xFF111526),
    surfaceContainerHighest = Color(0xFF161B30)
)

val NexoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NexoraTheme(
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (amoledBlack) NexoraAmoledColorScheme else NexoraObsidianColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NexoraTypography,
        shapes = NexoraShapes,
        content = content
    )
}
