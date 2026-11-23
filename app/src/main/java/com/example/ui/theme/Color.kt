package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Velvet Dark (Default — deep, calm, album-art-first)
val DarkBg = Color(0xFF0A0A0C)
val DarkSurface = Color(0xFF131317)
val DarkSurfaceHigh = Color(0xFF1C1C22)
val DarkSurfaceHighest = Color(0xFF26262F)
val DarkOutline = Color(0xFF2C2C36)
val DarkOutlineSubtle = Color(0xFF1D1D24)
val DarkTextPrimary = Color(0xFFF5F5F7)
val DarkTextSecondary = Color(0xFF9494A1)

// True OLED Black
val OledBg = Color(0xFF000000)
val OledSurface = Color(0xFF0C0C0F)
val OledSurfaceHigh = Color(0xFF15151B)
val OledSurfaceHighest = Color(0xFF202028)

// Clean Paper Light
val LightBg = Color(0xFFFAFAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceHigh = Color(0xFFF1F1F5)
val LightSurfaceHighest = Color(0xFFE6E6ED)
val LightOutline = Color(0xFFD9D9E3)
val LightOutlineSubtle = Color(0xFFECECF2)
val LightTextPrimary = Color(0xFF111116)
val LightTextSecondary = Color(0xFF646473)

// Signature Accents (refined, timeless, never neon slop)
val AccentCrimson = Color(0xFFFA2D48)
val AccentEmerald = Color(0xFF1DB954)
val AccentAmber = Color(0xFFF59E0B)
val AccentCobalt = Color(0xFF3B82F6)
val AccentViolet = Color(0xFF8B5CF6)
val AccentSilver = Color(0xFFE4E4E7)

// Backwards-compatible default alias
val StudioCoral = AccentCrimson

data class AccentPreset(
    val id: String,
    val name: String,
    val primary: Color
)

val CuratedAccentPresets = listOf(
    AccentPreset("crimson", "Crimson", AccentCrimson),
    AccentPreset("emerald", "Emerald", AccentEmerald),
    AccentPreset("amber", "Amber", AccentAmber),
    AccentPreset("cobalt", "Cobalt", AccentCobalt),
    AccentPreset("violet", "Violet", AccentViolet),
    AccentPreset("silver", "Monochrome", AccentSilver)
)

/**
 * Curated deep muted artwork fallback tones — zero bitmaps, instant render, cohesive aesthetic.
 */
val ArtworkFallbackTones = listOf(
    Color(0xFF2B1D24) to Color(0xFF171117),
    Color(0xFF1A2530) to Color(0xFF10151C),
    Color(0xFF28221A) to Color(0xFF171410),
    Color(0xFF1C2924) to Color(0xFF101715),
    Color(0xFF251E2E) to Color(0xFF15121B),
    Color(0xFF2A2020) to Color(0xFF171213)
)

fun artworkToneForKey(key: String): Pair<Color, Color> {
    val idx = (key.hashCode() and 0x7FFFFFFF) % ArtworkFallbackTones.size
    return ArtworkFallbackTones[idx]
}

fun Color.relativeLuminanceFast(): Float {
    return 0.2126f * red + 0.7152f * green + 0.0722f * blue
}

fun Color.contrastingOnColor(): Color {
    return if (relativeLuminanceFast() > 0.52f) Color(0xFF111116) else Color(0xFFFFFFFF)
}
