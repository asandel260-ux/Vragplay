package com.example.ui.screens

import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.session.MediaController
import com.example.data.Song
import com.example.ui.components.TrackArtwork
import com.example.ui.components.VragScrubber
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatDuration
import com.example.ui.theme.FrostedGlassContainer
import com.example.ui.theme.GlassAlertDialog
import com.example.ui.theme.GlassLevel
import com.example.ui.theme.LocalAlbumPalette
import com.example.ui.theme.LocalGlassEnabled
import com.example.ui.theme.LocalIsLightTheme
import com.example.ui.theme.TabularCaption
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.nativeHardwareBlur
import com.example.util.DevicePerf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerContent(
    song: Song?,
    isPlaying: Boolean,
    queueSource: String,
    isLiked: Boolean,
    repeatMode: Int,
    shuffleModeEnabled: Boolean,
    playbackSpeed: Float,
    showCovers: Boolean,
    sleepTimerRemainingMs: Long,
    sleepAfterCurrentTrack: Boolean,
    mediaControllerProvider: () -> MediaController?,
    onPlayPauseToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onLikeToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    onShuffleToggle: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onAddToPlaylist: () -> Unit,
    onShowTrackInfo: () -> Unit,
    onNavigateToQueue: () -> Unit,
    onNavigateToEqualizer: () -> Unit,
    onNavigateToSleepTimer: () -> Unit,
    onBack: () -> Unit,
    anchors: LiquidMorphAnchors = remember { LiquidMorphAnchors() },
    expandProgress: () -> Float = { 1f },
    dragVelocityNorm: () -> Float = { 0f },
    liquidSettle: () -> Float = { 0f },
    onVerticalDragDelta: (Float) -> Unit = {},
    onVerticalDragEnd: (Float) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val localDensity = LocalDensity.current
    var showSpeedDialog by remember { mutableStateOf(false) }

    val dragX = remember { Animatable(0f) }

    // Pre-allocated Path reused via rewind() on every animation frame (zero GC pressure)
    val morphPath = remember { Path() }
    var sheetWidthPx by remember { mutableFloatStateOf(1f) }
    var sheetHeightPx by remember { mutableFloatStateOf(1f) }

    // Breathing cover art driven by custom FLUID_COVER cubic-bezier curve
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.86f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 260f),
        label = "art_scale"
    )

    val glassEnabled = LocalGlassEnabled.current
    val isLight = LocalIsLightTheme.current

    // Shared tri-tone album palette computed once at root
    val palette = LocalAlbumPalette.current
    val ambientColor by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(560, easing = StudioMotion.STANDARD_CUBIC),
        label = "player_ambient"
    )
    val secondaryColor by animateColorAsState(
        targetValue = palette.secondary,
        animationSpec = tween(680, easing = StudioMotion.STANDARD_CUBIC),
        label = "player_ambient_sec"
    )
    val tertiaryColor by animateColorAsState(
        targetValue = palette.tertiary,
        animationSpec = tween(760, easing = StudioMotion.STANDARD_CUBIC),
        label = "player_ambient_ter"
    )

    val bgBase = MaterialTheme.colorScheme.background
    val baseSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val rimColor = MaterialTheme.colorScheme.onSurface
    val miniTargetSurface = remember(baseSurface, ambientColor, glassEnabled, isLight) {
        if (glassEnabled) {
            lerp(baseSurface, ambientColor, if (isLight) 0.22f else 0.34f).copy(alpha = if (isLight) 0.86f else 0.88f)
        } else {
            lerp(baseSurface, ambientColor, 0.24f)
        }
    }
    val topAmbientStop = remember(bgBase, ambientColor, glassEnabled, isLight) {
        lerp(bgBase, ambientColor, if (glassEnabled) (if (isLight) 0.24f else 0.54f) else 0.44f)
    }
    val midAmbientStop = remember(bgBase, secondaryColor, ambientColor, glassEnabled, isLight) {
        lerp(bgBase, if (glassEnabled) secondaryColor else ambientColor, if (glassEnabled) (if (isLight) 0.14f else 0.28f) else 0.16f)
    }
    val bottomAmbientStop = remember(bgBase, tertiaryColor, glassEnabled, isLight) {
        if (glassEnabled) lerp(bgBase, tertiaryColor, if (isLight) 0.10f else 0.22f) else bgBase
    }

    val sleepActive = sleepTimerRemainingMs > 0L || sleepAfterCurrentTrack

    // Helper computing current fluid geometry using Draw-phase reads only (0 recompositions)
    fun currentGeometry(w: Float, h: Float, collapse: Float): LiquidContainerGeometry =
        computeLiquidContainerGeometry(
            collapse = collapse,
            velocityNorm = dragVelocityNorm(),
            settlePulse = liquidSettle(),
            containerW = w.coerceAtLeast(1f),
            containerH = h.coerceAtLeast(1f),
            density = localDensity.density,
            anchors = anchors,
            glassEnabled = glassEnabled
        )

    // Outer full-screen stage: NEVER translated/scaled itself so child anchor slots stay 100% pure.
    // All liquid container clipping uses a real cubic-Bezier Path (works on ALL API levels 24-35+).
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                if (it.width > 0 && it.height > 0) {
                    sheetWidthPx = it.width.toFloat()
                    sheetHeightPx = it.height.toFloat()
                }
            }
            .drawWithContent {
                val p = expandProgress().coerceIn(0f, 1f)
                val collapse = 1f - p
                if (collapse <= 0.001f) {
                    drawContent()
                } else {
                    val geom = currentGeometry(size.width, size.height, collapse)
                    buildLiquidContainerPath(morphPath, geom)

                    // Clip entire player + ambient backdrop + flying shared elements to the curved fluid Path
                    clipPath(morphPath) {
                        this@drawWithContent.drawContent()
                    }

                    // Luminous specular liquid rim along the curved fluid container walls
                    val rimAlpha = liquidSmoothStep(0.03f, 0.28f, collapse) *
                        (if (glassEnabled) 0.24f else 0.13f)
                    if (rimAlpha > 0.005f) {
                        drawPath(
                            path = morphPath,
                            color = rimColor.copy(alpha = rimAlpha),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
            }
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to topAmbientStop,
                        0.46f to midAmbientStop,
                        0.82f to bottomAmbientStop,
                        1.0f to bgBase
                    )
                )
            )
            // Intercept taps so nothing on the underlying NavHost can be tapped through the sheet
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { velocityTracker.resetTracking() },
                    onDragEnd = { onVerticalDragEnd(velocityTracker.calculateVelocity().y) },
                    onDragCancel = { onVerticalDragEnd(0f) },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        onVerticalDragDelta(dragAmount)
                    }
                )
            }
    ) {
        // Hardware-accelerated frosted album-art atmospheric veil strictly on capable API 31+ GPUs
        if (glassEnabled && DevicePerf.supportsNativeBlur) {
            if (showCovers && song?.albumArtUri != null) {
                TrackArtwork(
                    song = song,
                    showCovers = true,
                    sizePx = 96,
                    iconSize = 0.dp,
                    shape = RoundedCornerShape(0.dp),
                    showRim = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .nativeHardwareBlur(68.dp)
                        .alpha(if (isLight) 0.18f else 0.34f)
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .nativeHardwareBlur(48.dp)
            ) {
                val orbAlpha = if (isLight) 0.22f else 0.34f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ambientColor.copy(alpha = orbAlpha), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.20f),
                        radius = size.width * 0.85f
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.20f),
                    radius = size.width * 0.85f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryColor.copy(alpha = orbAlpha * 0.85f), Color.Transparent),
                        center = Offset(size.width * 0.84f, size.height * 0.62f),
                        radius = size.width * 0.80f
                    ),
                    center = Offset(size.width * 0.84f, size.height * 0.62f),
                    radius = size.width * 0.80f
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to bgBase.copy(alpha = if (isLight) 0.35f else 0.28f),
                                0.52f to bgBase.copy(alpha = if (isLight) 0.56f else 0.44f),
                                1.0f to bgBase.copy(alpha = if (isLight) 0.82f else 0.72f)
                            )
                        )
                    )
            )
        }

        // Smoothly blends the full-screen ambient backdrop into the MiniPlayer surface finish BEHIND all flying elements
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                    alpha = liquidSmoothStep(0.36f, 0.95f, collapse)
                }
                .background(miniTargetSurface)
        )

        // Top grip indicator riding continuously along the descending liquid top edge (Drawings 1 -> 4)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 6.dp)
                .graphicsLayer {
                    val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                    if (collapse > 0.001f) {
                        val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                        // Compensate for status bar padding as soon as the sheet detaches from the top
                        val statusRelease = liquidSmoothStep(0.0f, 0.22f, collapse) * 24.dp.toPx()
                        translationY = (geom.top - statusRelease + 5.dp.toPx()).coerceAtLeast(geom.top * 0.6f)
                        scaleX = 1f + 0.38f * geom.stretchBell
                        alpha = (1f - liquidSmoothStep(0.84f, 0.98f, collapse)).coerceIn(0f, 1f)
                    }
                }
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.28f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Space reserved for the floating top grip indicator above
            Spacer(modifier = Modifier.height(10.dp))

            // Minimal Top Navigation Bar — glides down gently with top edge and tucks out early
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp)
                    .graphicsLayer {
                        val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                        if (collapse > 0.001f) {
                            val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                            translationY = geom.top * 0.82f
                            scaleY = (1f - 0.35f * collapse).coerceAtLeast(0.4f)
                            alpha = (1f - liquidSmoothStep(0.03f, 0.32f, collapse)).coerceIn(0f, 1f)
                        }
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_back_button")
                ) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "Minimize",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }

                if (queueSource.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 8.dp)
                            .then(
                                if (glassEnabled) {
                                    Modifier
                                        .liquidGlass(shape = RoundedCornerShape(50), level = GlassLevel.Subtle)
                                        .padding(horizontal = 14.dp, vertical = 5.dp)
                                } else {
                                    Modifier.padding(horizontal = 12.dp)
                                }
                            )
                    ) {
                        Text(
                            text = queueSource,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                IconButton(
                    onClick = onNavigateToQueue,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_queue_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Queue",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.55f))

            // SHARED ELEMENT #1: Hero Album Artwork -> MiniPlayer 44dp Thumbnail
            // Outer slot is NEVER transformed so anchors.fullArt stays 100% pure!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                // Soft chromatic halo behind cover (fades cleanly during collapse, skipped on low-end GPUs)
                if (!DevicePerf.isLowEnd) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val expand = expandProgress().coerceIn(0f, 1f)
                                val combined = artScale * 1.12f
                                scaleX = combined
                                scaleY = combined
                                alpha = (if (isPlaying) 0.52f else 0.28f) * liquidSmoothStep(0.45f, 1f, expand)
                            }
                    ) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ambientColor.copy(alpha = 0.55f),
                                    ambientColor.copy(alpha = 0.14f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height * 0.54f),
                                radius = size.minDimension * 0.56f
                            )
                        )
                    }
                }

                // Pure un-transformed anchor slot
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .aspectRatio(1f)
                        .captureLiquidAnchor({ anchors.rootOrigin() }, anchors.fullArt)
                ) {
                    // GPU-animated artwork flying directly from fullArt -> miniArt with elastic liquid squash/stretch
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = expandProgress().coerceIn(0f, 1f)
                                val collapse = 1f - p
                                val dx = dragX.value
                                val swipeRatio = (abs(dx) / 240f).coerceIn(0f, 1f)

                                if (collapse <= 0.001f) {
                                    val coverScale = artScale * (1f - swipeRatio * 0.06f)
                                    translationX = dx * 0.48f
                                    translationY = 0f
                                    rotationZ = (dx / 240f) * 4.5f
                                    scaleX = coverScale
                                    scaleY = coverScale
                                    alpha = 1f - swipeRatio * 0.24f
                                    clip = false
                                } else {
                                    val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                                    val src = anchors.fullArt
                                    val dst = anchors.miniArt
                                    val srcCx = if (src.isValid) src.centerX else sheetWidthPx * 0.5f
                                    val srcCy = if (src.isValid) src.centerY else sheetHeightPx * 0.34f
                                    val srcW = if (src.isValid) src.width else size.width.coerceAtLeast(1f)

                                    val fallbackMiniArt = 44.dp.toPx()
                                    val dstCx = if (dst.isValid) dst.centerX else (geom.bottomLeftX + 10.dp.toPx() + fallbackMiniArt * 0.5f)
                                    val dstCy = if (dst.isValid) dst.centerY else ((geom.top + geom.bottom) * 0.5f - 1.dp.toPx())
                                    val dstW = if (dst.isValid) dst.width else fallbackMiniArt

                                    // Glides down centered first (Drawings 2 & 3), then sweeps gracefully left into MiniPlayer slot (Drawing 4)
                                    val yT = liquidSmoothStep(0.0f, 0.96f, collapse)
                                    val xT = liquidSmoothStep(0.24f, 0.98f, collapse)
                                    val scaleT = liquidSmoothStep(0.04f, 0.98f, collapse)

                                    val targetScale = (dstW / srcW).coerceIn(0.08f, 1f)
                                    val baseScale = liquidLerp(artScale, targetScale, scaleT)

                                    // Authentic Drawing 3 elastic horizontal-stretch & vertical-squash mid-flight
                                    val bell = geom.stretchBell
                                    val stretchX = 1f + 0.16f * bell
                                    val stretchY = 1f - 0.18f * bell

                                    translationX = (dstCx - srcCx) * xT + dx * 0.48f * p
                                    translationY = (dstCy - srcCy) * yT
                                    rotationZ = (dx / 240f) * 4.5f * p
                                    scaleX = baseScale * stretchX
                                    scaleY = baseScale * stretchY

                                    // Compensated uniform corner radius: smoothly morphs 18.dp -> 9.dp without sharp distortion
                                    val desiredCornerDp = liquidLerp(18f, 9f, scaleT)
                                    val compensatedDp = (desiredCornerDp / baseScale.coerceAtLeast(0.10f)).coerceAtMost(96f)
                                    shape = RoundedCornerShape(compensatedDp.dp)
                                    clip = true
                                    alpha = 1f
                                }
                                cameraDistance = 14f * density
                                compositingStrategy = CompositingStrategy.Auto
                            }
                            .pointerInput(song?.id) {
                                // Strictly horizontal swipe so vertical drag anywhere on the artwork pulls the sheet down smoothly
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        val dx = dragX.value
                                        when {
                                            dx < -100f -> onNext()
                                            dx > 100f -> onPrevious()
                                        }
                                        scope.launch {
                                            dragX.animateTo(
                                                0f,
                                                tween(StudioMotion.STANDARD_MS, easing = StudioMotion.FLUID_COVER)
                                            )
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            dragX.animateTo(
                                                0f,
                                                tween(StudioMotion.STANDARD_MS, easing = StudioMotion.FLUID_COVER)
                                            )
                                        }
                                    },
                                    onHorizontalDrag = { change, amount ->
                                        change.consume()
                                        scope.launch {
                                            dragX.snapTo((dragX.value + amount).coerceIn(-240f, 240f))
                                        }
                                    }
                                )
                            }
                    ) {
                        AnimatedContent(
                            targetState = song,
                            transitionSpec = {
                                (fadeIn(tween(240, easing = StudioMotion.FLUID_COVER)) +
                                    scaleIn(
                                        animationSpec = tween(260, easing = StudioMotion.FLUID_COVER),
                                        initialScale = 0.94f
                                    )) togetherWith
                                    (fadeOut(tween(180, easing = StudioMotion.EMPHASIZED_ACCELERATE)) +
                                        scaleOut(
                                            animationSpec = tween(180, easing = StudioMotion.EMPHASIZED_ACCELERATE),
                                            targetScale = 0.96f
                                        ))
                            },
                            label = "player_cover_xfade"
                        ) { current ->
                            TrackArtwork(
                                song = current,
                                showCovers = showCovers,
                                sizePx = 600,
                                iconSize = 68.dp,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.55f))

            // Controls stage (un-transformed outer container so all child anchors stay exact)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // SHARED ELEMENT #2: Title & Artist -> MiniPlayer Title & Artist
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Pure anchor slot for Title & Artist
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                            .captureLiquidAnchor({ anchors.rootOrigin() }, anchors.fullText)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                                    if (collapse > 0.001f) {
                                        val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                                        val src = anchors.fullText
                                        val dst = anchors.miniText
                                        val srcLeft = if (src.isValid) src.left else 24.dp.toPx()
                                        val srcCy = if (src.isValid) src.centerY else sheetHeightPx * 0.66f
                                        val srcH = if (src.isValid) src.height else size.height.coerceAtLeast(1f)

                                        val dstLeft = if (dst.isValid) dst.left else (geom.bottomLeftX + 66.dp.toPx())
                                        val dstCy = if (dst.isValid) dst.centerY else ((geom.top + geom.bottom) * 0.5f - 1.dp.toPx())
                                        val dstH = if (dst.isValid) dst.height else 34.dp.toPx()

                                        val yT = liquidSmoothStep(0.05f, 0.96f, collapse)
                                        val xT = liquidSmoothStep(0.24f, 0.98f, collapse)
                                        val scaleT = liquidSmoothStep(0.08f, 0.98f, collapse)

                                        val targetScale = (dstH / srcH).coerceIn(0.56f, 0.80f)
                                        val baseScale = liquidLerp(1f, targetScale, scaleT)

                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        translationX = (dstLeft - srcLeft) * xT
                                        translationY = (dstCy - srcCy) * yT
                                        scaleX = baseScale
                                        scaleY = baseScale * (1f - 0.14f * geom.stretchBell)
                                        // Smoothly hands off crisp final typography to the MiniPlayer text overlay in the last 26%
                                        alpha = (1f - liquidSmoothStep(0.68f, 0.94f, collapse)).coerceIn(0f, 1f)
                                    }
                                }
                        ) {
                            AnimatedContent(
                                targetState = song,
                                contentKey = { it?.id },
                                transitionSpec = {
                                    (slideInVertically { it / 3 } + fadeIn(tween(260))) togetherWith
                                        (slideOutVertically { -it / 3 } + fadeOut(tween(140)))
                                },
                                label = "track_text"
                            ) { track ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                text = track?.title ?: "Not Playing",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 36.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = track?.artist ?: "",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                                }
                            }
                        }
                    }

                    val likeScale by animateFloatAsState(
                        targetValue = if (isLiked) 1.12f else 0.92f,
                        animationSpec = spring(dampingRatio = 0.4f, stiffness = 500f),
                        label = "like_scale"
                    )
                    IconButton(
                        onClick = onLikeToggle,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .graphicsLayer {
                                val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                                scaleX = likeScale * (1f - 0.25f * collapse)
                                scaleY = likeScale * (1f - 0.45f * collapse)
                                alpha = (1f - liquidSmoothStep(0.06f, 0.36f, collapse)).coerceIn(0f, 1f)
                            }
                            .testTag("player_like_button")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isLiked) "Remove favorite" else "Favorite",
                            tint = if (isLiked) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // SHARED ELEMENT #5: Precision Scrubber -> MiniPlayer Hairline Progress Track
                PlayerSeekSection(
                    song = song,
                    isPlaying = isPlaying,
                    mediaControllerProvider = mediaControllerProvider,
                    onSeek = onSeek,
                    anchors = anchors,
                    expandProgress = expandProgress,
                    geometryProvider = { collapse -> currentGeometry(sheetWidthPx, sheetHeightPx, collapse) }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Flagship Transport Controls with SHARED Play/Pause (#3) & Skip Next (#4)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                            if (collapse > 0.001f) {
                                val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                                translationX = 28.dp.toPx() * collapse
                                translationY = -(sheetHeightPx - geom.bottom) * 0.45f
                                scaleX = 1f + 0.12f * geom.stretchBell
                                scaleY = (1f - 0.55f * collapse).coerceAtLeast(0.25f)
                                alpha = (1f - liquidSmoothStep(0.14f, 0.48f, collapse)).coerceIn(0f, 1f)
                            }
                        }
                    ) {
                        TransportModeToggle(
                            active = shuffleModeEnabled,
                            icon = Icons.Default.Shuffle,
                            contentDescription = "Shuffle",
                            onClick = onShuffleToggle,
                            testTag = "player_shuffle_button"
                        )
                    }

                    // Previous button squishes beside the oval play button in Drawing 3 then dissolves smoothly
                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier
                            .size(56.dp)
                            .graphicsLayer {
                                val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                                if (collapse > 0.001f) {
                                    val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                                    val src = anchors.fullPlay
                                    val dst = anchors.miniPlay
                                    val dy = if (src.isValid && dst.isValid) (dst.centerY - src.centerY) else 0f
                                    translationX = 18.dp.toPx() * collapse
                                    translationY = dy * liquidSmoothStep(0.04f, 0.92f, collapse)
                                    scaleX = 1f + 0.16f * geom.stretchBell
                                    scaleY = (1f - 0.52f * geom.stretchBell).coerceAtLeast(0.32f)
                                    alpha = (1f - liquidSmoothStep(0.22f, 0.62f, collapse)).coerceIn(0f, 1f)
                                }
                            }
                            .testTag("player_previous_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    val playCorner by animateIntAsState(
                        targetValue = if (isPlaying) 32 else 50,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = 350f),
                        label = "play_corner"
                    )


                    // SHARED ELEMENT #3: Hero Play/Pause Circle -> Elastic Oval (Drawing 3) -> MiniPlayer Play/Pause
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .captureLiquidAnchor({ anchors.rootOrigin() }, anchors.fullPlay)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                                    if (collapse > 0.001f) {
                                        val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                                        val src = anchors.fullPlay
                                        val dst = anchors.miniPlay
                                        val srcCx = if (src.isValid) src.centerX else sheetWidthPx * 0.5f
                                        val srcCy = if (src.isValid) src.centerY else sheetHeightPx * 0.80f

                                        val dstCx = if (dst.isValid) dst.centerX else (geom.bottomRightX - 74.dp.toPx())
                                        val dstCy = if (dst.isValid) dst.centerY else ((geom.top + geom.bottom) * 0.5f - 1.dp.toPx())

                                        val yT = liquidSmoothStep(0.04f, 0.96f, collapse)
                                        val xT = liquidSmoothStep(0.24f, 0.98f, collapse)
                                        val scaleT = liquidSmoothStep(0.08f, 0.98f, collapse)

                                        // Maps 36dp full icon cleanly onto MiniPlayer's exact 26dp icon
                                        val baseScale = liquidLerp(1f, 26f / 36f, scaleT)
                                        // Distinct liquid horizontal oval stretch mid-compression (Drawing 3!)
                                        val bell = geom.stretchBell
                                        val stretchX = 1f + 0.30f * bell
                                        val stretchY = 1f - 0.32f * bell

                                        translationX = (dstCx - srcCx) * xT
                                        translationY = (dstCy - srcCy) * yT
                                        scaleX = baseScale * stretchX
                                        scaleY = baseScale * stretchY
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            // Layer A: Full-screen white hero circle + contrasting icon (dissolves cleanly into MiniPlayer icon)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                                        alpha = (1f - liquidSmoothStep(0.50f, 0.90f, collapse)).coerceIn(0f, 1f)
                                    }
                                    .clip(RoundedCornerShape(percent = playCorner))
                                    .background(MaterialTheme.colorScheme.onBackground)
                                    .heroPressClick(pressedScale = 0.91f, onClick = onPlayPauseToggle)
                                    .testTag("player_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = isPlaying,
                                    transitionSpec = {
                                        (scaleIn(initialScale = 0.5f) + fadeIn()) togetherWith
                                            (scaleOut(targetScale = 0.5f) + fadeOut())
                                    },
                                    label = "play_icon"
                                ) { playing ->
                                    Icon(
                                        imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (playing) "Pause" else "Play",
                                        tint = MaterialTheme.colorScheme.background,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            // Layer B: Crisp MiniPlayer-colored icon materializing on the exact same center
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .size(36.dp)
                                    .graphicsLayer {
                                        val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                                        alpha = liquidSmoothStep(0.46f, 0.88f, collapse)
                                    }
                            )
                        }
                    }

                    // SHARED ELEMENT #4: Skip Next -> MiniPlayer Skip Next
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .captureLiquidAnchor({ anchors.rootOrigin() }, anchors.fullNext)
                    ) {
                        IconButton(
                            onClick = onNext,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                                    if (collapse > 0.001f) {
                                        val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                                        val src = anchors.fullNext
                                        val dst = anchors.miniNext
                                        val srcCx = if (src.isValid) src.centerX else sheetWidthPx * 0.72f
                                        val srcCy = if (src.isValid) src.centerY else sheetHeightPx * 0.80f

                                        val dstCx = if (dst.isValid) dst.centerX else (geom.bottomRightX - 28.dp.toPx())
                                        val dstCy = if (dst.isValid) dst.centerY else ((geom.top + geom.bottom) * 0.5f - 1.dp.toPx())

                                        val yT = liquidSmoothStep(0.04f, 0.96f, collapse)
                                        val xT = liquidSmoothStep(0.24f, 0.98f, collapse)
                                        val scaleT = liquidSmoothStep(0.08f, 0.98f, collapse)

                                        // Maps 38dp full icon onto MiniPlayer's exact 24dp icon
                                        val baseScale = liquidLerp(1f, 24f / 38f, scaleT)
                                        val bell = geom.stretchBell

                                        translationX = (dstCx - srcCx) * xT
                                        translationY = (dstCy - srcCy) * yT
                                        scaleX = baseScale * (1f + 0.18f * bell)
                                        scaleY = baseScale * (1f - 0.22f * bell)
                                    }
                                }
                                .testTag("player_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.graphicsLayer {
                            val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                            if (collapse > 0.001f) {
                                val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                                translationX = -28.dp.toPx() * collapse
                                translationY = -(sheetHeightPx - geom.bottom) * 0.45f
                                scaleX = 1f + 0.12f * geom.stretchBell
                                scaleY = (1f - 0.55f * collapse).coerceAtLeast(0.25f)
                                alpha = (1f - liquidSmoothStep(0.14f, 0.48f, collapse)).coerceIn(0f, 1f)
                            }
                        }
                    ) {
                        TransportModeToggle(
                            active = repeatMode != 0,
                            icon = if (repeatMode == 2) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            contentDescription = "Repeat",
                            onClick = onRepeatToggle,
                            testTag = "player_repeat_button"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Bottom 5 Utility Icons: ride UP with the slower-rising bottom edge,
                // squish vertically into tiny dots (Drawing 3!), then dissolve cleanly before landing
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                            if (collapse > 0.001f) {
                                val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                                translationY = -(sheetHeightPx - geom.bottom) * 0.92f
                                scaleY = (1f - 0.72f * liquidSmoothStep(0.05f, 0.62f, collapse)).coerceAtLeast(0.20f)
                                scaleX = 1f - 0.08f * collapse
                                alpha = (1f - liquidSmoothStep(0.34f, 0.68f, collapse)).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    val utilityRow: @Composable () -> Unit = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (glassEnabled) 8.dp else 0.dp, vertical = if (glassEnabled) 2.dp else 0.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (playbackSpeed != 1.0f) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                        else Color.Transparent
                                    )
                                    .clickable { showSpeedDialog = true }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("player_speed_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${if (playbackSpeed % 1f == 0f) playbackSpeed.toInt() else playbackSpeed}x",
                                    style = TabularCaption,
                                    fontWeight = FontWeight.Bold,
                                    color = if (playbackSpeed != 1.0f) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.74f)
                                )
                            }

                            IconButton(
                                onClick = onNavigateToEqualizer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_eq_button")
                            ) {
                                Icon(
                                    Icons.Default.GraphicEq,
                                    contentDescription = "Equalizer",
                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.76f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = onNavigateToSleepTimer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_sleep_button")
                            ) {
                                Icon(
                                    Icons.Default.Bedtime,
                                    contentDescription = "Sleep timer",
                                    tint = if (sleepActive) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.76f),
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            IconButton(
                                onClick = onAddToPlaylist,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_add_playlist_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.PlaylistAdd,
                                    contentDescription = "Add to playlist",
                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.76f),
                                    modifier = Modifier.size(23.dp)
                                )
                            }

                            IconButton(
                                onClick = onShowTrackInfo,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_info_button")
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = "Song info",
                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.76f),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }

                    if (glassEnabled) {
                        FrostedGlassContainer(
                            shape = CircleShape,
                            level = GlassLevel.Floating,
                            blurRadius = 22.dp,
                            tintOverride = ambientColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            utilityRow()
                        }
                    } else {
                        utilityRow()
                    }
                }

                if (sleepActive) {
                    Text(
                        text = if (sleepAfterCurrentTrack) "Pausing after this song"
                        else "Sleep in ${formatCountdown(sleepTimerRemainingMs)}",
                        style = TabularCaption,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .graphicsLayer {
                                val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                                alpha = (1f - liquidSmoothStep(0.05f, 0.28f, collapse)).coerceIn(0f, 1f)
                            }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Crisp MiniPlayer Title & Artist handoff overlay: positioned at exact miniText coordinates
        // and crossfading in smoothly during the final 30% so font weight & ellipsis land at 0px precision
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                    val appear = liquidSmoothStep(0.66f, 0.96f, collapse)
                    alpha = appear
                    if (appear > 0.001f) {
                        val geom = currentGeometry(sheetWidthPx, sheetHeightPx, collapse)
                        val dst = anchors.miniText
                        val targetLeft = if (dst.isValid) dst.left else (geom.bottomLeftX + 66.dp.toPx())
                        val targetCy = if (dst.isValid) dst.centerY else ((geom.top + geom.bottom) * 0.5f - 1.dp.toPx())
                        translationX = targetLeft
                        translationY = targetCy - size.height * 0.5f
                        scaleY = 0.88f + 0.12f * appear
                    }
                }
                .padding(end = 196.dp)
        ) {
            Text(
                text = song?.title ?: "Not Playing",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song?.artist ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        GlassAlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    speeds.forEach { speed ->
                        val selected = speed == playbackSpeed
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable {
                                    onSpeedChange(speed)
                                    showSpeedDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${speed}x",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun TransportModeToggle(
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    val dotScale by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(StudioMotion.FAST_MS, easing = StudioMotion.TACTILE_SNAP),
        label = "mode_dot"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.56f),
                modifier = Modifier.size(22.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(4.dp)
                .graphicsLayer {
                    scaleX = dotScale
                    scaleY = dotScale
                    alpha = dotScale
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
private fun PlayerSeekSection(
    song: Song?,
    isPlaying: Boolean,
    mediaControllerProvider: () -> MediaController?,
    onSeek: (Long) -> Unit,
    anchors: LiquidMorphAnchors,
    expandProgress: () -> Float,
    geometryProvider: (Float) -> LiquidContainerGeometry
) {
    var resolvedDuration by remember(song?.id, song?.duration) {
        mutableLongStateOf((song?.duration ?: 0L).coerceAtLeast(1L))
    }
    var positionMs by remember(song?.id) { mutableLongStateOf(0L) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(song?.id, isPlaying) {
        val c = mediaControllerProvider()
        positionMs = try { c?.currentPosition ?: 0L } catch (_: Throwable) { 0L }
        val ctrlDur = try { c?.duration ?: 0L } catch (_: Throwable) { 0L }
        if (ctrlDur > 0L) resolvedDuration = ctrlDur

        val pollMs = DevicePerf.scrubberPollMs
        while (isPlaying) {
            delay(pollMs)
            if (!isDragging) {
                val controller = mediaControllerProvider()
                positionMs = try { controller?.currentPosition ?: 0L } catch (_: Throwable) { 0L }
                val d = try { controller?.duration ?: 0L } catch (_: Throwable) { 0L }
                if (d > 0L) resolvedDuration = d
            }
        }
    }

    val safeDuration = resolvedDuration.coerceAtLeast(1L)
    val currentFraction = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Pure anchor slot for scrubber -> glides down to bottom edge of morphing card as hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .captureLiquidAnchor({ anchors.rootOrigin() }, anchors.fullScrubber)
        ) {
            VragScrubber(
                value = currentFraction,
                onValueChange = {
                    isDragging = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    val targetMs = (dragFraction * safeDuration).toLong()
                    positionMs = targetMs
                    isDragging = false
                    onSeek(targetMs)
                },
                activeColor = MaterialTheme.colorScheme.onBackground,
                inactiveColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.20f),
                modifier = Modifier
                    .graphicsLayer {
                        val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                        if (collapse > 0.001f) {
                            val geom = geometryProvider(collapse)
                            val src = anchors.fullScrubber
                            val dst = anchors.miniProgress
                            val srcCy = if (src.isValid) src.centerY else 0f
                            val dstCy = if (dst.isValid) dst.centerY else (geom.bottom - 1.dp.toPx())
                            if (src.isValid) {
                                translationY = (dstCy - srcCy) * liquidSmoothStep(0.06f, 0.98f, collapse)
                            }
                            scaleY = liquidLerp(1f, 0.35f, liquidSmoothStep(0.15f, 0.95f, collapse))
                            alpha = (1f - liquidSmoothStep(0.55f, 0.92f, collapse)).coerceIn(0f, 1f)
                        }
                    }
                    .testTag("player_seek_slider")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    val collapse = 1f - expandProgress().coerceIn(0f, 1f)
                    alpha = (1f - liquidSmoothStep(0.04f, 0.28f, collapse)).coerceIn(0f, 1f)
                },
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val displayPos = if (isDragging) (dragFraction * safeDuration).toLong() else positionMs
            Text(
                text = formatDuration(displayPos),
                style = TabularCaption,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f)
            )
            Text(
                text = formatDuration(if (resolvedDuration > 1L) resolvedDuration else (song?.duration ?: 0L)),
                style = TabularCaption,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f)
            )
        }
    }
}
