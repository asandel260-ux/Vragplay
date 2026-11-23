package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode(val key: String, val label: String) {
    DARK_STUDIO("dark_studio", "Obsidian Studio"),
    OLED_BLACK("oled_black", "OLED True Black"),
    LIGHT_STUDIO("light_studio", "Warm Ivory"),
    SYSTEM_DYNAMIC("system_dynamic", "System Dynamic");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.find { it.key == key } ?: DARK_STUDIO
    }
}

private fun buildDarkStudioScheme(accent: Color, oledBlack: Boolean): ColorScheme {
    val bg = if (oledBlack) OledBlackBg else StudioObsidianBg
    val surface = if (oledBlack) OledBlackSurface else StudioObsidianSurface
    val surfaceHigh = if (oledBlack) OledBlackSurfaceHigh else StudioObsidianSurfaceHigh
    val surfaceHighest = if (oledBlack) OledBlackSurfaceHighest else StudioObsidianSurfaceHighest
    val primaryContainer = lerp(surfaceHigh, accent, 0.22f)
    val secondary = lerp(accent, StudioChampagne, 0.45f)

    return darkColorScheme(
        primary = accent,
        onPrimary = accent.contrastingOnColor(),
        primaryContainer = primaryContainer,
        onPrimaryContainer = StudioTextPrimary,
        secondary = secondary,
        onSecondary = secondary.contrastingOnColor(),
        secondaryContainer = surfaceHigh,
        onSecondaryContainer = StudioTextPrimary,
        tertiary = StudioSage,
        onTertiary = Color(0xFF06281E),
        background = bg,
        onBackground = StudioTextPrimary,
        surface = surface,
        onSurface = StudioTextPrimary,
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = StudioTextSecondary,
        surfaceContainerLowest = bg,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceHigh,
        surfaceContainerHigh = surfaceHighest,
        surfaceContainerHighest = lerp(surfaceHighest, Color.White, 0.06f),
        surfaceTint = accent,
        outline = StudioObsidianOutline,
        outlineVariant = StudioObsidianOutlineSubtle,
        error = StudioCrimson,
        onError = Color.White
    )
}

private fun buildLightStudioScheme(accent: Color): ColorScheme {
    val deeperAccent = lerp(accent, Color(0xFF1A1A20), 0.14f)
    val primaryContainer = lerp(StudioLightSurface, accent, 0.16f)
    val secondary = lerp(deeperAccent, Color(0xFF8C6239), 0.35f)

    return lightColorScheme(
        primary = deeperAccent,
        onPrimary = deeperAccent.contrastingOnColor(),
        primaryContainer = primaryContainer,
        onPrimaryContainer = StudioLightTextPrimary,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = StudioLightSurfaceHigh,
        onSecondaryContainer = StudioLightTextPrimary,
        tertiary = Color(0xFF059669),
        onTertiary = Color.White,
        background = StudioLightBg,
        onBackground = StudioLightTextPrimary,
        surface = StudioLightSurface,
        onSurface = StudioLightTextPrimary,
        surfaceVariant = StudioLightSurfaceHigh,
        onSurfaceVariant = StudioLightTextSecondary,
        surfaceContainerLowest = StudioLightSurface,
        surfaceContainerLow = StudioLightBg,
        surfaceContainer = StudioLightSurfaceHigh,
        surfaceContainerHigh = StudioLightSurfaceHighest,
        surfaceContainerHighest = lerp(StudioLightSurfaceHighest, Color.Black, 0.05f),
        surfaceTint = deeperAccent,
        outline = StudioLightOutline,
        outlineVariant = StudioLightSurfaceHighest,
        error = Color(0xFFDC2626),
        onError = Color.White
    )
}

@Composable
fun VragTheme(
    themeMode: ThemeMode = ThemeMode.DARK_STUDIO,
    accentColor: Color = StudioCoral,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current

    val isLightAppearance = when (themeMode) {
        ThemeMode.LIGHT_STUDIO -> true
        ThemeMode.SYSTEM_DYNAMIC -> !systemDark
        else -> false
    }

    val colorScheme = when (themeMode) {
        ThemeMode.DARK_STUDIO -> buildDarkStudioScheme(accentColor, oledBlack = false)
        ThemeMode.OLED_BLACK -> buildDarkStudioScheme(accentColor, oledBlack = true)
        ThemeMode.LIGHT_STUDIO -> buildLightStudioScheme(accentColor)
        ThemeMode.SYSTEM_DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (systemDark) buildDarkStudioScheme(accentColor, oledBlack = false)
                else buildLightStudioScheme(accentColor)
            }
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLightAppearance
                controller.isAppearanceLightNavigationBars = isLightAppearance
            }
        }
    }

    CompositionLocalProvider(
        LocalVragSpacing provides VragSpacing(),
        LocalVragElevation provides VragElevation()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VragTypography,
            shapes = VragShapes,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    themeMode: ThemeMode = ThemeMode.DARK_STUDIO,
    accentColor: Color = StudioCoral,
    content: @Composable () -> Unit
) {
    VragTheme(themeMode = themeMode, accentColor = accentColor, content = content)
}
