package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.NeonThemePreset

val LocalNeonPalette = staticCompositionLocalOf {
    NeonPalette(
        primary = Color(NeonThemePreset.CYAN_PURPLE.primaryHex),
        secondary = Color(NeonThemePreset.CYAN_PURPLE.secondaryHex),
        surfaceTint = Color(NeonThemePreset.CYAN_PURPLE.surfaceTintHex)
    )
}

@Composable
fun HelaWaveTheme(
    preset: NeonThemePreset = NeonThemePreset.CYAN_PURPLE,
    content: @Composable () -> Unit
) {
    val primary by animateColorAsState(
        targetValue = Color(preset.primaryHex),
        animationSpec = tween(450),
        label = "neonPrimary"
    )
    val secondary by animateColorAsState(
        targetValue = Color(preset.secondaryHex),
        animationSpec = tween(450),
        label = "neonSecondary"
    )
    val surfaceTint by animateColorAsState(
        targetValue = Color(preset.surfaceTintHex),
        animationSpec = tween(450),
        label = "neonSurfaceTint"
    )

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = AmoledBlack,
        primaryContainer = primary.copy(alpha = 0.18f),
        onPrimaryContainer = TextPrimary,
        secondary = secondary,
        onSecondary = AmoledBlack,
        secondaryContainer = secondary.copy(alpha = 0.18f),
        onSecondaryContainer = TextPrimary,
        tertiary = LiveRed,
        background = AmoledBlack,
        onBackground = TextPrimary,
        surface = DeepVoid,
        onSurface = TextPrimary,
        surfaceVariant = Color(0xFF121622),
        onSurfaceVariant = TextSecondary,
        outline = GlassRimBright,
        outlineVariant = GlassRimSoft,
        error = LiveRed,
        onError = TextPrimary
    )

    val neonPalette = NeonPalette(
        primary = primary,
        secondary = secondary,
        surfaceTint = surfaceTint
    )

    CompositionLocalProvider(LocalNeonPalette provides neonPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
