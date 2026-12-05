package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = SlateBorder.copy(alpha = 0.5f)

private val EquationDarkColorScheme = darkColorScheme(
    primary = ArcaneGold,
    onPrimary = AbyssBlack,
    primaryContainer = ArcaneGoldContainer,
    onPrimaryContainer = ArcaneGold,
    secondary = ElectricCyan,
    onSecondary = AbyssBlack,
    secondaryContainer = ElectricCyanContainer,
    onSecondaryContainer = ElectricCyan,
    tertiary = VoidViolet,
    onTertiary = InkPrimary,
    tertiaryContainer = VoidVioletContainer,
    onTertiaryContainer = InkPrimary,
    background = ObsidianBg,
    onBackground = InkPrimary,
    surface = SlateSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    outline = SlateBorder,
    outlineVariant = ColorOutlineSubtle,
    error = CrimsonDanger,
    onError = InkPrimary,
    errorContainer = CrimsonDark,
    onErrorContainer = CrimsonDanger
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun EquationSurvivorTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EquationDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
