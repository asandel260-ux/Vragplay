package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.screens.StudioMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalGlassEnabled = compositionLocalOf { true }
val LocalIsLightTheme = compositionLocalOf { false }
val LocalAlbumPalette = compositionLocalOf {
    AlbumPalette(
        primary = AccentCrimson,
        secondary = AccentViolet,
        tertiary = AccentCobalt
    )
}

enum class GlassLevel {
    Subtle,   // Search bars, filter pills, secondary inline tiles
    Card,     // Bento metrics, EQ decks, settings groups, quick tiles
    Elevated, // Featured stage, prominent cards
    Floating, // Mini-player, bottom bar, floating docks
    Modal     // Dialogs, bottom sheets, menus
}

/**
 * Hardware-accelerated native blur helper:
 * Uses Android 12+ RenderEffect GPU blur via Modifier.blur when available,
 * and gracefully skips blur on older APIs while keeping the translucent liquid glass optical shaders.
 */
fun Modifier.nativeHardwareBlur(radius: Dp): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radius > 0.dp) {
        this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        this
    }

/**
 * Fluid, iPhone-inspired dynamic ambient mesh backdrop that smoothly reacts to the active
 * song's album art color palette.
 *
 * - Uses hardware-accelerated GPU RenderEffect blur (API 31+) over multi-lobe radial shaders.
 * - Subtly drifts on a 18s sinusoidal cycle while playing (zero overhead when paused).
 * - Automatically collapses to a clean solid background when Glassmorphism is toggled off in Settings.
 */
@Composable
fun DynamicGlassBackdrop(
    palette: AlbumPalette,
    isPlaying: Boolean,
    themeMode: ThemeMode,
    modifier: Modifier = Modifier
) {
    val glassEnabled = LocalGlassEnabled.current
    val isLight = LocalIsLightTheme.current
    val baseBg = MaterialTheme.colorScheme.background

    if (!glassEnabled) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(baseBg)
        )
        return
    }

    val primary by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(720, easing = StudioMotion.STANDARD_CUBIC),
        label = "glass_bg_primary"
    )
    val secondary by animateColorAsState(
        targetValue = palette.secondary,
        animationSpec = tween(820, easing = StudioMotion.STANDARD_CUBIC),
        label = "glass_bg_secondary"
    )
    val tertiary by animateColorAsState(
        targetValue = palette.tertiary,
        animationSpec = tween(900, easing = StudioMotion.STANDARD_CUBIC),
        label = "glass_bg_tertiary"
    )

    // Ultra-gentle fluid liquid drift only when actively playing
    val phase = if (isPlaying) {
        val infinite = rememberInfiniteTransition(label = "glass_mesh_drift")
        val value by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glass_mesh_phase"
        )
        value
    } else {
        0.55f
    }

    val isOled = themeMode == ThemeMode.OLED_BLACK
    val intensity = when {
        isLight -> 0.24f
        isOled -> 0.26f
        else -> 0.36f
    }

    val topWash = lerp(baseBg, primary, if (isLight) 0.14f else if (isOled) 0.18f else 0.24f)
    val midWash = lerp(baseBg, secondary, if (isLight) 0.08f else if (isOled) 0.09f else 0.14f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to topWash,
                        0.45f to midWash,
                        0.85f to baseBg,
                        1.0f to baseBg
                    )
                )
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .nativeHardwareBlur(54.dp)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Auto
                }
        ) {
            val w = size.width
            val h = size.height
            val sinP = sin(phase)
            val cosP = cos(phase)

            // Lobe 1: Upper-left dominant album aura
            val c1 = Offset(
                x = w * (0.20f + 0.09f * cosP),
                y = h * (0.14f + 0.05f * sinP)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = intensity),
                        primary.copy(alpha = intensity * 0.35f),
                        Color.Transparent
                    ),
                    center = c1,
                    radius = w * 0.92f
                ),
                center = c1,
                radius = w * 0.92f
            )

            // Lobe 2: Mid-right harmonic secondary aura
            val c2 = Offset(
                x = w * (0.86f - 0.08f * sinP),
                y = h * (0.42f + 0.07f * cosP)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondary.copy(alpha = intensity * 0.88f),
                        secondary.copy(alpha = intensity * 0.28f),
                        Color.Transparent
                    ),
                    center = c2,
                    radius = w * 0.88f
                ),
                center = c2,
                radius = w * 0.88f
            )

            // Lobe 3: Lower-left deep liquid glow behind MiniPlayer & Bottom Bar
            val c3 = Offset(
                x = w * (0.28f + 0.10f * sinP),
                y = h * (0.84f - 0.05f * cosP)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tertiary.copy(alpha = intensity * 0.82f),
                        tertiary.copy(alpha = intensity * 0.22f),
                        Color.Transparent
                    ),
                    center = c3,
                    radius = w * 0.86f
                ),
                center = c3,
                radius = w * 0.86f
            )
        }
    }
}

/**
 * Optical Liquid Glass Modifier:
 * Applies iOS-grade translucent frosted tint, directional internal refraction sheen,
 * and a luminous top-left specular bevel border on a hardware-accelerated graphicsLayer.
 * Cleanly reverts to crisp solid surface styling when Glassmorphism is disabled in Settings.
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(18.dp),
    level: GlassLevel = GlassLevel.Card,
    tintOverride: Color? = null,
    borderWidth: Dp = 0.85.dp
): Modifier = composed {
    val glassEnabled = LocalGlassEnabled.current
    val isLight = LocalIsLightTheme.current
    val palette = LocalAlbumPalette.current
    val colorScheme = MaterialTheme.colorScheme

    if (!glassEnabled) {
        val solidBg = when (level) {
            GlassLevel.Subtle -> colorScheme.surfaceContainer
            GlassLevel.Card -> colorScheme.surfaceContainer
            GlassLevel.Elevated -> colorScheme.surfaceContainerHigh
            GlassLevel.Floating -> colorScheme.surfaceContainerHigh
            GlassLevel.Modal -> colorScheme.surfaceContainerHigh
        }
        val solidRim = colorScheme.onSurface.copy(alpha = 0.07f)
        return@composed this
            .clip(shape)
            .background(tintOverride ?: solidBg)
            .border(0.75.dp, solidRim, shape)
    }

    val tint = tintOverride ?: palette.primary

    val fillBrush = if (isLight) {
        val topAlpha = when (level) {
            GlassLevel.Subtle -> 0.56f
            GlassLevel.Card -> 0.66f
            GlassLevel.Elevated -> 0.72f
            GlassLevel.Floating -> 0.78f
            GlassLevel.Modal -> 0.88f
        }
        val bottomAlpha = (topAlpha - 0.12f).coerceAtLeast(0.42f)
        val tintedTop = lerp(Color.White, tint, 0.06f)
        val tintedBottom = lerp(colorScheme.surfaceContainer, tint, 0.10f)
        Brush.linearGradient(
            colors = listOf(
                tintedTop.copy(alpha = topAlpha),
                tintedBottom.copy(alpha = bottomAlpha)
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    } else {
        val topBase = lerp(colorScheme.surfaceContainerHigh, tint, 0.14f)
        val bottomBase = lerp(colorScheme.surfaceContainer, palette.secondary, 0.08f)
        val topAlpha = when (level) {
            GlassLevel.Subtle -> 0.42f
            GlassLevel.Card -> 0.50f
            GlassLevel.Elevated -> 0.56f
            GlassLevel.Floating -> 0.66f
            GlassLevel.Modal -> 0.84f
        }
        val bottomAlpha = when (level) {
            GlassLevel.Subtle -> 0.28f
            GlassLevel.Card -> 0.36f
            GlassLevel.Elevated -> 0.42f
            GlassLevel.Floating -> 0.54f
            GlassLevel.Modal -> 0.76f
        }
        Brush.linearGradient(
            colors = listOf(
                topBase.copy(alpha = topAlpha),
                bottomBase.copy(alpha = bottomAlpha)
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    // Subtle specular glass highlight wash along top edge
    val sheenBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = if (isLight) 0.36f else 0.11f),
            0.35f to Color.White.copy(alpha = if (isLight) 0.10f else 0.03f),
            1.0f to Color.Transparent
        )
    )

    // iOS Liquid Glass directional specular bevel rim
    val rimBrush = if (isLight) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                Color.White.copy(alpha = 0.38f),
                colorScheme.onSurface.copy(alpha = 0.10f)
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = when (level) {
                    GlassLevel.Modal, GlassLevel.Floating -> 0.32f
                    GlassLevel.Elevated -> 0.26f
                    else -> 0.20f
                }),
                Color.White.copy(alpha = 0.07f),
                lerp(Color.White, tint, 0.45f).copy(alpha = 0.14f)
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    this
        .graphicsLayer {
            this.shape = shape
            clip = true
            compositingStrategy = CompositingStrategy.Auto
        }
        .background(fillBrush)
        .background(sheenBrush)
        .border(width = borderWidth, brush = rimBrush, shape = shape)
}

/**
 * Hardware-accelerated Frosted Glass Container for high-elevation floating surfaces
 * (MiniPlayer, Bottom Navigation Bar, Modals, Floating Now-Playing Docks).
 *
 * Combines a GPU-blurred chromatic diffusion backing layer (native Android 12+ RenderEffect)
 * with the translucent liquid glass optical refraction & specular rim overlay.
 */
@Composable
fun FrostedGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    level: GlassLevel = GlassLevel.Floating,
    blurRadius: Dp = 24.dp,
    tintOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glassEnabled = LocalGlassEnabled.current
    val isLight = LocalIsLightTheme.current
    val palette = LocalAlbumPalette.current
    val accent = tintOverride ?: palette.primary

    Box(
        modifier = modifier
            .liquidGlass(shape = shape, level = level, tintOverride = tintOverride)
    ) {
        if (glassEnabled) {
            // Hardware-accelerated GPU RenderEffect chromatic frost layer strictly behind content
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .nativeHardwareBlur(blurRadius)
            ) {
                val glowAlpha = if (isLight) 0.16f else 0.24f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.12f),
                        radius = size.maxDimension * 0.65f
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.12f),
                    radius = size.maxDimension * 0.65f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.secondary.copy(alpha = glowAlpha * 0.72f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.88f),
                        radius = size.maxDimension * 0.58f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.88f),
                    radius = size.maxDimension * 0.58f
                )
            }
        }
        content()
    }
}

/**
 * Drop-in translucent frosted glass modal dialog.
 * Automatically renders as a lush iPhone-style Liquid Glass modal when Glassmorphism is enabled,
 * and falls back cleanly to standard solid Material 3 AlertDialog when disabled in Settings.
 */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    val glassEnabled = LocalGlassEnabled.current
    if (!glassEnabled) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = title,
            text = text,
            confirmButton = confirmButton,
            dismissButton = dismissButton
        )
        return
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        FrostedGlassContainer(
            shape = RoundedCornerShape(28.dp),
            level = GlassLevel.Modal,
            blurRadius = 30.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurface
                ) {
                    ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                        title()
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                        text()
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}

@Composable
fun glassScreenBackground(): Color {
    return if (LocalGlassEnabled.current) Color.Transparent else MaterialTheme.colorScheme.background
}

@Composable
fun glassMenuContainerColor(): Color {
    val glassEnabled = LocalGlassEnabled.current
    val isLight = LocalIsLightTheme.current
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    return if (!glassEnabled) {
        base
    } else if (isLight) {
        lerp(Color.White, LocalAlbumPalette.current.primary, 0.05f).copy(alpha = 0.92f)
    } else {
        lerp(base, LocalAlbumPalette.current.primary, 0.14f).copy(alpha = 0.90f)
    }
}

@Composable
fun glassSheetContainerColor(): Color {
    val glassEnabled = LocalGlassEnabled.current
    val isLight = LocalIsLightTheme.current
    val base = MaterialTheme.colorScheme.surfaceContainer
    return if (!glassEnabled) {
        base
    } else if (isLight) {
        lerp(Color.White, LocalAlbumPalette.current.primary, 0.07f).copy(alpha = 0.90f)
    } else {
        lerp(base, LocalAlbumPalette.current.primary, 0.16f).copy(alpha = 0.86f)
    }
}
