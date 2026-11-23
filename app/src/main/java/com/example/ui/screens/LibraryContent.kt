package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Song
import com.example.ui.MusicViewModel
import com.example.ui.Playlist
import com.example.ui.components.StudioSongRow
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDuration
import com.example.ui.theme.TabularCaption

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

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<Playlist?>(null) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }
    var playlistForAddingSongs by remember { mutableStateOf<Playlist?>(null) }

    BackHandler(enabled = !isLikedSection && selectedGroupKey != null) {
        selectedGroupKey = null
    }

    val tabs = remember {
        listOf("Songs", "Playlists", "Favorites", "Albums", "Artists", "Folders", "Genres", "Years")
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

    if (!isLikedSection && selectedTabIndex == 1 && selectedGroupKey != null && activePlaylist == null) {
        selectedGroupKey = null
    }

    // Single LazyColumn so the top artwork banner scrolls smoothly out of view
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        if (selectedGroupKey == null) {
            item(key = "library_hero") {
                ScrollableLibraryHeader(
                    title = title,
                    trackCount = songs.size,
                    isLikedSection = isLikedSection,
                    onImportAudio = onImportAudio
                )
            }
        }

        if (isLikedSection) {
            if (songs.isNotEmpty()) {
                item(key = "liked_actions") {
                    PlayAllShuffleRow(
                        onPlayAll = { onPlayFromList(songs.first(), songs, "Favorites", null) },
                        onShuffleAll = {
                            viewModel.playAllShuffled(songs, "Favorites")
                            onNavigateToPlayer()
                        }
                    )
                }
                items(
                    items = songs,
                    key = { "liked_${it.id}" },
                    contentType = { "song_row" }
                ) { song ->
                    StudioSongRow(
                        song = song,
                        isCurrentSong = currentSong?.id == song.id,
                        isPlaying = isPlaying,
                        isLiked = true,
                        showCovers = showCovers,
                        onClick = { onPlayFromList(song, songs, "Favorites", null) },
                        onPlayNext = { viewModel.playNextInQueue(song) },
                        onAddToQueue = { viewModel.addToQueue(song) },
                        onToggleLike = { viewModel.toggleLike(song.id) },
                        onAddToPlaylist = { viewModel.requestAddToPlaylist(song) },
                        onShowInfo = { viewModel.showSongInfo(song) }
                    )
                    RowDivider()
                }
            } else {
                item(key = "liked_empty") {
                    LibraryEmptyState(
                        icon = Icons.Default.Favorite,
                        title = "No Favorites Yet",
                        subtitle = "Tap the heart on any song to save it here."
                    )
                }
            }
        } else if (selectedGroupKey != null) {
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

            item(key = "group_detail_header") {
                GroupDetailHeader(
                    title = groupDisplayName,
                    songCount = groupSongs.size,
                    totalDurationMs = groupSongs.sumOf { it.duration },
                    playlist = activePlaylist,
                    onBack = { selectedGroupKey = null },
                    onPlayAll = {
                        if (activePlaylist != null) {
                            viewModel.playPlaylistSequential(activePlaylist.id)
                            if (groupSongs.isNotEmpty()) onNavigateToPlayer()
                        } else if (groupSongs.isNotEmpty()) {
                            onPlayFromList(groupSongs.first(), groupSongs, groupDisplayName, null)
                        }
                    },
                    onShuffle = {
                        if (activePlaylist != null) {
                            viewModel.playPlaylistRandom(activePlaylist.id)
                            if (groupSongs.isNotEmpty()) onNavigateToPlayer()
                        } else if (groupSongs.isNotEmpty()) {
                            viewModel.playAllShuffled(groupSongs, groupDisplayName)
                            onNavigateToPlayer()
                        }
                    },
                    onAddSongs = activePlaylist?.let { pl -> { playlistForAddingSongs = pl } },
                    onAddToQueue = { viewModel.addListToQueue(groupSongs, groupDisplayName) },
                    onRenamePlaylist = activePlaylist?.let { pl -> { playlistToRename = pl } },
                    onClearPlaylist = activePlaylist?.let { pl -> { viewModel.clearPlaylist(pl.id) } },
                    onDeletePlaylist = activePlaylist?.let { pl -> { playlistToDelete = pl } }
                )
            }

            if (groupSongs.isEmpty()) {
                item(key = "group_empty") {
                    LibraryEmptyState(
                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                        title = "No Songs Yet",
                        subtitle = if (activePlaylist != null) "Add songs to start listening." else "No songs in this group.",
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
                    StudioSongRow(
                        song = song,
                        isCurrentSong = currentSong?.id == song.id,
                        isPlaying = isPlaying,
                        isLiked = song.id in likedSongs,
                        showCovers = showCovers,
                        onClick = { onPlayFromList(song, groupSongs, groupDisplayName, activePlaylist?.id) },
                        onPlayNext = { viewModel.playNextInQueue(song) },
                        onAddToQueue = { viewModel.addToQueue(song) },
                        onToggleLike = { viewModel.toggleLike(song.id) },
                        onAddToPlaylist = { viewModel.requestAddToPlaylist(song) },
                        onShowInfo = { viewModel.showSongInfo(song) },
                        onRemoveFromPlaylist = activePlaylist?.let { pl ->
                            { viewModel.removeSongFromPlaylist(pl.id, song.id) }
                        }
                    )
                    RowDivider()
                }
            }
        } else {
            item(key = "library_tabs") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(tabs) { idx, label ->
                        FilterChip(
                            selected = selectedTabIndex == idx,
                            onClick = {
                                selectedTabIndex = idx
                                selectedGroupKey = null
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedTabIndex == idx,
                                borderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("library_tab_${label.lowercase()}")
                        )
                    }
                }
            }

            when (selectedTabIndex) {
                0 -> { // Songs
                    item(key = "tracks_toolbar") {
                        SortAndPlayToolbar(
                            sortType = sortType,
                            sortAscending = sortAscending,
                            trackCount = songs.size,
                            onSortSelected = { type -> viewModel.setSorting(type, sortAscending) },
                            onToggleDirection = { viewModel.setSorting(sortType, !sortAscending) },
                            onPlayAll = {
                                if (songs.isNotEmpty()) onPlayFromList(songs.first(), songs, "Library", null)
                            },
                            onShuffleAll = {
                                viewModel.playAllShuffled(songs, "Shuffled")
                                onNavigateToPlayer()
                            }
                        )
                    }
                    items(
                        items = songs,
                        key = { "all_${it.id}" },
                        contentType = { "song_row" }
                    ) { song ->
                        StudioSongRow(
                            song = song,
                            isCurrentSong = currentSong?.id == song.id,
                            isPlaying = isPlaying,
                            isLiked = song.id in likedSongs,
                            showCovers = showCovers,
                            onClick = { onPlayFromList(song, songs, "Library", null) },
                            onPlayNext = { viewModel.playNextInQueue(song) },
                            onAddToQueue = { viewModel.addToQueue(song) },
                            onToggleLike = { viewModel.toggleLike(song.id) },
                            onAddToPlaylist = { viewModel.requestAddToPlaylist(song) },
                            onShowInfo = { viewModel.showSongInfo(song) }
                        )
                        RowDivider()
                    }
                }

                1 -> { // Playlists
                    item(key = "playlists_bar") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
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
                                shape = RoundedCornerShape(12.dp),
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
                                title = "No Playlists",
                                subtitle = "Create a playlist to organize your songs.",
                                actionLabel = "Create Playlist",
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
                                onAddToQueue = { viewModel.addListToQueue(resolvedSongs, playlist.name) },
                                onRename = { playlistToRename = playlist },
                                onDelete = { playlistToDelete = playlist }
                            )
                            RowDivider()
                        }
                    }
                }

                2 -> { // Favorites
                    if (favSongs.isEmpty()) {
                        item(key = "favs_empty") {
                            LibraryEmptyState(
                                icon = Icons.Default.Favorite,
                                title = "No Favorites",
                                subtitle = "Tap the heart on any song to save it here."
                            )
                        }
                    } else {
                        item(key = "favs_actions") {
                            PlayAllShuffleRow(
                                onPlayAll = { onPlayFromList(favSongs.first(), favSongs, "Favorites", null) },
                                onShuffleAll = {
                                    viewModel.playAllShuffled(favSongs, "Favorites")
                                    onNavigateToPlayer()
                                }
                            )
                        }
                        items(
                            items = favSongs,
                            key = { "fav_${it.id}" },
                            contentType = { "song_row" }
                        ) { song ->
                            StudioSongRow(
                                song = song,
                                isCurrentSong = currentSong?.id == song.id,
                                isPlaying = isPlaying,
                                isLiked = true,
                                showCovers = showCovers,
                                onClick = { onPlayFromList(song, favSongs, "Favorites", null) },
                                onPlayNext = { viewModel.playNextInQueue(song) },
                                onAddToQueue = { viewModel.addToQueue(song) },
                                onToggleLike = { viewModel.toggleLike(song.id) },
                                onAddToPlaylist = { viewModel.requestAddToPlaylist(song) },
                                onShowInfo = { viewModel.showSongInfo(song) }
                            )
                            RowDivider()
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
                        RowDivider()
                    }
                }

                4 -> { // Artists
                    items(artists.entries.toList(), key = { "artist_${it.key}" }) { (artist, list) ->
                        val albumCount = list.map { it.album }.distinct().size
                        GroupCollectionRow(
                            title = artist,
                            subtitle = "$albumCount ${if (albumCount == 1) "album" else "albums"}",
                            count = list.size,
                            icon = Icons.Default.Person,
                            sampleSong = list.firstOrNull(),
                            showCovers = showCovers,
                            onClick = { selectedGroupKey = artist }
                        )
                        RowDivider()
                    }
                }

                5 -> { // Folders
                    items(folders.entries.toList(), key = { "folder_${it.key}" }) { (folder, list) ->
                        GroupCollectionRow(
                            title = folder,
                            subtitle = "${list.size} ${if (list.size == 1) "song" else "songs"}",
                            count = list.size,
                            icon = Icons.Default.Folder,
                            sampleSong = null,
                            showCovers = false,
                            onClick = { selectedGroupKey = folder }
                        )
                        RowDivider()
                    }
                }

                6 -> { // Genres
                    items(genres.entries.toList(), key = { "genre_${it.key}" }) { (genre, list) ->
                        GroupCollectionRow(
                            title = genre,
                            subtitle = "${list.size} ${if (list.size == 1) "song" else "songs"}",
                            count = list.size,
                            icon = Icons.Default.Category,
                            sampleSong = null,
                            showCovers = false,
                            onClick = { selectedGroupKey = genre }
                        )
                        RowDivider()
                    }
                }

                7 -> { // Years
                    val sortedYears = years.entries.sortedByDescending { it.key }
                    if (sortedYears.isEmpty()) {
                        item(key = "years_empty") {
                            LibraryEmptyState(
                                icon = Icons.Default.CalendarMonth,
                                title = "No Years Found",
                                subtitle = "Songs with year metadata appear here."
                            )
                        }
                    } else {
                        items(sortedYears, key = { "year_${it.key}" }) { (year, list) ->
                            GroupCollectionRow(
                                title = year,
                                subtitle = "${list.size} ${if (list.size == 1) "song" else "songs"}",
                                count = list.size,
                                icon = Icons.Default.CalendarMonth,
                                sampleSong = null,
                                showCovers = false,
                                onClick = { selectedGroupKey = year }
                            )
                            RowDivider()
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
                    label = { Text("Name") },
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
                    label = { Text("Name") },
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
            text = { Text("Your audio files will remain on your device.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePlaylist(target.id)
                        playlistToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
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
            title = { Text("Add to ${target.name}") },
            text = {
                if (availableSongs.isEmpty()) {
                    Text(
                        "All songs are already in this playlist.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(availableSongs, key = { "pick_${it.id}" }) { song ->
                            val checked = song.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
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
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 78.dp, end = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

/**
 * Scrollable visual vinyl-groove banner drawn purely on GPU Canvas (0 KB bitmap RAM!),
 * smoothly scrolls away as you scroll down through the Library.
 */
@Composable
private fun ScrollableLibraryHeader(
    title: String,
    trackCount: Int,
    isLikedSection: Boolean,
    onImportAudio: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainer

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(132.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        surfaceHigh,
                        accent.copy(alpha = 0.22f)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.92f, size.height * 0.45f)
            val radii = listOf(size.height * 0.35f, size.height * 0.58f, size.height * 0.82f, size.height * 1.06f)
            radii.forEachIndexed { idx, r ->
                drawCircle(
                    color = accent.copy(alpha = 0.14f - idx * 0.025f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$trackCount ${if (trackCount == 1) "song" else "songs"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isLikedSection) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable(onClick = onImportAudio)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("library_import_audio"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.FileOpen,
                            contentDescription = "Import audio",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Import",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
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
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onPlayAll,
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .testTag("play_all_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Play")
        }
        FilledTonalButton(
            onClick = onShuffleAll,
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .testTag("shuffle_all_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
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

    Column {
        if (trackCount > 0) {
            PlayAllShuffleRow(onPlayAll = onPlayAll, onShuffleAll = onShuffleAll)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                TextButton(onClick = { showSortMenu = true }) {
                    Text(
                        text = "Sort: $sortType",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showSortMenu) {
                    DropdownMenu(
                        expanded = true,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        listOf("Name", "Artist", "Duration", "Recent").forEach { option ->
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
            }

            IconButton(
                onClick = onToggleDirection,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (sortAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                    contentDescription = "Sort order",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("playlist_row_${playlist.id}")
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (resolvedSongs.isNotEmpty()) {
            TrackArtwork(
                song = resolvedSongs.first(),
                showCovers = showCovers,
                sizePx = 112,
                iconSize = 20.dp,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(52.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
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
                text = "${resolvedSongs.size} ${if (resolvedSongs.size == 1) "song" else "songs"} · ${formatDuration(totalDur)}",
                style = TabularCaption,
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

            if (menuExpanded) {
                DropdownMenu(
                    expanded = true,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    DropdownMenuItem(
                        text = { Text("Play in order") },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = {
                            menuExpanded = false
                            onPlaySequential()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Shuffle") },
                        leadingIcon = { Icon(Icons.Default.Shuffle, null) },
                        onClick = {
                            menuExpanded = false
                            onPlayRandom()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to queue") },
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
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$songCount ${if (songCount == 1) "song" else "songs"} · ${formatDuration(totalDurationMs)}",
                    style = TabularCaption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("playlist_detail_menu")
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Collection options",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (menuExpanded) {
                    DropdownMenu(
                        expanded = true,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        DropdownMenuItem(
                            text = { Text("Play in order") },
                            leadingIcon = { Icon(Icons.Default.PlayArrow, null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                menuExpanded = false
                                onPlayAll()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Shuffle") },
                            leadingIcon = { Icon(Icons.Default.Shuffle, null) },
                            onClick = {
                                menuExpanded = false
                                onShuffle()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to queue") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null) },
                            onClick = {
                                menuExpanded = false
                                onAddToQueue()
                            }
                        )
                        if (playlist != null) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            onAddSongs?.let { addFn ->
                                DropdownMenuItem(
                                    text = { Text("Add songs") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null) },
                                    onClick = {
                                        menuExpanded = false
                                        addFn()
                                    }
                                )
                            }
                            onRenamePlaylist?.let { renameFn ->
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    leadingIcon = { Icon(Icons.Default.Edit, null) },
                                    onClick = {
                                        menuExpanded = false
                                        renameFn()
                                    }
                                )
                            }
                            onClearPlaylist?.let { clearFn ->
                                DropdownMenuItem(
                                    text = { Text("Clear songs") },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, null) },
                                    onClick = {
                                        menuExpanded = false
                                        clearFn()
                                    }
                                )
                            }
                            onDeletePlaylist?.let { deleteFn ->
                                DropdownMenuItem(
                                    text = { Text("Delete playlist", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        menuExpanded = false
                                        deleteFn()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (songCount > 0) {
            PlayAllShuffleRow(onPlayAll = onPlayAll, onShuffleAll = onShuffle)
        }

        if (onAddSongs != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onAddSongs,
                    modifier = Modifier.testTag("playlist_add_songs_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Songs")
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (sampleSong != null && showCovers) {
            TrackArtwork(
                song = sampleSong,
                showCovers = true,
                sizePx = 112,
                iconSize = 20.dp,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(48.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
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
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = "$count",
            style = TabularCaption,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
            .padding(horizontal = 32.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(12.dp)) {
                Text(actionLabel)
            }
        }
    }
}
