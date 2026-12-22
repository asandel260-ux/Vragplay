package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.Song
import com.example.ui.MusicViewModel
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackInfoBottomSheet
import com.example.ui.components.shareTrackIntent
import com.example.ui.theme.DynamicGlassBackdrop
import com.example.ui.theme.FrostedGlassContainer
import com.example.ui.theme.GlassAlertDialog
import com.example.ui.theme.GlassLevel
import com.example.ui.theme.LocalGlassEnabled
import com.example.ui.theme.VragTheme
import com.example.ui.theme.glassScreenBackground
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.rememberSongAlbumPalette
import kotlinx.coroutines.launch

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Search : Screen("search")
    data object Library : Screen("library")
    data object Profile : Screen("profile")
    data object Settings : Screen("settings")
    data object Player : Screen("player")
    data object Liked : Screen("liked")
    data object Equalizer : Screen("equalizer")
    data object SleepTimer : Screen("sleeptimer")
    data object Queue : Screen("queue")
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun MainScreen(
    viewModel: MusicViewModel,
    isInPipMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsState()
    val accentColor by viewModel.accentColor.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val isLoadingLibrary by viewModel.isLoadingLibrary.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val showCovers by viewModel.showCovers.collectAsState()
    val glassmorphismEnabled by viewModel.glassmorphismEnabled.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    val albumPalette = rememberSongAlbumPalette(
        song = currentSong ?: songs.firstOrNull(),
        showCovers = showCovers,
        fallback = accentColor
    )

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingLibraryTab by remember { mutableIntStateOf(0) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.loadMedia(includeBuiltInDemoIfEmpty = true)
    }

    val importAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importAudioFiles(uris)
        }
    }

    val launchAudioImport = {
        importAudioLauncher.launch(arrayOf("audio/*"))
    }

    LaunchedEffect(Unit) {
        viewModel.initializeController(context)
        val neededPermissions = buildList {
            val audioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
            if (ContextCompat.checkSelfPermission(context, audioPerm) != PackageManager.PERMISSION_GRANTED) {
                add(audioPerm)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (neededPermissions.isNotEmpty()) {
            permissionsLauncher.launch(neededPermissions.toTypedArray())
        }
        viewModel.loadMedia(includeBuiltInDemoIfEmpty = true)
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    VragTheme(
        themeMode = themeMode,
        accentColor = accentColor,
        glassmorphismEnabled = glassmorphismEnabled,
        albumPalette = albumPalette
    ) {
        if (isInPipMode) {
            PipCompactPlayer(
                song = currentSong,
                isPlaying = isPlaying,
                showCovers = showCovers,
                onPrevious = { viewModel.playPrevious() },
                onPlayPause = { viewModel.togglePlayback() },
                onNext = { viewModel.playNext() }
            )
            return@VragTheme
        }

        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val scope = rememberCoroutineScope()

        // Continuous 0f..1f GPU-driven expansion state for the interactive Now Playing overlay sheet
        val playerProgress = remember { Animatable(0f) }
        var isPlayerOpen by remember { mutableStateOf(false) }
        var reopenPlayerAfterSubScreen by remember { mutableStateOf(false) }
        val playerSubRoutes = remember {
            setOf(Screen.Queue.route, Screen.Equalizer.route, Screen.SleepTimer.route)
        }
        val isOnPlayerSubRoute = currentRoute in playerSubRoutes
        // Gated strictly on boolean state so playerProgress.value is read ONLY in graphicsLayer (0 recompositions/frame)
        val shouldShowPlayerOverlay = isPlayerOpen && !isOnPlayerSubRoute

        val songToAddToPlaylist by viewModel.songToAddToPlaylist.collectAsState()
        val songInfoTarget by viewModel.songInfoTarget.collectAsState()
        val playlists by viewModel.playlists.collectAsState()

        val topNavItems = remember {
            listOf(
                TopNavItem(Screen.Home.route, "Listen", Icons.Filled.Home, Icons.Outlined.Home),
                TopNavItem(Screen.Search.route, "Search", Icons.Filled.Search, Icons.Outlined.Search),
                TopNavItem(Screen.Library.route, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
                TopNavItem(Screen.Profile.route, "Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart)
            )
        }

        val morphAnchors = remember { LiquidMorphAnchors() }
        val dragVelocityNorm = remember { Animatable(0f) }
        val liquidSettle = remember { Animatable(0f) }
        var isLiquidSettling by remember { mutableStateOf(false) }
        var containerSize by remember { mutableStateOf(IntSize.Zero) }

        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { containerSize = it }
                .onPlaced { coords ->
                    val pos = coords.positionInRoot()
                    morphAnchors.rootLeft = pos.x
                    morphAnchors.rootTop = pos.y
                }
        ) {
            val density = LocalDensity.current
            val useNavRail = with(density) { containerSize.width.toDp() >= 600.dp }
            val containerHeightPx = containerSize.height.toFloat().coerceAtLeast(1f)
            var navBarHeightPx by remember { mutableFloatStateOf(0f) }

            val activeNavBarHeightPx: () -> Float = {
                if (useNavRail) 0f
                else if (navBarHeightPx > 1f) navBarHeightPx
                else with(density) { 72.dp.toPx() }
            }
            val dragTravelPx: () -> Float = {
                if (morphAnchors.miniCard.isValid) {
                    morphAnchors.miniCard.top.coerceAtLeast(containerHeightPx * 0.55f)
                } else {
                    val navH = activeNavBarHeightPx()
                    val fallbackMiniH = with(density) { 64.dp.toPx() }
                    val bottomMargin = with(density) { 6.dp.toPx() }
                    (containerHeightPx - navH - bottomMargin - fallbackMiniH).coerceAtLeast(containerHeightPx * 0.55f)
                }
            }

            val openPlayer: () -> Unit = {
                reopenPlayerAfterSubScreen = false
                isPlayerOpen = true
                scope.launch {
                    launch { dragVelocityNorm.snapTo(-0.55f) }
                    launch {
                        dragVelocityNorm.animateTo(
                            0f,
                            spring(dampingRatio = 0.72f, stiffness = 200f)
                        )
                    }
                    playerProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.88f,
                            stiffness = 185f
                        )
                    )
                }
            }

            val closePlayer: (Float) -> Unit = { velocityPxPerSec ->
                scope.launch {
                    val travel = dragTravelPx()
                    val initialVel = (-velocityPxPerSec / travel).coerceIn(-4.8f, 1.4f)
                    launch {
                        dragVelocityNorm.animateTo(
                            0f,
                            spring(dampingRatio = 0.70f, stiffness = 210f)
                        )
                    }
                    playerProgress.animateTo(
                        targetValue = 0f,
                        initialVelocity = initialVel,
                        animationSpec = spring(
                            dampingRatio = 0.90f,
                            stiffness = 190f
                        )
                    )
                    if (playerProgress.value <= 0.001f) {
                        isPlayerOpen = false
                        // Soft damped liquid cushion settle as the morphed pill rests into its dock slot
                        isLiquidSettling = true
                        try {
                            liquidSettle.snapTo(0.85f)
                            liquidSettle.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = 0.56f,
                                    stiffness = 240f
                                )
                            )
                        } finally {
                            isLiquidSettling = false
                        }
                    }
                }
            }

            val onPlayerDragDelta: (Float) -> Unit = { dragAmountY ->
                // Locked 1:1 to top-edge travel distance from screen top into MiniPlayer top
                val next = (playerProgress.value - dragAmountY / dragTravelPx()).coerceIn(0f, 1f)
                if (next > 0.001f && !isPlayerOpen) {
                    isPlayerOpen = true
                }
                val velSample = (dragAmountY / with(density) { 26.dp.toPx() }).coerceIn(-1.4f, 1.4f)
                scope.launch {
                    playerProgress.snapTo(next)
                    dragVelocityNorm.snapTo(dragVelocityNorm.value * 0.55f + velSample * 0.45f)
                }
            }

            val onPlayerDragEnd: (Float) -> Unit = { velocityY ->
                val shouldDismiss = velocityY > 460f || (velocityY > -340f && playerProgress.value < 0.72f)
                if (shouldDismiss) {
                    closePlayer(velocityY)
                } else {
                    isPlayerOpen = true
                    scope.launch {
                        launch {
                            dragVelocityNorm.animateTo(
                                0f,
                                spring(dampingRatio = 0.72f, stiffness = 220f)
                            )
                        }
                        val initialVel = (-velocityY / dragTravelPx()).coerceIn(-1.4f, 4.8f)
                        playerProgress.animateTo(
                            targetValue = 1f,
                            initialVelocity = initialVel,
                            animationSpec = spring(
                                dampingRatio = 0.88f,
                                stiffness = 200f
                            )
                        )
                    }
                }
            }

            val onMiniPlayerDragEnd: (Float) -> Unit = { velocityY ->
                val shouldOpen = velocityY < -360f || (velocityY < 300f && playerProgress.value > 0.16f)
                if (shouldOpen) {
                    isPlayerOpen = true
                    scope.launch {
                        launch {
                            dragVelocityNorm.animateTo(
                                0f,
                                spring(dampingRatio = 0.72f, stiffness = 220f)
                            )
                        }
                        val initialVel = (-velocityY / dragTravelPx()).coerceIn(0f, 4.8f)
                        playerProgress.animateTo(
                            targetValue = 1f,
                            initialVelocity = initialVel,
                            animationSpec = spring(
                                dampingRatio = 0.88f,
                                stiffness = 200f
                            )
                        )
                    }
                } else {
                    closePlayer(velocityY)
                }
            }

            val handleTopTabSelect: (String) -> Unit = { route ->
                reopenPlayerAfterSubScreen = false
                if (isPlayerOpen) {
                    closePlayer(0f)
                }
                navigateToTopTab(navController, route)
            }

            LaunchedEffect(isOnPlayerSubRoute) {
                if (!isOnPlayerSubRoute && reopenPlayerAfterSubScreen) {
                    reopenPlayerAfterSubScreen = false
                    openPlayer()
                }
            }

            BackHandler(enabled = isPlayerOpen && !isOnPlayerSubRoute) {
                closePlayer(0f)
            }

            // Reactive, hardware-accelerated dynamic album-art mesh backdrop behind the entire app
            DynamicGlassBackdrop(
                palette = albumPalette,
                isPlaying = isPlaying,
                themeMode = themeMode,
                modifier = Modifier.fillMaxSize()
            )

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = if (glassmorphismEnabled) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.52f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        topNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { handleTopTabSelect(item.route) },
                                icon = {
                                    Icon(
                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = glassScreenBackground(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        // MiniPlayer stays un-translated in its resting slot so LiquidMorphAnchors
                        // remain 100% pixel-exact; hides cleanly while the fluid morph overlay is active
                        // and takes over at exact 0.00px parity with a soft damped liquid settle cushion.
                        Column {
                            AnimatedVisibility(
                                visible = currentSong != null,
                                enter = slideInVertically(
                                    StudioMotion.emphasizedEnterSpec(StudioMotion.STANDARD_MS)
                                ) { it } + fadeIn(
                                    StudioMotion.emphasizedEnterSpec(StudioMotion.FAST_MS)
                                ),
                                exit = slideOutVertically(
                                    StudioMotion.emphasizedExitSpec(StudioMotion.FAST_MS)
                                ) { it } + fadeOut(
                                    StudioMotion.emphasizedExitSpec(StudioMotion.MICRO_MS)
                                )
                            ) {
                                currentSong?.let { song ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (shouldShowPlayerOverlay || isLiquidSettling) {
                                                    Modifier.graphicsLayer {
                                                        if (shouldShowPlayerOverlay) {
                                                            alpha = 0f
                                                        } else {
                                                            val s = liquidSettle.value
                                                            scaleX = 1f + 0.018f * s
                                                            scaleY = 1f - 0.048f * s
                                                            transformOrigin = TransformOrigin(0.5f, 1f)
                                                            alpha = 1f
                                                        }
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        MiniPlayer(
                                            song = song,
                                            isPlaying = isPlaying,
                                            showCovers = showCovers,
                                            mediaControllerProvider = { viewModel.mediaController },
                                            onPlayPauseToggle = { viewModel.togglePlayback() },
                                            onNext = { viewModel.playNext() },
                                            onPrevious = { viewModel.playPrevious() },
                                            onPlayerClick = openPlayer,
                                            onVerticalDragDelta = onPlayerDragDelta,
                                            onVerticalDragEnd = onMiniPlayerDragEnd,
                                            anchors = morphAnchors
                                        )
                                    }
                                }
                            }

                            if (!useNavRail) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onSizeChanged {
                                            navBarHeightPx = it.height.toFloat()
                                            morphAnchors.navBarHeightPx = it.height.toFloat()
                                        }
                                        .then(
                                            if (shouldShowPlayerOverlay) {
                                                Modifier.graphicsLayer {
                                                    val p = playerProgress.value.coerceIn(0f, 1f)
                                                    val collapse = 1f - p
                                                    // Exact same slower bottom-rise curve as the liquid container's bottom edge
                                                    val bottomProgress = liquidBottomProgress(collapse)
                                                    val navH = if (navBarHeightPx > 1f) navBarHeightPx else 72.dp.toPx()
                                                    translationY = (1f - bottomProgress) * navH
                                                    alpha = liquidSmoothStep(0.03f, 0.48f, bottomProgress)
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    VragBottomBar(
                                        items = topNavItems,
                                        currentRoute = currentRoute,
                                        onSelect = handleTopTabSelect
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    if (isLoadingLibrary && songs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        NavHost(
                            navController = navController,
                            startDestination = Screen.Home.route,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .then(
                                    if (shouldShowPlayerOverlay) {
                                        Modifier.graphicsLayer {
                                            val p = playerProgress.value.coerceIn(0f, 1f)
                                            val depthScale = 1f - 0.04f * p
                                            scaleX = depthScale
                                            scaleY = depthScale
                                            alpha = 1f - 0.24f * p
                                            transformOrigin = TransformOrigin(0.5f, 0.38f)
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            enterTransition = {
                                val dir = tabDirection(initialState.destination.route, targetState.destination.route)
                                slideInHorizontally(StudioMotion.emphasizedEnterSpec()) { dir * it / 8 } +
                                    fadeIn(StudioMotion.standardSpec())
                            },
                            exitTransition = {
                                val dir = tabDirection(initialState.destination.route, targetState.destination.route)
                                slideOutHorizontally(StudioMotion.standardSpec(StudioMotion.FAST_MS)) { -dir * it / 12 } +
                                    fadeOut(StudioMotion.standardSpec(StudioMotion.MICRO_MS))
                            },
                            popEnterTransition = {
                                val dir = tabDirection(initialState.destination.route, targetState.destination.route)
                                slideInHorizontally(StudioMotion.emphasizedEnterSpec()) { dir * it / 8 } +
                                    fadeIn(StudioMotion.standardSpec())
                            },
                            popExitTransition = {
                                val dir = tabDirection(initialState.destination.route, targetState.destination.route)
                                slideOutHorizontally(StudioMotion.standardSpec(StudioMotion.FAST_MS)) { -dir * it / 12 } +
                                    fadeOut(StudioMotion.standardSpec(StudioMotion.MICRO_MS))
                            }
                        ) {
                            composable(Screen.Home.route) {
                                HomeContent(
                                    songs = songs,
                                    currentSong = currentSong,
                                    isPlaying = isPlaying,
                                    viewModel = viewModel,
                                    onSongClick = { song, list, source ->
                                        viewModel.playFromList(song, list, source)
                                        openPlayer()
                                    },
                                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                                    onNavigateToEqualizer = { navController.navigate(Screen.Equalizer.route) },
                                    onNavigateToLibrary = { handleTopTabSelect(Screen.Library.route) },
                                    onNavigateToPlaylists = {
                                        pendingLibraryTab = 1
                                        handleTopTabSelect(Screen.Library.route)
                                    },
                                    onNavigateToPlayer = openPlayer,
                                    onNavigateToLiked = { navController.navigate(Screen.Liked.route) }
                                )
                            }

                            composable(Screen.Search.route) {
                                SearchContent(
                                    songs = songs,
                                    viewModel = viewModel,
                                    onSongClick = { song, list, source ->
                                        viewModel.playFromList(song, list, source)
                                        openPlayer()
                                    }
                                )
                            }

                            composable(Screen.Library.route) {
                                LibraryContent(
                                    songs = songs,
                                    title = "Library",
                                    viewModel = viewModel,
                                    initialTabIndex = pendingLibraryTab,
                                    onInitialTabConsumed = { pendingLibraryTab = 0 },
                                    onPlayFromList = { song, list, source, playlistId ->
                                        viewModel.playFromList(song, list, source, playlistId)
                                        openPlayer()
                                    },
                                    onImportAudio = launchAudioImport,
                                    onNavigateToPlayer = openPlayer
                                )
                            }

                            composable(
                                route = Screen.Liked.route,
                                enterTransition = {
                                    slideInHorizontally(StudioMotion.emphasizedEnterSpec(StudioMotion.STANDARD_MS)) { it / 5 } +
                                        fadeIn(StudioMotion.emphasizedEnterSpec(StudioMotion.FAST_MS))
                                },
                                exitTransition = { fadeOut(StudioMotion.standardSpec(StudioMotion.MICRO_MS)) },
                                popEnterTransition = { fadeIn(StudioMotion.standardSpec(StudioMotion.FAST_MS)) },
                                popExitTransition = {
                                    slideOutHorizontally(StudioMotion.emphasizedExitSpec(StudioMotion.FAST_MS)) { it / 5 } +
                                        fadeOut(StudioMotion.emphasizedExitSpec(StudioMotion.MICRO_MS))
                                }
                            ) {
                                val likedIds by viewModel.likedSongs.collectAsState()
                                val favSongs = remember(songs, likedIds) { songs.filter { it.id in likedIds } }
                                LibraryContent(
                                    songs = favSongs,
                                    title = "Favorites",
                                    viewModel = viewModel,
                                    isLikedSection = true,
                                    onBack = { navController.popBackStack() },
                                    onPlayFromList = { song, list, source, playlistId ->
                                        viewModel.playFromList(song, list, source, playlistId)
                                        openPlayer()
                                    },
                                    onImportAudio = launchAudioImport,
                                    onNavigateToPlayer = openPlayer
                                )
                            }

                            composable(Screen.Profile.route) {
                                StatsContent(
                                    songs = songs,
                                    viewModel = viewModel,
                                    onSongClick = { song, list, source ->
                                        viewModel.playFromList(song, list, source)
                                        openPlayer()
                                    }
                                )
                            }

                            composable(
                                route = Screen.Settings.route,
                                enterTransition = {
                                    slideInHorizontally(StudioMotion.emphasizedEnterSpec(StudioMotion.STANDARD_MS)) { it / 5 } +
                                        fadeIn(StudioMotion.emphasizedEnterSpec(StudioMotion.FAST_MS))
                                },
                                exitTransition = { fadeOut(StudioMotion.standardSpec(StudioMotion.MICRO_MS)) },
                                popEnterTransition = { fadeIn(StudioMotion.standardSpec(StudioMotion.FAST_MS)) },
                                popExitTransition = {
                                    slideOutHorizontally(StudioMotion.emphasizedExitSpec(StudioMotion.FAST_MS)) { it / 5 } +
                                        fadeOut(StudioMotion.emphasizedExitSpec(StudioMotion.MICRO_MS))
                                }
                            ) {
                                SettingsContent(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onNavigateToEqualizer = { navController.navigate(Screen.Equalizer.route) },
                                    onNavigateToSleepTimer = { navController.navigate(Screen.SleepTimer.route) },
                                    onImportAudio = launchAudioImport
                                )
                            }

                            composable(
                                route = Screen.Equalizer.route,
                                enterTransition = {
                                    slideInHorizontally(StudioMotion.emphasizedEnterSpec(StudioMotion.STANDARD_MS)) { it / 5 } +
                                        fadeIn(StudioMotion.emphasizedEnterSpec(StudioMotion.FAST_MS))
                                },
                                exitTransition = { fadeOut(StudioMotion.standardSpec(StudioMotion.MICRO_MS)) },
                                popEnterTransition = { fadeIn(StudioMotion.standardSpec(StudioMotion.FAST_MS)) },
                                popExitTransition = {
                                    slideOutHorizontally(StudioMotion.emphasizedExitSpec(StudioMotion.FAST_MS)) { it / 5 } +
                                        fadeOut(StudioMotion.emphasizedExitSpec(StudioMotion.MICRO_MS))
                                }
                            ) {
                                EqualizerContent(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = Screen.SleepTimer.route,
                                enterTransition = {
                                    slideInHorizontally(StudioMotion.emphasizedEnterSpec(StudioMotion.STANDARD_MS)) { it / 5 } +
                                        fadeIn(StudioMotion.emphasizedEnterSpec(StudioMotion.FAST_MS))
                                },
                                exitTransition = { fadeOut(StudioMotion.standardSpec(StudioMotion.MICRO_MS)) },
                                popEnterTransition = { fadeIn(StudioMotion.standardSpec(StudioMotion.FAST_MS)) },
                                popExitTransition = {
                                    slideOutHorizontally(StudioMotion.emphasizedExitSpec(StudioMotion.FAST_MS)) { it / 5 } +
                                        fadeOut(StudioMotion.emphasizedExitSpec(StudioMotion.MICRO_MS))
                                }
                            ) {
                                SleepTimerContent(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = Screen.Queue.route,
                                enterTransition = {
                                    slideInHorizontally(StudioMotion.emphasizedEnterSpec(StudioMotion.STANDARD_MS)) { it / 5 } +
                                        fadeIn(StudioMotion.emphasizedEnterSpec(StudioMotion.FAST_MS))
                                },
                                exitTransition = { fadeOut(StudioMotion.standardSpec(StudioMotion.MICRO_MS)) },
                                popEnterTransition = { fadeIn(StudioMotion.standardSpec(StudioMotion.FAST_MS)) },
                                popExitTransition = {
                                    slideOutHorizontally(StudioMotion.emphasizedExitSpec(StudioMotion.FAST_MS)) { it / 5 } +
                                        fadeOut(StudioMotion.emphasizedExitSpec(StudioMotion.MICRO_MS))
                                }
                            ) {
                                val queueSongs by viewModel.queue.collectAsState()
                                val queueSource by viewModel.activeQueueSource.collectAsState()
                                QueueContent(
                                    songs = queueSongs,
                                    currentSong = currentSong,
                                    isPlaying = isPlaying,
                                    queueSource = queueSource,
                                    showCovers = showCovers,
                                    onSongClick = { index, _ -> viewModel.playSongAtIndex(index) },
                                    onMoveQueueItem = { from, to -> viewModel.moveQueueItem(from, to) },
                                    onRemoveQueueItem = { idx -> viewModel.removeQueueItem(idx) },
                                    onClearUpcoming = { viewModel.clearUpcomingQueue() },
                                    onSaveAsPlaylist = { name -> viewModel.saveQueueAsPlaylist(name) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }

            // Full-screen interactive Now Playing overlay sheet gliding 1:1 above NavHost & bottom dock
            if (shouldShowPlayerOverlay) {
                val likedSongs by viewModel.likedSongs.collectAsState()
                val repeatMode by viewModel.repeatMode.collectAsState()
                val shuffleModeEnabled by viewModel.shuffleModeEnabled.collectAsState()
                val playbackSpeed by viewModel.playbackSpeed.collectAsState()
                val queueSource by viewModel.activeQueueSource.collectAsState()
                val sleepRemaining by viewModel.sleepTimerRemainingMs.collectAsState()
                val sleepAfterTrack by viewModel.sleepAfterCurrentTrack.collectAsState()

                val openSubScreenFromPlayer: (String) -> Unit = { route ->
                    reopenPlayerAfterSubScreen = true
                    isPlayerOpen = false
                    scope.launch { playerProgress.snapTo(0f) }
                    navController.navigate(route)
                }

                PlayerContent(
                    song = currentSong,
                    isPlaying = isPlaying,
                    queueSource = queueSource,
                    isLiked = currentSong?.let { it.id in likedSongs } == true,
                    repeatMode = repeatMode,
                    shuffleModeEnabled = shuffleModeEnabled,
                    playbackSpeed = playbackSpeed,
                    showCovers = showCovers,
                    sleepTimerRemainingMs = sleepRemaining,
                    sleepAfterCurrentTrack = sleepAfterTrack,
                    mediaControllerProvider = { viewModel.mediaController },
                    onPlayPauseToggle = { viewModel.togglePlayback() },
                    onNext = { viewModel.playNext() },
                    onPrevious = { viewModel.playPrevious() },
                    onSeek = { viewModel.seekTo(it) },
                    onLikeToggle = { currentSong?.let { viewModel.toggleLike(it.id) } },
                    onRepeatToggle = { viewModel.toggleRepeatMode() },
                    onShuffleToggle = { viewModel.toggleShuffleMode() },
                    onSpeedChange = { viewModel.setPlaybackSpeed(it) },
                    onAddToPlaylist = { currentSong?.let { viewModel.requestAddToPlaylist(it) } },
                    onShowTrackInfo = { currentSong?.let { viewModel.showSongInfo(it) } },
                    onNavigateToQueue = { openSubScreenFromPlayer(Screen.Queue.route) },
                    onNavigateToEqualizer = { openSubScreenFromPlayer(Screen.Equalizer.route) },
                    onNavigateToSleepTimer = { openSubScreenFromPlayer(Screen.SleepTimer.route) },
                    onBack = { closePlayer(0f) },
                    anchors = morphAnchors,
                    expandProgress = { playerProgress.value },
                    dragVelocityNorm = { dragVelocityNorm.value },
                    liquidSettle = { liquidSettle.value },
                    onVerticalDragDelta = onPlayerDragDelta,
                    onVerticalDragEnd = onPlayerDragEnd
                )
            }
        }

        // Global Add-to-Playlist Dialog
        songToAddToPlaylist?.let { targetSong ->
            var showNewInput by remember { mutableStateOf(false) }
            var newName by remember { mutableStateOf("") }

            GlassAlertDialog(
                onDismissRequest = { viewModel.requestAddToPlaylist(null) },
                title = { Text("Add to Playlist") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = targetSong.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (playlists.isEmpty() && !showNewInput) {
                            Text(
                                text = "Create a playlist below to add this song.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (playlists.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(playlists, key = { it.id }) { playlist ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .liquidGlass(
                                                shape = RoundedCornerShape(12.dp),
                                                level = GlassLevel.Subtle
                                            )
                                            .clickable {
                                                viewModel.addSongToPlaylist(playlist.id, targetSong.id)
                                                viewModel.requestAddToPlaylist(null)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = playlist.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${playlist.songIds.size}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (showNewInput) {
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                label = { Text("Playlist name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                },
                confirmButton = {
                    if (showNewInput) {
                        Button(
                            onClick = {
                                val created = viewModel.createPlaylist(newName, listOf(targetSong.id))
                                if (created != null) {
                                    viewModel.requestAddToPlaylist(null)
                                }
                            },
                            enabled = newName.isNotBlank()
                        ) {
                            Text("Create & Add")
                        }
                    } else {
                        Button(onClick = { showNewInput = true }) {
                            Text("New Playlist")
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            if (showNewInput) showNewInput = false
                            else viewModel.requestAddToPlaylist(null)
                        }
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Global Song Info Sheet
        songInfoTarget?.let { infoSong ->
            TrackInfoBottomSheet(
                song = infoSong,
                showCovers = showCovers,
                onDismiss = { viewModel.showSongInfo(null) },
                onShare = { shareTrackIntent(context, infoSong) }
            )
        }
    }
}

/**
 * Slim, flagship-grade Bottom Navigation Bar:
 * - No bulky 80dp slab or clunky Material3 oval indicator pills
 * - Crisp 0.5dp top hairline separator + safe navigationBarsPadding()
 * - Generous 48dp+ touch targets with filled/outlined iconography and clean label contrast
 */
@Composable
private fun VragBottomBar(
    items: List<TopNavItem>,
    currentRoute: String?,
    onSelect: (String) -> Unit
) {
    val glassEnabled = LocalGlassEnabled.current

    val navRowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val tint = if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                val interactionSource = remember { MutableInteractionSource() }
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 1f,
                    animationSpec = tween(StudioMotion.FAST_MS, easing = StudioMotion.TACTILE_SNAP),
                    label = "nav_icon_scale_${item.route}"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = false, radius = 32.dp),
                            onClick = { onSelect(item.route) }
                        )
                        .testTag("nav_${item.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = if (selected) MaterialTheme.colorScheme.primary else tint,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else tint,
                        maxLines = 1
                    )
                }
            }
        }
    }

    if (glassEnabled) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 8.dp)
        ) {
            FrostedGlassContainer(
                shape = RoundedCornerShape(24.dp),
                level = GlassLevel.Floating,
                blurRadius = 28.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                navRowContent()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
        ) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            navRowContent()
        }
    }
}

private val TOP_LEVEL_ROUTES = setOf(
    Screen.Home.route,
    Screen.Search.route,
    Screen.Library.route,
    Screen.Profile.route
)

private val TAB_ORDER = listOf("home", "search", "library", "profile", "settings")

/** +1 when moving right along the tab bar (or deeper), -1 when moving back. */
private fun tabDirection(from: String?, to: String?): Int {
    val a = TAB_ORDER.indexOf(from)
    val b = TAB_ORDER.indexOf(to)
    return if ((b >= 0 && b < a) || (a < 0 && b >= 0)) -1 else 1
}

private fun navigateToTopTab(navController: NavHostController, route: String) {
    val currentRoute = navController.currentBackStackEntry?.destination?.route
    if (route == Screen.Home.route) {
        // Exit Settings or any nested screen directly back to the main Home menu
        val popped = navController.popBackStack(Screen.Home.route, inclusive = false)
        if (!popped && currentRoute != Screen.Home.route) {
            navController.navigate(Screen.Home.route) {
                popUpTo(navController.graph.startDestinationId) {
                    inclusive = false
                    saveState = false
                }
                launchSingleTop = true
                restoreState = false
            }
        }
        return
    }
    val fromTopTab = currentRoute in TOP_LEVEL_ROUTES
    navController.navigate(route) {
        popUpTo(Screen.Home.route) { saveState = fromTopTab }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun PipCompactPlayer(
    song: Song?,
    isPlaying: Boolean,
    showCovers: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TrackArtwork(
                song = song,
                showCovers = showCovers,
                sizePx = 112,
                iconSize = 20.dp,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxHeight(0.85f)
                    .size(52.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song?.title ?: "VragPlayer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song?.artist ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onPrevious, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onPlayPause,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onBackground)
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = MaterialTheme.colorScheme.background,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
