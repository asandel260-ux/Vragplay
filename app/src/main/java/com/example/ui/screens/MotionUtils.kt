package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

object StudioMotion {
    const val FAST_MS = 140
    const val STANDARD_MS = 220
}

/**
 * Lightweight tactile scale press intended ONLY for primary hero controls (e.g. main Play button).
 * Scrolling list rows use standard Modifier.clickable for zero per-item allocation overhead.
 */
@Composable
fun Modifier.heroPressClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "hero_press"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Minimal 3-bar active indicator for the currently playing track row.
 * Zero-cost static bars when paused; single lightweight Canvas draw when playing.
 */
@Composable
fun ActiveTrackBars(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val phase = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "bars")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "bars_phase"
        )
        value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val barCount = 3
        val gap = size.width * 0.2f
        val barW = (size.width - gap * (barCount - 1)) / barCount
        val corner = CornerRadius(barW / 2f, barW / 2f)
        for (i in 0 until barCount) {
            val frac = if (isPlaying) {
                (0.28f + 0.70f * abs(sin(phase + i * 1.1f))).coerceIn(0.22f, 1f)
            } else {
                when (i) {
                    0 -> 0.42f
                    1 -> 0.80f
                    else -> 0.56f
                }
            }
            val h = size.height * frac
            val x = i * (barW + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - h),
                size = Size(barW, h),
                cornerRadius = corner
            )
        }
    }
}
