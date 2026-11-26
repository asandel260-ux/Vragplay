package com.example.ui.screens

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/**
 * Mutable zero-allocation rectangle in root-local pixels for shared-element fluid morphing.
 * Intentionally NOT backed by Compose Snapshot state so capturing layout bounds never
 * triggers recompositions during animations.
 */
class LiquidRect {
    var left: Float = 0f
    var top: Float = 0f
    var right: Float = 0f
    var bottom: Float = 0f
    var isValid: Boolean = false

    val width: Float get() = (right - left).coerceAtLeast(1f)
    val height: Float get() = (bottom - top).coerceAtLeast(1f)
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun set(l: Float, t: Float, r: Float, b: Float) {
        left = l
        top = t
        right = r
        bottom = b
        isValid = (r - l) > 1f && (b - t) > 1f
    }
}

/**
 * Shared layout anchors connecting the collapsed MiniPlayer and expanded Now Playing screen.
 * All coordinates are stored relative to MainScreen's root BoxWithConstraints.
 */
class LiquidMorphAnchors {
    var rootLeft: Float = 0f
    var rootTop: Float = 0f
    var navBarHeightPx: Float = 0f

    // MiniPlayer resting anchors (target at collapse = 1f)
    val miniCard = LiquidRect()
    val miniArt = LiquidRect()
    val miniText = LiquidRect()
    val miniPlay = LiquidRect()
    val miniNext = LiquidRect()
    val miniProgress = LiquidRect()

    // Full-Screen Player resting anchors (source at collapse = 0f)
    val fullArt = LiquidRect()
    val fullText = LiquidRect()
    val fullPlay = LiquidRect()
    val fullNext = LiquidRect()
    val fullScrubber = LiquidRect()

    fun rootOrigin(): Offset = Offset(rootLeft, rootTop)
}

/**
 * Captures an element's un-transformed resting rectangle relative to [rootOriginProvider]
 * without triggering recomposition.
 */
fun Modifier.captureLiquidAnchor(
    rootOriginProvider: () -> Offset,
    target: LiquidRect,
    enabled: () -> Boolean = { true }
): Modifier = this.onPlaced { coords ->
    if (!enabled()) return@onPlaced
    val origin = rootOriginProvider()
    val pos = coords.positionInRoot()
    val size = coords.size
    if (size.width > 0 && size.height > 0) {
        val l = pos.x - origin.x
        val t = pos.y - origin.y
        target.set(l, t, l + size.width, t + size.height)
    }
}

/**
 * Computed per-frame fluid container geometry driving both the curved cubic-Bezier liquid Path
 * and all synchronized child motion.
 */
data class LiquidContainerGeometry(
    val top: Float,
    val bottom: Float,
    val topLeftX: Float,
    val topRightX: Float,
    val bottomLeftX: Float,
    val bottomRightX: Float,
    val topRadius: Float,
    val bottomRadius: Float,
    val sideInwardCurve: Float,
    val topProgress: Float,
    val bottomProgress: Float,
    val stretchBell: Float
) {
    val height: Float get() = (bottom - top).coerceAtLeast(1f)
    val centerX: Float get() = (topLeftX + topRightX + bottomLeftX + bottomRightX) * 0.25f
}

internal fun liquidSmoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun liquidLerp(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

/**
 * Slower bottom-rise curve: while the top glides down briskly, the bottom edge rises more slowly
 * at first (Frame 2), then catches up smoothly into the liquid compression (Frame 3 -> 4).
 */
internal fun liquidBottomProgress(collapse: Float): Float =
    collapse.coerceIn(0f, 1f).pow(1.85f)

/**
 * Computes the real fluid container geometry for any collapse fraction `collapse ∈ [0, 1]`.
 *
 * - Phase 1 (0.00..0.28): Top glides down 1:1 while bottom rises slowly; corners soften.
 * - Phase 2 (0.28..0.72): Gliding turns into viscous vertical compression & trapezoidal liquid
 *   side tapering (top slightly wider, curved fluid walls tapering inward toward the rising bottom).
 * - Phase 3 (0.72..1.00): Curved liquid walls relax elastically into the exact MiniPlayer capsule.
 */
fun computeLiquidContainerGeometry(
    collapse: Float,
    velocityNorm: Float,
    settlePulse: Float,
    containerW: Float,
    containerH: Float,
    density: Float,
    anchors: LiquidMorphAnchors,
    glassEnabled: Boolean
): LiquidContainerGeometry {
    val c = collapse.coerceIn(0f, 1f)
    val dp = density

    val fallbackMiniH = 62f * dp
    val fallbackNavH = if (anchors.navBarHeightPx > 1f) anchors.navBarHeightPx else 72f * dp
    val fallbackBottom = (containerH - fallbackNavH - 6f * dp).coerceAtLeast(fallbackMiniH + 16f * dp)
    val fallbackTop = (fallbackBottom - fallbackMiniH).coerceAtLeast(0f)

    val targetLeft = if (anchors.miniCard.isValid) anchors.miniCard.left else 12f * dp
    val targetRight = if (anchors.miniCard.isValid) anchors.miniCard.right else (containerW - 12f * dp)
    val targetTop = if (anchors.miniCard.isValid) anchors.miniCard.top else fallbackTop
    val targetBottom = if (anchors.miniCard.isValid) anchors.miniCard.bottom else fallbackBottom

    // Top glides down directly with collapse; bottom rises more slowly (c^1.85)
    val topProgress = c
    val bottomProgress = liquidBottomProgress(c)

    // Smooth bell curve peaking during the mid-transition liquid stretch phase
    val stretchBell = sin(c * PI).toFloat().coerceAtLeast(0f)
    val velocityStretch = (velocityNorm.coerceIn(-1.5f, 1.5f)) * 12f * dp * stretchBell
    val settleY = settlePulse * 4.5f * dp * (1f - (1f - c) * 0.5f)

    val currentTop = (targetTop * topProgress + velocityStretch * 0.35f - settleY * 0.6f)
        .coerceIn(0f, targetTop + 8f * dp)
    val currentBottom = (containerH - (containerH - targetBottom) * bottomProgress + settleY * 0.4f)
        .coerceAtLeast(currentTop + (targetBottom - targetTop) * 0.85f)
        .coerceAtMost(containerH)

    // Liquid trapezoidal side taper (Drawing 3 & 4):
    // Bottom edges pull inward earlier than the top edges, creating a genuine fluid funnel/drop silhouette
    // before both edges smoothly align at targetLeft / targetRight in the final resting MiniPlayer bar.
    val topInsetEase = liquidSmoothStep(0.16f, 0.98f, c)
    val bottomInsetEase = liquidSmoothStep(0.04f, 0.88f, c)

    // Extra subtle elastic squeeze on bottom corners mid-flight + slight top liquid widen
    val liquidTaperPx = 10f * dp * stretchBell * liquidSmoothStep(0.10f, 0.55f, c)
    val settleWidthPx = settlePulse * 4f * dp

    val topLeftX = (targetLeft * topInsetEase - liquidTaperPx * 0.45f - settleWidthPx).coerceAtLeast(0f)
    val topRightX = (containerW - (containerW - targetRight) * topInsetEase + liquidTaperPx * 0.45f + settleWidthPx)
        .coerceAtMost(containerW)

    val bottomLeftX = (targetLeft * bottomInsetEase + liquidTaperPx * 0.65f - settleWidthPx * 0.5f)
        .coerceIn(0f, targetLeft + 14f * dp)
    val bottomRightX = (containerW - (containerW - targetRight) * bottomInsetEase - liquidTaperPx * 0.65f + settleWidthPx * 0.5f)
        .coerceIn(targetRight - 14f * dp, containerW)

    val targetCorner = (if (glassEnabled) 18f else 14f) * dp
    val topRadius = liquidLerp(
        liquidLerp(0f, 30f * dp, liquidSmoothStep(0.0f, 0.32f, c)),
        targetCorner,
        liquidSmoothStep(0.62f, 1.0f, c)
    )
    val bottomRadius = liquidLerp(
        liquidLerp(0f, 26f * dp, liquidSmoothStep(0.03f, 0.46f, bottomProgress)),
        targetCorner,
        liquidSmoothStep(0.62f, 1.0f, c)
    )

    // Organic cubic-Bezier waist curvature on the left & right fluid walls (Drawing 3 & 4)
    val sideInwardCurve = (11f * dp * stretchBell + velocityNorm.coerceIn(-1f, 1f) * 5f * dp * stretchBell) *
        (1f - liquidSmoothStep(0.86f, 1.0f, c))

    return LiquidContainerGeometry(
        top = currentTop,
        bottom = currentBottom,
        topLeftX = topLeftX,
        topRightX = topRightX,
        bottomLeftX = bottomLeftX,
        bottomRightX = bottomRightX,
        topRadius = topRadius,
        bottomRadius = bottomRadius,
        sideInwardCurve = sideInwardCurve,
        topProgress = topProgress,
        bottomProgress = bottomProgress,
        stretchBell = stretchBell
    )
}

/**
 * Populates [outPath] with a continuous, smooth cubic-Bezier liquid silhouette.
 * Reuses [outPath] via rewind() for zero per-frame garbage collection.
 */
fun buildLiquidContainerPath(outPath: Path, g: LiquidContainerGeometry) {
    outPath.rewind()

    val h = (g.bottom - g.top).coerceAtLeast(2f)
    val topW = (g.topRightX - g.topLeftX).coerceAtLeast(2f)
    val botW = (g.bottomRightX - g.bottomLeftX).coerceAtLeast(2f)
    val maxR = minOf(h * 0.48f, topW * 0.45f, botW * 0.45f)
    val tr = g.topRadius.coerceIn(0f, maxR)
    val br = g.bottomRadius.coerceIn(0f, maxR)

    val bow = g.sideInwardCurve.coerceIn(-h * 0.14f, h * 0.16f)
    val k = 0.5522848f // Bezier circle approximation constant for silky corners

    // Start after top-left corner
    outPath.moveTo(g.topLeftX + tr, g.top)

    // Top edge (flat with subtle liquid tension)
    outPath.lineTo(g.topRightX - tr, g.top)

    // Top-right rounded corner
    if (tr > 0.5f) {
        outPath.cubicTo(
            g.topRightX - tr * (1f - k), g.top,
            g.topRightX, g.top + tr * (1f - k),
            g.topRightX, g.top + tr
        )
    } else {
        outPath.lineTo(g.topRightX, g.top)
    }

    // Right liquid wall (smooth cubic-Bezier curve tapering gracefully from top-right to bottom-right)
    val rightSpanY = ((g.bottom - br) - (g.top + tr)).coerceAtLeast(0f)
    if (rightSpanY > 0.5f) {
        outPath.cubicTo(
            g.topRightX + bow * 0.35f, g.top + tr + rightSpanY * 0.32f,
            g.bottomRightX - bow * 0.75f, g.top + tr + rightSpanY * 0.70f,
            g.bottomRightX, g.bottom - br
        )
    } else {
        outPath.lineTo(g.bottomRightX, g.bottom - br)
    }

    // Bottom-right rounded corner
    if (br > 0.5f) {
        outPath.cubicTo(
            g.bottomRightX, g.bottom - br * (1f - k),
            g.bottomRightX - br * (1f - k), g.bottom,
            g.bottomRightX - br, g.bottom
        )
    } else {
        outPath.lineTo(g.bottomRightX, g.bottom)
    }

    // Bottom edge
    outPath.lineTo(g.bottomLeftX + br, g.bottom)

    // Bottom-left rounded corner
    if (br > 0.5f) {
        outPath.cubicTo(
            g.bottomLeftX + br * (1f - k), g.bottom,
            g.bottomLeftX, g.bottom - br * (1f - k),
            g.bottomLeftX, g.bottom - br
        )
    } else {
        outPath.lineTo(g.bottomLeftX, g.bottom)
    }

    // Left liquid wall (mirrored smooth cubic-Bezier curve tapering back up to top-left)
    val leftSpanY = ((g.bottom - br) - (g.top + tr)).coerceAtLeast(0f)
    if (leftSpanY > 0.5f) {
        outPath.cubicTo(
            g.bottomLeftX + bow * 0.75f, g.top + tr + leftSpanY * 0.70f,
            g.topLeftX - bow * 0.35f, g.top + tr + leftSpanY * 0.32f,
            g.topLeftX, g.top + tr
        )
    } else {
        outPath.lineTo(g.topLeftX, g.top + tr)
    }

    // Top-left rounded corner
    if (tr > 0.5f) {
        outPath.cubicTo(
            g.topLeftX, g.top + tr * (1f - k),
            g.topLeftX + tr * (1f - k), g.top,
            g.topLeftX + tr, g.top
        )
    }

    outPath.close()
}
