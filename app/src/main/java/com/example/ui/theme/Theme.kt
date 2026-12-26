package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ValteLightColorScheme = lightColorScheme(
    primary = ValtePrimaryPurple,
    onPrimary = Color.White,
    primaryContainer = ValteLavenderSurface,
    onPrimaryContainer = ValtePrimaryPurple,
    secondary = ValteSecondaryPurple,
    onSecondary = Color.White,
    secondaryContainer = ValteWaveSoft,
    onSecondaryContainer = ValtePrimaryText,
    tertiary = ValteSuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = ValteSuccessContainer,
    onTertiaryContainer = ValteSuccessGreen,
    background = ValteBackground,
    onBackground = ValtePrimaryText,
    surface = ValteBackground,
    onSurface = ValtePrimaryText,
    surfaceVariant = ValteLavenderSurface,
    onSurfaceVariant = ValteSecondaryText,
    outline = ValteLavenderBorder,
    outlineVariant = ValteDivider,
    error = ValteErrorRed,
    onError = Color.White,
    errorContainer = ValteErrorContainer,
    onErrorContainer = ValteErrorRed
)

val ValteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ValteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ValteLightColorScheme,
        typography = ValteTypography,
        shapes = ValteShapes,
        content = content
    )
}
