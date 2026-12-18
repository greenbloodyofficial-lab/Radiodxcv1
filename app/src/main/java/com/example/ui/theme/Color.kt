package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// AMOLED True Black & iOS 26 Dark Frosted Liquid Glass Surfaces
val AmoledBlack = Color(0xFF000000)
val DeepVoid = Color(0xFF070A12)
val GlassBaseLow = Color(0xCC0A0D16)      // Frosted dark obsidian glass
val GlassBaseMedium = Color(0xDC111726)   // Elevated frosted glass card
val GlassBaseHigh = Color(0xE8161E30)     // Highlighted glass card
val DockFrostTop = Color(0xEE0D121F)      // High-opacity frosted dock top
val DockFrostBottom = Color(0xF706080F)   // High-opacity frosted dock bottom
val GlassRimBright = Color(0x5CEFFFFF)    // Crisp specular top-left rim
val GlassRimSoft = Color(0x26FFFFFF)      // Subtle glass rim

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFD0D5E2)
val TextMuted = Color(0xFF8C94A8)

val LiveRed = Color(0xFFFF3B30)
val BufferingAmber = Color(0xFFFF9F0A)
val SuccessGreen = Color(0xFF30D158)

data class NeonPalette(
    val primary: Color,
    val secondary: Color,
    val surfaceTint: Color
)
