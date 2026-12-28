package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Unified VALTE Design System (modern crisp fintech palette anchored on #6D28D9)
val ValtePrimaryPurple = Color(0xFF6D28D9)
val ValteSecondaryPurple = Color(0xFF7C3AED)
val ValteGradientStart = Color(0xFF5B21B6)
val ValteGradientMid = Color(0xFF6D28D9)
val ValteGradientEnd = Color(0xFF8B5CF6)

val ValteBackground = Color(0xFFF7F7FA)
val ValteSurface = Color(0xFFFFFFFF)
val ValteLavenderSurface = Color(0xFFF3EEFD)
val ValteLavenderBorder = Color(0xFFE8E8EF)
val ValteLavenderMuted = Color(0xFFD9D5E8)
val ValteWaveSoft = Color(0xFFEEE9FC)

val ValtePrimaryText = Color(0xFF161822)
val ValteSecondaryText = Color(0xFF5F6475)
val ValteMutedText = Color(0xFF8E93A4)
val ValteDivider = Color(0xFFE5E7EB)

val ValteSuccessGreen = Color(0xFF0F9F7C)
val ValteSuccessContainer = Color(0xFFE8F7F2)
val ValteErrorRed = Color(0xFFD93843)
val ValteErrorContainer = Color(0xFFFDEEEF)

val ValtePrimaryGradient = Brush.linearGradient(
    colors = listOf(ValteGradientStart, ValtePrimaryPurple, ValteSecondaryPurple)
)

val ValteSplashGradient = Brush.verticalGradient(
    colors = listOf(ValteGradientStart, ValtePrimaryPurple, ValteGradientEnd)
)

val ValteHeaderGradient = Brush.horizontalGradient(
    colors = listOf(ValtePrimaryPurple, ValtePrimaryPurple)
)

val ValteButtonGradient = Brush.horizontalGradient(
    colors = listOf(ValtePrimaryPurple, ValtePrimaryPurple)
)
