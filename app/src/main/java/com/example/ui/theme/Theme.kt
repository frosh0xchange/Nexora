package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NexoraDarkColorScheme = darkColorScheme(
    primary = NexoraElectricBlue,
    onPrimary = NexoraObsidian,
    primaryContainer = NexoraBlueContainer,
    onPrimaryContainer = NexoraCyanGlow,
    secondary = NexoraSilver,
    onSecondary = NexoraObsidian,
    secondaryContainer = NexoraGraphiteElevated,
    onSecondaryContainer = NexoraSilver,
    tertiary = NexoraViolet,
    onTertiary = NexoraObsidian,
    background = NexoraObsidian,
    onBackground = NexoraSilver,
    surface = NexoraAbyss,
    onSurface = NexoraSilver,
    surfaceVariant = NexoraGraphite,
    onSurfaceVariant = NexoraSilverMuted,
    surfaceContainerLowest = NexoraObsidian,
    surfaceContainerLow = NexoraAbyss,
    surfaceContainer = NexoraGraphite,
    surfaceContainerHigh = NexoraGraphiteElevated,
    outline = NexoraSlateBorder,
    outlineVariant = Color(0xFF1E2636),
    error = NexoraRose,
    onError = NexoraSilver
)

private val NexoraLightColorScheme = lightColorScheme(
    primary = NexoraLightElectricBlue,
    onPrimary = Color.White,
    primaryContainer = NexoraLightBlueContainer,
    onPrimaryContainer = NexoraLightInk,
    secondary = NexoraLightInk,
    onSecondary = Color.White,
    secondaryContainer = NexoraLightElevated,
    onSecondaryContainer = NexoraLightInk,
    tertiary = Color(0xFF4F46E5),
    onTertiary = Color.White,
    background = NexoraLightCanvas,
    onBackground = NexoraLightInk,
    surface = NexoraLightSurface,
    onSurface = NexoraLightInk,
    surfaceVariant = NexoraLightCard,
    onSurfaceVariant = NexoraLightMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = NexoraLightCard,
    surfaceContainer = NexoraLightSurface,
    surfaceContainerHigh = NexoraLightElevated,
    outline = NexoraLightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White
)

val NexoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object NexoraTheme {
    val colors: NexoraPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalNexoraColors.current
}

@Composable
fun NexoraOneTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkNexoraPalette else LightNexoraPalette
    val colorScheme = if (darkTheme) NexoraDarkColorScheme else NexoraLightColorScheme

    CompositionLocalProvider(LocalNexoraColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NexoraTypography,
            shapes = NexoraShapes,
            content = content
        )
    }
}
