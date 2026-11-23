package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

object StudioMotion {
    const val MICRO_MS = 160
    const val STANDARD_MS = 280
    const val EMPHASIZED_MS = 380
    val EmphasizedEasing: Easing = FastOutSlowInEasing
}

/**
 * Checks system "Remove animations" / Animator Duration Scale setting.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * GPU-bound spring press micro-interaction with Material ripple and optional haptic feedback.
 */
@Composable
fun Modifier.bounceClick(
    enabled: Boolean = true,
    withRipple: Boolean = true,
    withHaptic: Boolean = false,
    pressedScale: Float = 0.96f,
    onClick: () -> Unit
): Modifier {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) pressedScale else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "studio_press_scale"
    )

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = if (withRipple) ripple() else null,
            enabled = enabled,
            onClick = {
                if (withHaptic) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

/**
 * Zero-recomposition GPU Canvas visualizer.
 * Drives all bar heights from a single infinite float phase inside DrawScope (no Compose layout passes).
 */
@Composable
fun StudioWaveformCanvas(
    isPlaying: Boolean,
    enabled: Boolean = true,
    barCount: Int = 24,
    progressFraction: Float = 1f,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val shouldAnimate = isPlaying && enabled && !reducedMotion

    val phase = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "wave_phase")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase_angle"
        )
        value
    } else {
        0f
    }

    val energy by animateFloatAsState(
        targetValue = if (isPlaying && enabled) 1f else 0.18f,
        animationSpec = tween(durationMillis = StudioMotion.STANDARD_MS),
        label = "wave_energy"
    )

    Canvas(modifier = modifier) {
        if (barCount <= 0 || size.width <= 0f || size.height <= 0f) return@Canvas
        val totalSpacing = size.width * 0.38f
        val gap = if (barCount > 1) totalSpacing / (barCount - 1) else 0f
        val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(2f)
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

        for (i in 0 until barCount) {
            val norm = i.toFloat() / barCount.toFloat()
            val w1 = sin(norm * 10.0f + phase * 2f)
            val w2 = sin(norm * 18.0f - phase * 3f) * 0.5f
            val w3 = sin((norm * 6.0f) + phase) * 0.35f
            val envelope = 0.45f + 0.55f * sin(norm * PI.toFloat())
            val rawLevel = (0.28f + abs(w1 + w2 + w3) * 0.38f) * envelope
            val heightFrac = (0.14f + rawLevel * energy).coerceIn(0.12f, 1.0f)

            val barH = size.height * heightFrac
            val x = i * (barWidth + gap)
            val y = (size.height - barH) / 2f

            val color = if (norm <= progressFraction) activeColor else inactiveColor
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = corner
            )
        }
    }
}

/**
 * Compact 3-bar live indicator for currently active track rows.
 */
@Composable
fun ActiveTrackBars(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val phase = if (isPlaying && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "eq_mini")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "eq_mini_phase"
        )
        value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val barCount = 3
        val gap = size.width * 0.18f
        val barW = (size.width - gap * (barCount - 1)) / barCount
        val corner = CornerRadius(barW / 2f, barW / 2f)
        for (i in 0 until barCount) {
            val frac = if (isPlaying && !reducedMotion) {
                (0.30f + 0.68f * abs(sin(phase + i * 1.15f))).coerceIn(0.2f, 1f)
            } else {
                when (i) {
                    0 -> 0.45f
                    1 -> 0.80f
                    else -> 0.55f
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
