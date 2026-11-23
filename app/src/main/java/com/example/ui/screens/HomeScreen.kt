package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.HorizontalDivider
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
    onNavigateToLiked: () -> Unit
) {
    val stats by viewModel.stats.collectAsState()
    val likedSongs by viewModel.likedSongs.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val recentSongs by viewModel.recentlyPlayed.collectAsState()
    val showCovers by viewModel.showCovers.collectAsState()

    val featuredSongs = remember(songs, stats.songPlayCounts) {
        if (stats.songPlayCounts.isEmpty()) songs.take(10)
        else songs.sortedByDescending { stats.songPlayCounts[it.id] ?: 0 }.take(10)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Clean Top Bar
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Listen",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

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

        // 2. Hero Playback Card (Clean, artwork-first, single clear action)
        item(key = "home_hero") {
            val heroSong = currentSong ?: recentSongs.firstOrNull() ?: songs.firstOrNull()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_now_playing_card"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .clickable {
                            if (currentSong != null) onNavigateToPlayer()
                            else if (songs.isNotEmpty()) {
                                viewModel.playAllShuffled(songs, "Shuffled")
                                onNavigateToPlayer()
                            }
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrackArtwork(
                        song = heroSong,
                        showCovers = showCovers,
                        sizePx = 180,
                        iconSize = 28.dp,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(64.dp)
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentSong?.title ?: "Shuffle Library",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentSong?.artist ?: "${songs.size} songs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .heroPressClick {
                                if (currentSong == null) viewModel.playAllShuffled(songs, "Shuffled")
                                else viewModel.togglePlayback()
                            }
                            .testTag("home_card_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }

        // 3. Compact Action Pills Row
        item(key = "home_pills") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    QuickActionPill(
                        label = "Shuffle",
                        icon = Icons.Default.Shuffle,
                        onClick = {
                            if (songs.isNotEmpty()) {
                                viewModel.playAllShuffled(songs, "Shuffled")
                                onNavigateToPlayer()
                            }
                        },
                        modifier = Modifier.testTag("home_shuffle_all")
                    )
                }
                item {
                    QuickActionPill(
                        label = if (likedSongs.isNotEmpty()) "Favorites (${likedSongs.size})" else "Favorites",
                        icon = Icons.Default.Favorite,
                        onClick = onNavigateToLiked,
                        modifier = Modifier.testTag("home_liked_tile")
                    )
                }
                item {
                    QuickActionPill(
                        label = if (playlists.isNotEmpty()) "Playlists (${playlists.size})" else "Playlists",
                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                        onClick = onNavigateToLibrary,
                        modifier = Modifier.testTag("home_playlists_tile")
                    )
                }
            }
        }

        // 4. Recently Played Carousel (pure album art, no boxes)
        if (recentSongs.isNotEmpty()) {
            item(key = "recent_header") {
                SectionHeading(
                    title = "Recently Played",
                    actionText = "All",
                    onAction = onNavigateToLibrary
                )
            }

            item(key = "recent_carousel") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(recentSongs.take(10), key = { "recent_${it.id}" }) { song ->
                        AlbumShelfCard(
                            song = song,
                            isCurrent = currentSong?.id == song.id,
                            showCovers = showCovers,
                            onClick = { onSongClick(song, recentSongs, "Recently Played") }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // 5. Songs Feed
        if (featuredSongs.isNotEmpty()) {
            item(key = "tracks_header") {
                SectionHeading(
                    title = if (stats.songPlayCounts.isNotEmpty()) "Most Played" else "Songs",
                    actionText = "Library",
                    onAction = onNavigateToLibrary
                )
            }

            items(
                items = featuredSongs,
                key = { "home_song_${it.id}" },
                contentType = { "song_row" }
            ) { song ->
                StudioSongRow(
                    song = song,
                    isCurrentSong = currentSong?.id == song.id,
                    isPlaying = isPlaying,
                    isLiked = song.id in likedSongs,
                    showCovers = showCovers,
                    onClick = { onSongClick(song, featuredSongs, "Library") },
                    onPlayNext = { viewModel.playNextInQueue(song) },
                    onAddToQueue = { viewModel.addToQueue(song) },
                    onToggleLike = { viewModel.toggleLike(song.id) },
                    onAddToPlaylist = { viewModel.requestAddToPlaylist(song) },
                    onShowInfo = { viewModel.showSongInfo(song) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AlbumShelfCard(
    song: Song,
    isCurrent: Boolean,
    showCovers: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        TrackArtwork(
            song = song,
            showCovers = showCovers,
            sizePx = 240,
            iconSize = 34.dp,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(136.dp)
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
private fun SectionHeading(
    title: String,
    actionText: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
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
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
