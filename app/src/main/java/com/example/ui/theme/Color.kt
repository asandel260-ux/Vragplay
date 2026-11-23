package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Obsidian Studio (Default Dark)
val StudioObsidianBg = Color(0xFF0C0C0F)
val StudioObsidianSurface = Color(0xFF141419)
val StudioObsidianSurfaceHigh = Color(0xFF1E1E26)
val StudioObsidianSurfaceHighest = Color(0xFF282832)
val StudioObsidianOutline = Color(0xFF323240)
val StudioObsidianOutlineSubtle = Color(0xFF23232D)

// True OLED Black
val OledBlackBg = Color(0xFF000000)
val OledBlackSurface = Color(0xFF0A0A0C)
val OledBlackSurfaceHigh = Color(0xFF141418)
val OledBlackSurfaceHighest = Color(0xFF1D1D24)

// Warm Ivory Studio (Light Mode)
val StudioLightBg = Color(0xFFF7F5F0)
val StudioLightSurface = Color(0xFFFFFFFF)
val StudioLightSurfaceHigh = Color(0xFFEDEAE2)
val StudioLightSurfaceHighest = Color(0xFFE3DFD4)
val StudioLightOutline = Color(0xFFD0C9BC)
val StudioLightTextPrimary = Color(0xFF141418)
val StudioLightTextSecondary = Color(0xFF5A5965)

// Dark Text Tokens
val StudioTextPrimary = Color(0xFFF5F5F7)
val StudioTextSecondary = Color(0xFFA1A1B0)
val StudioTextTertiary = Color(0xFF6B6B7B)

// Signature Accents
val StudioCoral = Color(0xFFFF6B4A)
val StudioCoralSoft = Color(0xFF3A1D17)
val StudioChampagne = Color(0xFFE8C589)
val StudioSage = Color(0xFF34D399)
val StudioCrimson = Color(0xFFF43F5E)

data class AccentPreset(
    val id: String,
    val name: String,
    val primary: Color,
    val secondary: Color
)

val CuratedAccentPresets = listOf(
    AccentPreset("coral", "Studio Coral", Color(0xFFFF6B4A), Color(0xFFE8C589)),
    AccentPreset("gold", "Vinyl Gold", Color(0xFFE5A93C), Color(0xFFFFD88A)),
    AccentPreset("cyan", "Tidal Cyan", Color(0xFF22D3EE), Color(0xFF67E8F9)),
    AccentPreset("emerald", "Sage Hi-Fi", Color(0xFF10B981), Color(0xFF6EE7B7)),
    AccentPreset("cobalt", "Cobalt Blue", Color(0xFF3B82F6), Color(0xFF93C5FD)),
    AccentPreset("iris", "Iris Violet", Color(0xFFA78BFA), Color(0xFFDDD6FE))
)

fun Color.relativeLuminanceFast(): Float {
    return 0.2126f * red + 0.7152f * green + 0.0722f * blue
}

fun Color.contrastingOnColor(): Color {
    return if (relativeLuminanceFast() > 0.52f) Color(0xFF121216) else Color(0xFFFFFFFF)
}
