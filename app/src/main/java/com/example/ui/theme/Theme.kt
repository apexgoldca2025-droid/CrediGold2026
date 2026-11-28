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

private val ApexLightColorScheme = lightColorScheme(
    primary = ApexObsidian,
    onPrimary = Color.White,
    primaryContainer = ApexGoldContainer,
    onPrimaryContainer = ApexOnGoldContainer,
    secondary = ApexGoldDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF8E1),
    onSecondaryContainer = ApexOnGoldContainer,
    tertiary = ApexEmerald,
    onTertiary = Color.White,
    tertiaryContainer = ApexEmeraldContainer,
    onTertiaryContainer = Color(0xFF064E3B),
    background = ApexBackgroundLight,
    onBackground = ApexOnSurfaceLight,
    surface = ApexSurfaceLight,
    onSurface = ApexOnSurfaceLight,
    surfaceVariant = ApexSurfaceVariantLight,
    onSurfaceVariant = ApexOnSurfaceMutedLight,
    outline = ApexOutlineLight,
    error = ApexCrimson,
    onError = Color.White,
    errorContainer = ApexCrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val ApexDarkColorScheme = darkColorScheme(
    primary = ApexGoldBright,
    onPrimary = ApexObsidian,
    primaryContainer = ApexNavyLight,
    onPrimaryContainer = ApexGoldBright,
    secondary = ApexGold,
    onSecondary = ApexObsidian,
    secondaryContainer = Color(0xFF2B2105),
    onSecondaryContainer = ApexGoldBright,
    tertiary = ApexEmerald,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = ApexEmeraldContainer,
    background = ApexBackgroundDark,
    onBackground = ApexOnSurfaceDark,
    surface = ApexSurfaceDark,
    onSurface = ApexOnSurfaceDark,
    surfaceVariant = ApexSurfaceVariantDark,
    onSurfaceVariant = ApexOnSurfaceMutedDark,
    outline = ApexOutlineDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = ApexCrimsonContainer
)

val ApexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ApexGoldTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ApexDarkColorScheme else ApexLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ApexTypography,
        shapes = ApexShapes,
        content = content
    )
}
