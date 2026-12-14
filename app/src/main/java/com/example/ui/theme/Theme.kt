package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = OnBrandBlue,
    secondary = PremiumViolet,
    onSecondary = OnPremiumViolet,
    tertiary = StreakOrange,
    background = DarkSurface,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceSubtle,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkBorder,
    error = DangerRed,
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    secondary = PremiumViolet,
    onSecondary = OnPremiumViolet,
    tertiary = StreakOrange,
    background = LightSurface,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceSubtle,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightBorder,
    error = DangerRed,
)

private val RczShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun RczTheme(
    darkTheme: Boolean = true,
    fontScaleMultiplier: Float = 1f,
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    content: @Composable () -> Unit,
) {
    val rczColors = if (darkTheme) DarkRczColors else LightRczColors
    val m3Scheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * fontScaleMultiplier,
    )

    CompositionLocalProvider(
        LocalRczColors provides rczColors,
        LocalLayoutDirection provides layoutDirection,
        LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = RczTypography,
            shapes = RczShapes,
            content = content,
        )
    }
}
