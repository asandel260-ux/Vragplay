package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Song
import com.example.ui.MusicViewModel
import com.example.ui.Playlist
import com.example.ui.components.StudioSongRow
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDuration
import com.example.ui.theme.MonoLabelSmall

@Composable
fun LibraryContent(
    songs: List<Song>,
    title: String,
    viewModel: MusicViewModel,
    onPlayFromList: (Song, List<Song>, String, String?) -> Unit,
    onImportAudio: () -> Unit,
    onNavigateToPlayer: () -> Unit,
    isLikedSection: Boolean = false
) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val likedSongs by viewModel.likedSongs.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val showCovers by viewModel.showCovers.collectAsState()
    val sortType by viewModel.sortType.collectAsState()
    val sortAscending by viewModel.sortAscending.collectAsState()

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedGroupKey by rememberSaveable { mutableStateOf<String?>(null) }

    // Playlist dialogs state
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<Playlist?>(null) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }
    var playlistForAddingSongs by remember { mutableStateOf<Playlist?>(null) }

    // System Back returns from inside any Playlist / Album / Artist group back to the Library tab list
    BackHandler(enabled = !isLikedSection && selectedGroupKey != null) {
        selectedGroupKey = null
    }

    val tabs = remember {
        listOf("Tracks", "Playlists", "Favorites", "Albums", "Artists", "Folders", "Genres", "Years")
    }

    val albums by remember(songs) { derivedStateOf { songs.groupBy { it.album } } }
    val artists by remember(songs) { derivedStateOf { songs.groupBy { it.artist } } }
    val folders by remember(songs) { derivedStateOf { songs.groupBy { it.folderName } } }
    val genres by remember(songs) { derivedStateOf { songs.groupBy { it.genre } } }
    val years by remember(songs) {
        derivedStateOf { songs.groupBy { it.year.toString() }.filterKeys { it != "0" } }
    }

    val favSongs by remember(songs, likedSongs) {
        derivedStateOf { songs.filter { it.id in likedSongs } }
    }

    val activePlaylist = if (!isLikedSection && selectedTabIndex == 1 && selectedGroupKey != null) {
        playlists.find { it.id == selectedGroupKey }
    } else null

    // If an open playlist was deleted, pop back automatically
    if (!isLikedSection && selectedTabIndex == 1 && selectedGroupKey != null && activePlaylist == null) {
        selectedGroupKey = null
    }

    // Entire Library lives in ONE LazyColumn so the Hero Banner scrolls cleanly away as you scroll down!
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Scrollable Hero Banner (scrolls away smoothly as the user scrolls down!)
        if (selectedGroupKey == null) {
            item(key = "library_scrollable_hero") {
                LibraryHeroBanner(
                    title = title,
                    trackCount = songs.size,
                    isLikedSection = isLikedSection,
                    onImportAudio = onImportAudio
                )
            }
        }

        if (isLikedSection) {
            if (songs.isNotEmpty()) {
                item(key = "liked_action_bar") {
                    PlayAllShuffleRow(
                        onPlayAll = {
                            onPlayFromList(songs.first(), songs, "Liked Songs", null)
                        },
                        onShuffleAll = {
                            viewModel.playAllShuffled(songs, "Shuffled · Liked Songs")
                            onNavigateToPlayer()
                        }
                    )
                }
                items(
                    items = songs,
                    key = { "liked_${it.id}" },
                    contentType = { "song_row" }
                ) { song ->
                    Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                        StudioSongRow(
                            song = song,
                            isCurrentSong = currentSong?.id == song.id,
                            isPlaying = isPlaying,
                            isLiked = true,
                            showCovers = showCovers,
                            onClick = { onPlayFromList(song, songs, "Liked Songs", null) },
                            onPlayNext = { viewModel.playNextInQueue(song) },
                            onAddToQueue = { viewModel.addToQueue(song) },
                            onToggleLike = { viewModel.toggleLike(song.id) },
                            onAddToPlaylist = { viewModel.requestAddToPlaylist(song) },
                            onShowInfo = { viewModel.showSongInfo(song) }
                        )
                    }
                }
            } else {
                item(key = "liked_empty") {
                    LibraryEmptyState(
                        icon = Icons.Default.Favorite,
                        title = "No Liked Songs Yet",
                        subtitle = "Tap the heart on any track to keep your favorites right here."
                    )
                }
            }
        } else if (selectedGroupKey != null) {
            // --- DRILLED-IN DETAIL VIEW (Playlist / Album / Artist / Folder / Genre / Year) ---
            val groupSongs = when (selectedTabIndex) {
                1 -> activePlaylist?.let { viewModel.resolvePlaylistSongs(it) } ?: emptyList()
                3 -> albums[selectedGroupKey] ?: emptyList()
                4 -> artists[selectedGroupKey] ?: emptyList()
                5 -> folders[selectedGroupKey] ?: emptyList()
                6 -> genres[selectedGroupKey] ?: emptyList()
                7 -> years[selectedGroupKey] ?: emptyList()
                else -> emptyList()
            }
            val groupDisplayName = activePlaylist?.name ?: selectedGroupKey.orEmpty()
            val groupSourceLabel = if (activePlaylist != null) "Playlist · ${activePlaylist.name}" else groupDisplayName

            item(key = "group_detail_header") {
                GroupDetailHeader(
                    title = groupDisplayName,
                    backLabel = tabs[selectedTabIndex],
                    songCount = groupSongs.size,
                    totalDurationMs = groupSongs.sumOf { it.duration },
                    playlist = activePlaylist,
                    onBack = { selectedGroupKey = null },
                    onPlayAll = {
                        if (activePlaylist != null) {
                            viewModel.playPlaylistSequential(activePlaylist.id)
                            if (groupSongs.isNotEmpty()) onNavigateToPlayer()
                        } else if (groupSongs.isNotEmpty()) {
                            onPlayFromList(groupSongs.first(), groupSongs, groupSourceLabel, null)
                        }
                    },
                    onShuffle = {
                        if (activePlaylist != null) {
                            viewModel.playPlaylistRandom(activePlaylist.id)
                            if (groupSongs.isNotEmpty()) onNavigateToPlayer()
                        } else if (groupSongs.isNotEmpty()) {
                            viewModel.playAllShuffled(groupSongs, "Shuffled · $groupSourceLabel")
                            onNavigateToPlayer()
                        }
                    },
                    onAddSongs = activePlaylist?.let { pl -> { playlistForAddingSongs = pl } },
                    onAddToQueue = {
                        viewModel.addListToQueue(groupSongs, groupDisplayName)
                    },
                    onRenamePlaylist = activePlaylist?.let { pl -> { playlistToRename = pl } },
                    onClearPlaylist = activePlaylist?.let { pl -> { viewModel.clearPlaylist(pl.id) } },
                    onDeletePlaylist = activePlaylist?.let { pl -> { playlistToDelete = pl } }
                )
            }

            if (groupSongs.isEmpty()) {
                item(key = "group_empty") {
                    LibraryEmptyState(
                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                        title = "This collection is empty",
                        subtitle = if (activePlaylist != null) {
                            "Add tracks to \"${activePlaylist.name}\" to start listening."
                        } else {
                            "No matching tracks found."
                        },
                        actionLabel = if (activePlaylist != null) "Add Songs" else null,
                        onAction = activePlaylist?.let { pl -> { playlistForAddingSongs = pl } }
                    )
                }
            } else {
                items(
                    items = groupSongs,
                    key = { "group_${selectedGroupKey}_${it.id}" },
                    contentType = { "song_row" }
                ) { song ->
                    Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                        StudioSongRow(
                            song = song,
                            isCurrentSong = currentSong?.id == song.id,
                            isPlaying = isPlaying,
                            isLiked = song.id in likedSongs,
                            showCovers = showCovers,
                            onClick = {
                                // Strict queue isolation: plays ONLY songs inside this playlist/group!
                                onPlayFromList(song, groupSongs, groupSourceLabel, activePlaylist?.id)
                            },
                            onPlayNext = { viewModel.playNextInQueue(song) },
                            onAddToQueue = { viewModel.addToQueue(song) },
                            onToggleLike = { viewModel.toggleLike(song.id) },
                            onAddToPlaylist = { viewModel.requestAddToPlaylist(song) },
                            onShowInfo = { viewModel.showSongInfo(song) },
                            onRemoveFromPlaylist = activePlaylist?.let { pl ->
                                { viewModel.removeSongFromPlaylist(pl.id, song.id) }
                            }
                        )
                    }
                }
            }
        } else {
            // --- MAIN LIBRARY TABS ---
            item(key = "library_category_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(tabs) { idx, label ->
                        FilterChip(
                            selected = selectedTabIndex == idx,
                            onClick = {
                                selectedTabIndex = idx
                                selectedGroupKey = null
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("library_tab_${label.lowercase()}")
                        )
                    }
                }
            }

            when (selectedTabIndex) {
                0 -> { // Tracks
                    item(key = "tracks_toolbar") {
                        SortAndPlayToolbar(
                            sortType = sortType,
                            sortAscending = sortAscending,
                            trackCount = songs.size,
                            onSortSelected = { type -> viewModel.setSorting(type, sortAscending) },
                            onToggleDirection = { viewModel.setSorting(sortType, !sortAscending) },
                            onPlayAll = {
                                if (songs.isNotEmpty()) onPlayFromList(songs.first(), songs, "All Tracks", null)
                            },
                            onShuffleAll = {
                                viewModel.playAllShuffled(songs, "Shuffled Library")
                                onNavigateToPlayer()
                            }
                        )
                    }
                    items(
                        items = songs,
                        key = { "all_${it.id}" },
                        contentType = { "song_row" }
                    ) { song ->
                        Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                            StudioSongRow(
                                song = song,
                                isCurrentSong = currentSong?.id == song.id,
                                isPlaying = isPlaying,
                                isLiked = song.id in likedSongs,
                                showCovers = showCovers,
                                onClick = { onPlayFromList(song, songs, "All Tracks", null) },
                                onPlayNext = { viewModel.playNextInQueue(song) },
                                onAddToQueue = { viewModel.addToQueue(song) },
                                onToggleLike = { viewModel.toggleLike(song.id) },
                                onAddToPlaylist = { viewModel.requestAddToPlaylist(song) },
                                onShowInfo = { viewModel.showSongInfo(song) }
                            )
                        }
                    }
                }

                1 -> { // Playlists
                    item(key = "playlists_create_bar") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${playlists.size} ${if (playlists.size == 1) "Playlist" else "Playlists"}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                onClick = { showCreatePlaylistDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("create_playlist_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Playlist")
                            }
                        }
                    }

                    if (playlists.isEmpty()) {
                        item(key = "playlists_empty") {
                            LibraryEmptyState(
                                icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                                title = "No Playlists Yet",
                                subtitle = "Create custom mixes and play them sequentially or shuffled — strictly scoped to each playlist.",
                                actionLabel = "Create First Playlist",
                                onAction = { showCreatePlaylistDialog = true }
                            )
                        }
                    } else {
                        items(
                            items = playlists,
                            key = { "playlist_${it.id}" },
                            contentType = { "playlist_row" }
                        ) { playlist ->
                            val resolvedSongs = remember(playlist.songIds, songs) {
                                viewModel.resolvePlaylistSongs(playlist)
                            }
                            PlaylistListRow(
                                playlist = playlist,
                                resolvedSongs = resolvedSongs,
                                showCovers = showCovers,
                                onClick = { selectedGroupKey = playlist.id },
                                onPlaySequential = {
                                    viewModel.playPlaylistSequential(playlist.id)
                                    if (resolvedSongs.isNotEmpty()) onNavigateToPlayer()
                                },
                                onPlayRandom = {
                                    viewModel.playPlaylistRandom(playlist.id)
                                    if (resolvedSongs.isNotEmpty()) onNavigateToPlayer()
                                },
                                onAddToQueue = {
                                    viewModel.addListToQueue(resolvedSongs, playlist.name)
                                },
                                onRename = { playlistToRename = playlist },
                                onDelete = { playlistToDelete = playlist }
                            )
                        }
                    }
                }

                2 -> { // Favorites
                    if (favSongs.isEmpty()) {
                        item(key = "favs_empty") {
                            LibraryEmptyState(
                                icon = Icons.Default.Favorite,
                                title = "No Favorite Tracks",
                                subtitle = "Heart your favorite tracks in the player or track menu."
                            )
                        }
                    } else {
                        item(key = "favs_actions") {
                            PlayAllShuffleRow(
                                onPlayAll = {
                                    onPlayFromList(favSongs.first(), favSongs, "Liked Songs", null)
                                },
                                onShuffleAll = {
                                    viewModel.playAllShuffled(favSongs, "Shuffled · Liked Songs")
                                    onNavigateToPlayer()
                                }
                            )
                        }
                        items(
                            items = favSongs,
                            key = { "fav_${it.id}" },
                            contentType = { "song_row" }
                        ) { song ->
                            Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                                StudioSongRow(
                                    song = song,
                                    isCurrentSong = currentSong?.id == song.id,
                                    isPlaying = isPlaying,
                                    isLiked = true,
                                    showCovers = showCovers,
                                    onClick = { onPlayFromList(song, favSongs, "Liked Songs", null) },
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

                3 -> { // Albums
                    items(albums.entries.toList(), key = { "album_${it.key}" }) { (album, list) ->
                        GroupCollectionRow(
                            title = album,
                            subtitle = list.firstOrNull()?.artist ?: "",
                            count = list.size,
                            icon = Icons.Default.Album,
                            sampleSong = list.firstOrNull(),
                            showCovers = showCovers,
                            onClick = { selectedGroupKey = album }
                        )
                    }
                }

                4 -> { // Artists
                    items(artists.entries.toList(), key = { "artist_${it.key}" }) { (artist, list) ->
                        GroupCollectionRow(
                            title = artist,
                            subtitle = "${list.map { it.album }.distinct().size} album(s)",
                            count = list.size,
                            icon = Icons.Default.Person,
                            sampleSong = list.firstOrNull(),
                            showCovers = showCovers,
                            onClick = { selectedGroupKey = artist }
                        )
                    }
                }

                5 -> { // Folders
                    items(folders.entries.toList(), key = { "folder_${it.key}" }) { (folder, list) ->
                        GroupCollectionRow(
                            title = folder,
                            subtitle = "Local folder",
                            count = list.size,
                            icon = Icons.Default.Folder,
                            sampleSong = null,
                            showCovers = false,
                            onClick = { selectedGroupKey = folder }
                        )
                    }
                }

                6 -> { // Genres
                    items(genres.entries.toList(), key = { "genre_${it.key}" }) { (genre, list) ->
                        GroupCollectionRow(
                            title = genre,
                            subtitle = "Genre",
                            count = list.size,
                            icon = Icons.Default.Category,
                            sampleSong = null,
                            showCovers = false,
                            onClick = { selectedGroupKey = genre }
                        )
                    }
                }

                7 -> { // Years
                    val sortedYears = years.entries.sortedByDescending { it.key }
                    if (sortedYears.isEmpty()) {
                        item(key = "years_empty") {
                            LibraryEmptyState(
                                icon = Icons.Default.CalendarMonth,
                                title = "No Release Years Tagged",
                                subtitle = "Audio files with ID3 year metadata will appear here."
                            )
                        }
                    } else {
                        items(sortedYears, key = { "year_${it.key}" }) { (year, list) ->
                            GroupCollectionRow(
                                title = year,
                                subtitle = "Release year",
                                count = list.size,
                                icon = Icons.Default.CalendarMonth,
                                sampleSong = null,
                                showCovers = false,
                                onClick = { selectedGroupKey = year }
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Dialogs ---
    if (showCreatePlaylistDialog) {
        var nameInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_playlist_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.isNotBlank()) {
                            viewModel.createPlaylist(nameInput)
                            showCreatePlaylistDialog = false
                        }
                    },
                    enabled = nameInput.isNotBlank(),
                    modifier = Modifier.testTag("confirm_create_playlist")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }

    playlistToRename?.let { target ->
        var renameInput by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { playlistToRename = null },
            title = { Text("Rename Playlist") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameInput.isNotBlank()) {
                            viewModel.renamePlaylist(target.id, renameInput)
                            playlistToRename = null
                        }
                    },
                    enabled = renameInput.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToRename = null }) { Text("Cancel") }
            }
        )
    }

    playlistToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = { Text("Delete \"${target.name}\"?") },
            text = {
                Text("This removes the playlist only. Your local audio files will remain untouched.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePlaylist(target.id)
                        playlistToDelete = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) { Text("Cancel") }
            }
        )
    }

    playlistForAddingSongs?.let { target ->
        val selectedIds = remember(target.id) { mutableStateListOf<Long>() }
        val availableSongs = remember(songs, target.songIds) {
            songs.filter { it.id !in target.songIds }
        }
        AlertDialog(
            onDismissRequest = { playlistForAddingSongs = null },
            title = { Text("Add Songs to ${target.name}") },
            text = {
                if (availableSongs.isEmpty()) {
                    Text(
                        "Every track in your library is already in this playlist.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(availableSongs, key = { "pick_${it.id}" }) { song ->
                            val checked = song.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .bounceClick {
                                        if (checked) selectedIds.remove(song.id) else selectedIds.add(song.id)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) selectedIds.add(song.id) else selectedIds.remove(song.id)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = MaterialTheme.typography.titleSmall,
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
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addSongsToPlaylist(target.id, selectedIds.toList())
                        playlistForAddingSongs = null
                    },
                    enabled = selectedIds.isNotEmpty()
                ) {
                    Text("Add (${selectedIds.size})")
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistForAddingSongs = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LibraryHeroBanner(
    title: String,
    trackCount: Int,
    isLikedSection: Boolean,
    onImportAudio: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .height(172.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_hero_1795433577158),
            contentDescription = "Library studio header",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.18f),
                            Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$trackCount ${if (trackCount == 1) "TRACK" else "TRACKS"}",
                    style = MonoLabelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isLikedSection) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier
                            .bounceClick(onClick = onImportAudio)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("library_import_audio"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.FileOpen,
                            contentDescription = "Import local audio",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Import",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayAllShuffleRow(
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onPlayAll,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("play_all_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Play All")
        }
        FilledTonalButton(
            onClick = onShuffleAll,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("shuffle_all_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Shuffle, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Shuffle")
        }
    }
}

@Composable
private fun SortAndPlayToolbar(
    sortType: String,
    sortAscending: Boolean,
    trackCount: Int,
    onSortSelected: (String) -> Unit,
    onToggleDirection: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit
) {
    var showSortMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (trackCount > 0) {
            PlayAllShuffleRow(onPlayAll = onPlayAll, onShuffleAll = onShuffleAll)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                TextButton(onClick = { showSortMenu = true }) {
                    Text(
                        text = "Sort: $sortType",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    listOf("Name", "Artist", "Duration", "Date Added").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                onSortSelected(option)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleDirection,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (sortAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                    contentDescription = "Toggle sort order",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PlaylistListRow(
    playlist: Playlist,
    resolvedSongs: List<Song>,
    showCovers: Boolean,
    onClick: () -> Unit,
    onPlaySequential: () -> Unit,
    onPlayRandom: () -> Unit,
    onAddToQueue: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("playlist_row_${playlist.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bounceClick(pressedScale = 0.985f, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (resolvedSongs.isNotEmpty()) {
                TrackArtwork(
                    song = resolvedSongs.first(),
                    showCovers = showCovers,
                    sizePx = 144,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(52.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.PlaylistPlay,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val totalDur = resolvedSongs.sumOf { it.duration }
                Text(
                    text = "${resolvedSongs.size} ${if (resolvedSongs.size == 1) "track" else "tracks"} · ${formatDuration(totalDur)}",
                    style = MonoLabelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("playlist_menu_${playlist.id}")
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Playlist options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    DropdownMenuItem(
                        text = { Text("Play in Order") },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = {
                            menuExpanded = false
                            onPlaySequential()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Shuffle Play") },
                        leadingIcon = { Icon(Icons.Default.Shuffle, null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = {
                            menuExpanded = false
                            onPlayRandom()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Queue") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null) },
                        onClick = {
                            menuExpanded = false
                            onAddToQueue()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Default.Edit, null) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupDetailHeader(
    title: String,
    backLabel: String,
    songCount: Int,
    totalDurationMs: Long,
    playlist: Playlist?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onAddSongs: (() -> Unit)?,
    onAddToQueue: () -> Unit,
    onRenamePlaylist: (() -> Unit)?,
    onClearPlaylist: (() -> Unit)?,
    onDeletePlaylist: (() -> Unit)?
) {
    var headerMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .bounceClick(onClick = onBack)
                    .padding(vertical = 8.dp, horizontal = 4.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to $backLabel",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = backLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Box {
                IconButton(
                    onClick = { headerMenuExpanded = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("group_detail_menu")
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Collection options",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                DropdownMenu(
                    expanded = headerMenuExpanded,
                    onDismissRequest = { headerMenuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    DropdownMenuItem(
                        text = { Text("Play All in Order") },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = {
                            headerMenuExpanded = false
                            onPlayAll()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Shuffle Play") },
                        leadingIcon = { Icon(Icons.Default.Shuffle, null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = {
                            headerMenuExpanded = false
                            onShuffle()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add All to Queue") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null) },
                        onClick = {
                            headerMenuExpanded = false
                            onAddToQueue()
                        }
                    )
                    if (playlist != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        onAddSongs?.let { addAction ->
                            DropdownMenuItem(
                                text = { Text("Add Songs") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null) },
                                onClick = {
                                    headerMenuExpanded = false
                                    addAction()
                                }
                            )
                        }
                        onRenamePlaylist?.let { renameAction ->
                            DropdownMenuItem(
                                text = { Text("Rename Playlist") },
                                leadingIcon = { Icon(Icons.Default.Edit, null) },
                                onClick = {
                                    headerMenuExpanded = false
                                    renameAction()
                                }
                            )
                        }
                        onClearPlaylist?.let { clearAction ->
                            DropdownMenuItem(
                                text = { Text("Clear Songs") },
                                leadingIcon = { Icon(Icons.Default.DeleteOutline, null) },
                                onClick = {
                                    headerMenuExpanded = false
                                    clearAction()
                                }
                            )
                        }
                        onDeletePlaylist?.let { deleteAction ->
                            DropdownMenuItem(
                                text = { Text("Delete Playlist", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    headerMenuExpanded = false
                                    deleteAction()
                                }
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$songCount ${if (songCount == 1) "track" else "tracks"} · ${formatDuration(totalDurationMs)}",
                    style = MonoLabelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPlayAll,
                        enabled = songCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("playlist_play_all"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play All")
                    }
                    FilledTonalButton(
                        onClick = onShuffle,
                        enabled = songCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("playlist_shuffle_all"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Shuffle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                    if (onAddSongs != null) {
                        IconButton(
                            onClick = onAddSongs,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .testTag("playlist_add_songs_button")
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Add songs to playlist",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupCollectionRow(
    title: String,
    subtitle: String,
    count: Int,
    icon: ImageVector,
    sampleSong: Song?,
    showCovers: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bounceClick(pressedScale = 0.985f, onClick = onClick)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (sampleSong != null && showCovers) {
                TrackArtwork(
                    song = sampleSong,
                    showCovers = true,
                    sizePx = 144,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(48.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (subtitle.isNotBlank()) "$subtitle · $count tracks" else "$count tracks",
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
private fun LibraryEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(14.dp)) {
                Text(actionLabel)
            }
        }
    }
}
