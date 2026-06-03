package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class GlassStyle(
    val bgOpacity: Float,
    val surfaceOpacity: Float,
    val borderOpacity: Float,
    val blurRadius: Dp,
    val elevation: Dp
)

object ThemeConfig {
    val LightBg = Color(0xFFFBF9F6) // Professional Polish warm bone paper background
    val LightSurface = Color(0xFFFFFFFF)
    val LightText = Color(0xFF1D1B1E) // Rich dark slate ink text
    val LightSecondaryText = Color(0xFF5D4037) // Warm cocoa text or secondary accent
    val LightBorder = Color(0xFFF2EDE7) // Soft contrast border color

    val SepiaBg = Color(0xFFF1E9E0) // Organic sand warm background
    val SepiaSurface = Color(0xFFFFFFFF)
    val SepiaText = Color(0xFF2C1810) // Rich dark espresso ink
    val SepiaSecondaryText = Color(0xFF5D4037)
    val SepiaBorder = Color(0xFFE8E2D9)

    val DarkBg = Color(0xFF141619) // Cosmic deep charcoal slate gray
    val DarkSurface = Color(0xFF1E2124)
    val DarkText = Color(0xFFE4E6EA)
    val DarkSecondaryText = Color(0xFF9EA3A9)
    val DarkBorder = Color(0xFF2F3237)

    val AmoledBg = Color(0xFF000000) // True Pitch Black to save battery
    val AmoledSurface = Color(0xFF121212)
    val AmoledText = Color(0xFFFFFFFF)
    val AmoledSecondaryText = Color(0xFF8C8C8C)
    val AmoledBorder = Color(0xFF242424)

    val GrayPaperBg = Color(0xFFECEEF1) // Dual matte warm concrete gray
    val GrayPaperSurface = Color(0xFFE1E3E6)
    val GrayPaperText = Color(0xFF2C3E50)
    val GrayPaperSecondaryText = Color(0xFF5D6D7E)
    val GrayPaperBorder = Color(0xFFD5D8DC)

    // New High-Contrast and atmospheric reader themes
    val SepiaContrastBg = Color(0xFFF7EED2) // Higher-contrast deeper rich warm cream
    val SepiaContrastSurface = Color(0xFFFFF9E6)
    val SepiaContrastText = Color(0xFF1D0E07) // Deep jet espresso black
    val SepiaContrastSecondaryText = Color(0xFF4E2C17)
    val SepiaContrastBorder = Color(0xFFDECBA1)

    val TwilightBg = Color(0xFF11111B) // Warm celestial deep obsidian purple
    val TwilightSurface = Color(0xFF1E1E2E)
    val TwilightText = Color(0xFFCDD6F4)
    val TwilightSecondaryText = Color(0xFFBAC2DE)
    val TwilightBorder = Color(0xFF313244)

    val ConsoleBg = Color(0xFF000300) // Digital Terminal obsidian matrix
    val ConsoleSurface = Color(0xFF121412)
    val ConsoleText = Color(0xFF00FF41) // Terminal high-luminescence phosphor green
    val ConsoleSecondaryText = Color(0xFF00A300)
    val ConsoleBorder = Color(0xFF003F00)

    // Highlight Palette Hex Identifiers
    val YellowHighlight = Color(0x66FFEB3B)  // Yellow: Important notes
    val BlueHighlight = Color(0x6603A9F4)    // Blue: Key concepts
    val GreenHighlight = Color(0x664CAF50)   // Green: Technical definitions
    val RedHighlight = Color(0x66E91E63)     // Red: Critical takeaways

    fun getGlassStyle(theme: AuraTheme): GlassStyle {
        return when (theme) {
            AuraTheme.LIGHT -> GlassStyle(0.85f, 0.70f, 0.80f, 16.dp, 2.dp)
            AuraTheme.SEPIA -> GlassStyle(0.85f, 0.70f, 0.80f, 16.dp, 2.dp)
            AuraTheme.DARK -> GlassStyle(0.75f, 0.60f, 0.50f, 24.dp, 6.dp)
            AuraTheme.AMOLED -> GlassStyle(0.90f, 0.80f, 0.70f, 12.dp, 0.dp)
            AuraTheme.GRAY_PAPER -> GlassStyle(0.85f, 0.75f, 0.70f, 16.dp, 3.dp)
            AuraTheme.SEPIA_CONTRAST -> GlassStyle(0.85f, 0.70f, 0.80f, 16.dp, 2.dp)
            AuraTheme.TWILIGHT -> GlassStyle(0.75f, 0.60f, 0.50f, 24.dp, 5.dp)
            AuraTheme.CONSOLE -> GlassStyle(0.90f, 0.80f, 0.60f, 12.dp, 0.dp)
        }
    }
}

