package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// AMOLED True Black & Liquid Glass Surfaces
val AmoledBlack = Color(0xFF000000)
val DeepVoid = Color(0xFF05070D)
val GlassBaseLow = Color(0x14FFFFFF)      // ~8% white over AMOLED black
val GlassBaseMedium = Color(0x21FFFFFF)   // ~13% white
val GlassBaseHigh = Color(0x2EFFFFFF)     // ~18% white
val GlassRimBright = Color(0x52FFFFFF)    // ~32% specular top-left border
val GlassRimSoft = Color(0x1AFFFFFF)      // ~10% subtle edge

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFB4BAC8)
val TextMuted = Color(0xFF7B8294)

val LiveRed = Color(0xFFFF3B30)
val BufferingAmber = Color(0xFFFF9F0A)
val SuccessGreen = Color(0xFF30D158)

data class NeonPalette(
    val primary: Color,
    val secondary: Color,
    val surfaceTint: Color
)
