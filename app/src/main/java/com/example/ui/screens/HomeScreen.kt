package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Song
import com.example.ui.MusicViewModel
import com.example.ui.components.StudioSongRow
import com.example.ui.components.TrackArtwork
import com.example.ui.theme.MonoLabelSmall
import java.util.Calendar

@Composable
fun HomeContent(
    songs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    viewModel: MusicViewModel,
    onSongClick: (Song, List<Song>, String) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToEqualizer: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToPlayer: () -> Unit,
    onNavigateToLiked: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val stats by viewModel.stats.collectAsState()
    val username by viewModel.username.collectAsState()
    val likedSongs by viewModel.likedSongs.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val recentSongs by viewModel.recentlyPlayed.collectAsState()
    val showCovers by viewModel.showCovers.collectAsState()
    val visualizerEnabled by viewModel.visualizerEnabled.collectAsState()
    val activeQueueSource by viewModel.activeQueueSource.collectAsState()

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night session"
        }
    }

    val topPlayedSongs = remember(songs, stats.songPlayCounts) {
        if (stats.songPlayCounts.isEmpty()) {
            songs.take(6)
        } else {
            songs.sortedByDescending { stats.songPlayCounts[it.id] ?: 0 }.take(6)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Lightweight GPU atmospheric radial glow (no offscreen .blur() RAM spike)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isPlaying) 0.16f else 0.09f),
                            Color.Transparent
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Editorial Studio Header
            item(key = "home_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = username,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onNavigateToEqualizer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_equalizer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = "Equalizer",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onNavigateToSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Hero Active Stage Card
            item(key = "home_hero_stage") {
                NowPlayingStageCard(
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    showCovers = showCovers,
                    visualizerEnabled = visualizerEnabled,
                    queueSource = activeQueueSource,
                    onCardClick = {
                        if (currentSong != null) onNavigateToPlayer()
                        else viewModel.playAllShuffled(songs, "Shuffled Library")
                    },
                    onPrevious = { viewModel.playPrevious() },
                    onTogglePlayback = {
                        if (currentSong == null) viewModel.playAllShuffled(songs, "Shuffled Library")
                        else viewModel.togglePlayback()
                    },
                    onNext = {
                        if (currentSong == null) viewModel.playAllShuffled(songs, "Shuffled Library")
                        else viewModel.playNext()
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // 3. Quick Access Studio Grid (2x2)
            item(key = "home_quick_grid") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickStudioTile(
                            title = "Shuffle All",
                            subtitle = "${songs.size} tracks",
                            icon = Icons.Default.Shuffle,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = {
                                viewModel.playAllShuffled(songs, "Shuffled Library")
                                onNavigateToPlayer()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_shuffle_all")
                        )
                        QuickStudioTile(
                            title = "Liked Songs",
                            subtitle = "${likedSongs.size} saved",
                            icon = Icons.Default.Favorite,
                            accent = MaterialTheme.colorScheme.error,
                            onClick = onNavigateToLiked,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_liked_tile")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickStudioTile(
                            title = "Playlists",
                            subtitle = "${playlists.size} ${if (playlists.size == 1) "mix" else "mixes"}",
                            icon = Icons.AutoMirrored.Filled.QueueMusic,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = onNavigateToLibrary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_playlists_tile")
                        )
                        QuickStudioTile(
                            title = "Today",
                            subtitle = "${stats.todayPlayTimeMinutes.toInt()} min played",
                            icon = Icons.Default.BarChart,
                            accent = MaterialTheme.colorScheme.tertiary,
                            onClick = onNavigateToProfile,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_stats_tile")
                        )
                    }
                }
            }

            // 4. Jump Back In Horizontal Carousel
            if (recentSongs.isNotEmpty()) {
                item(key = "home_jump_back_header") {
                    SectionHeaderRow(
                        title = "Jump Back In",
                        actionLabel = "Library",
                        onAction = onNavigateToLibrary
                    )
                }

                item(key = "home_jump_back_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentSongs.take(8), key = { "recent_card_${it.id}" }) { song ->
                            RecentSquareCard(
                                song = song,
                                isCurrent = currentSong?.id == song.id,
                                showCovers = showCovers,
                                onClick = { onSongClick(song, recentSongs, "Recently Played") }
                            )
                        }
                    }
                }
            }

            // 5. Most Played / Library Highlights
            if (topPlayedSongs.isNotEmpty()) {
                item(key = "home_recent_tracks_header") {
                    SectionHeaderRow(
                        title = if (stats.songPlayCounts.isNotEmpty()) "Heavy Rotation" else "In Your Library",
                        actionLabel = "See All",
                        onAction = onNavigateToLibrary
                    )
                }

                items(
                    items = topPlayedSongs,
                    key = { "home_track_${it.id}" },
                    contentType = { "song_row" }
                ) { song ->
                    Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                        StudioSongRow(
                            song = song,
                            isCurrentSong = currentSong?.id == song.id,
                            isPlaying = isPlaying,
                            isLiked = song.id in likedSongs,
                            showCovers = showCovers,
                            onClick = { onSongClick(song, topPlayedSongs, "Highlights") },
                            onPlayNext = { viewModel.playNextInQueue(song) },
                            onAddToQueue = { viewModel.addToQueue(song) },
                            onToggleLike = { viewModel.toggleLike(song.id) },
                            onAddToPlaylist = { viewModel.requestAddToPlaylist(song) },
                            onShowInfo = { viewModel.showSongInfo(song) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingStageCard(
    currentSong: Song?,
    isPlaying: Boolean,
    showCovers: Boolean,
    visualizerEnabled: Boolean,
    queueSource: String,
    onCardClick: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayback: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_now_playing_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
        border = BorderStroke(
            1.dp,
            if (isPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isPlaying) 0.14f else 0.05f),
                            Color.Transparent
                        )
                    )
                )
                .bounceClick(pressedScale = 0.985f, onClick = onCardClick)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (currentSong == null) "READY TO PLAY"
                            else if (isPlaying) queueSource.uppercase()
                            else "PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    if (visualizerEnabled) {
                        StudioWaveformCanvas(
                            isPlaying = isPlaying,
                            enabled = true,
                            barCount = 12,
                            modifier = Modifier
                                .width(64.dp)
                                .height(20.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TrackArtwork(
                        song = currentSong,
                        showCovers = showCovers,
                        sizePx = 200,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(68.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentSong?.title ?: "Start Listening",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentSong?.let { "${it.artist} · ${it.album}" }
                                ?: "Tap play to shuffle your library",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentSong?.formatLabel ?: "OFFLINE",
                        style = MonoLabelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentSong != null) {
                            IconButton(
                                onClick = onPrevious,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .testTag("home_card_prev")
                            ) {
                                Icon(
                                    Icons.Default.SkipPrevious,
                                    contentDescription = "Previous track",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .bounceClick(withHaptic = true, onClick = onTogglePlayback)
                                .testTag("home_card_play_pause"),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = isPlaying,
                                transitionSpec = {
                                    (scaleIn(tween(150), initialScale = 0.8f) + fadeIn(tween(150))) togetherWith
                                        (scaleOut(tween(120), targetScale = 0.8f) + fadeOut(tween(120)))
                                },
                                label = "home_play_icon"
                            ) { playing ->
                                Icon(
                                    imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (playing) "Pause" else "Play",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        if (currentSong != null) {
                            IconButton(
                                onClick = onNext,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .testTag("home_card_next")
                            ) {
                                Icon(
                                    Icons.Default.SkipNext,
                                    contentDescription = "Next track",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStudioTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bounceClick(onClick = onClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RecentSquareCard(
    song: Song,
    isCurrent: Boolean,
    showCovers: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(132.dp)
            .clip(RoundedCornerShape(16.dp))
            .bounceClick(onClick = onClick)
            .padding(4.dp)
    ) {
        TrackArtwork(
            song = song,
            showCovers = showCovers,
            sizePx = 260,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(124.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
