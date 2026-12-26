package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// VALTE Brand Palette (exact user-specified fintech colors)
val ValtePrimaryPurple = Color(0xFF5521B8)
val ValteSecondaryPurple = Color(0xFF783BE5)
val ValteGradientStart = Color(0xFF42109A)
val ValteGradientMid = Color(0xFF6A29CF)
val ValteGradientEnd = Color(0xFFA94BE8)

val ValteBackground = Color(0xFFFFFFFF)
val ValteLavenderSurface = Color(0xFFF6F3FC)
val ValteLavenderBorder = Color(0xFFE6DDF6)
val ValteLavenderMuted = Color(0xFFDDD2F2)
val ValteWaveSoft = Color(0xFFEEE8FA)

val ValtePrimaryText = Color(0xFF211638)
val ValteSecondaryText = Color(0xFF888296)
val ValteDivider = Color(0xFFECE7F4)

val ValteSuccessGreen = Color(0xFF18B58A)
val ValteSuccessContainer = Color(0xFFE6F8F2)
val ValteErrorRed = Color(0xFFE65363)
val ValteErrorContainer = Color(0xFFFDECEF)

val ValtePrimaryGradient = Brush.linearGradient(
    colors = listOf(ValteGradientStart, ValtePrimaryPurple, ValteSecondaryPurple)
)

val ValteSplashGradient = Brush.verticalGradient(
    colors = listOf(ValteGradientStart, ValtePrimaryPurple, ValteGradientEnd)
)

val ValteHeaderGradient = Brush.horizontalGradient(
    colors = listOf(ValteGradientStart, ValteSecondaryPurple, ValteGradientEnd)
)

val ValteButtonGradient = Brush.horizontalGradient(
    colors = listOf(ValtePrimaryPurple, ValteSecondaryPurple, ValteGradientEnd)
)
