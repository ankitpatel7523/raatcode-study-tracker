package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RaatCodeDarkScheme = darkColorScheme(
    primary = ElectricMint,
    onPrimary = ElectricMintDark,
    primaryContainer = ElectricMintContainer,
    onPrimaryContainer = ElectricMint,
    secondary = WarmAmber,
    onSecondary = WarmAmberDark,
    secondaryContainer = WarmAmberContainer,
    onSecondaryContainer = WarmAmber,
    tertiary = SkyCobalt,
    onTertiary = Color(0xFF002145),
    tertiaryContainer = SkyCobaltContainer,
    onTertiaryContainer = SkyCobalt,
    error = CoralAlert,
    onError = Color(0xFF3E0012),
    errorContainer = CoralAlertContainer,
    onErrorContainer = CoralAlert,
    background = MidnightCanvas,
    onBackground = SoftTextPrimary,
    surface = MidnightSurface,
    onSurface = SoftTextPrimary,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = SoftTextSecondary,
    surfaceContainerLowest = MidnightCanvas,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurfaceHigh,
    surfaceContainerHigh = MidnightSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2B3A63),
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineSubtle
)

private val RaatCodeLightScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    secondary = LightSecondary,
    onSecondary = Color.White,
    tertiary = LightTertiary,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary
)

val RaatCodeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RaatCodeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RaatCodeDarkScheme else RaatCodeLightScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RaatCodeTypography,
        shapes = RaatCodeShapes,
        content = content
    )
}
