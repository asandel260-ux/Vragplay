package com.example.ui

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.imageLoader
import com.example.R
import com.example.data.ListeningStats
import com.example.data.MediaRepository
import com.example.data.Song
import com.example.data.StatsRepository
import com.example.service.PlaybackService
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.ThemeMode
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

@Immutable
data class Playlist(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val songIds: List<Long> = emptyList()
)

enum class EqualizerPreset(val label: String, val bands: List<Float>) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("Bass Boost", listOf(9f, 6f, 1f, 0f, -1f)),
    TREBLE_BOOST("Treble Boost", listOf(-1f, 0f, 2f, 7f, 10f)),
    VOCAL("Vocal Studio", listOf(-3f, 1f, 8f, 5f, 1f)),
    ACOUSTIC("Acoustic Warmth", listOf(4f, 2f, 3f, 4f, 3f)),
    ELECTRONIC("Electronic Punch", listOf(7f, 4f, -1f, 5f, 8f)),
    LATE_NIGHT("Late Night", listOf(3f, 1f, -1f, -2f, -3f));

    companion object {
        fun fromLabel(label: String): EqualizerPreset? = entries.find { it.label == label }
    }
}

class MusicViewModel(
    private val mediaRepository: MediaRepository,
    private val statsRepository: StatsRepository
) : ViewModel() {

    // Library & Queue
    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _isLoadingLibrary = MutableStateFlow(true)
    val isLoadingLibrary: StateFlow<Boolean> = _isLoadingLibrary.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _activeQueueSource = MutableStateFlow("All Tracks")
    val activeQueueSource: StateFlow<String> = _activeQueueSource.asStateFlow()

    private val _activePlaylistId = MutableStateFlow<String?>(null)
    val activePlaylistId: StateFlow<String?> = _activePlaylistId.asStateFlow()

    // Active Playback State
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    // 0: Off, 1: All, 2: One
    private val _repeatMode = MutableStateFlow(0)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _shuffleModeEnabled = MutableStateFlow(false)
    val shuffleModeEnabled: StateFlow<Boolean> = _shuffleModeEnabled.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    // User Collections
    private val _likedSongs = MutableStateFlow<Set<Long>>(emptySet())
    val likedSongs: StateFlow<Set<Long>> = _likedSongs.asStateFlow()

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _recentlyPlayed = MutableStateFlow<List<Song>>(emptyList())
    val recentlyPlayed: StateFlow<List<Song>> = _recentlyPlayed.asStateFlow()

    private val _songToAddToPlaylist = MutableStateFlow<Song?>(null)
    val songToAddToPlaylist: StateFlow<Song?> = _songToAddToPlaylist.asStateFlow()

    private val _songInfoTarget = MutableStateFlow<Song?>(null)
    val songInfoTarget: StateFlow<Song?> = _songInfoTarget.asStateFlow()

    // Search
    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _searchPlayedIds = MutableStateFlow<List<Long>>(emptyList())
    val searchPlayedIds: StateFlow<List<Long>> = _searchPlayedIds.asStateFlow()

    // Sorting
    private val _sortType = MutableStateFlow("Name")
    val sortType: StateFlow<String> = _sortType.asStateFlow()

    private val _sortAscending = MutableStateFlow(true)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    // Audio DSP & Sleep Timer
    private val _eqEnabled = MutableStateFlow(true)
    val eqEnabled: StateFlow<Boolean> = _eqEnabled.asStateFlow()

    private val _equalizerPreset = MutableStateFlow("Flat")
    val equalizerPreset: StateFlow<String> = _equalizerPreset.asStateFlow()

    private val _equalizerBands = MutableStateFlow(listOf(0f, 0f, 0f, 0f, 0f))
    val equalizerBands: StateFlow<List<Float>> = _equalizerBands.asStateFlow()

    private val _bassBoostStrength = MutableStateFlow(0) // 0..1000
    val bassBoostStrength: StateFlow<Int> = _bassBoostStrength.asStateFlow()

    private val _crossfadeSeconds = MutableStateFlow(0)
    val crossfadeSeconds: StateFlow<Int> = _crossfadeSeconds.asStateFlow()

    private val _skipSilence = MutableStateFlow(false)
    val skipSilence: StateFlow<Boolean> = _skipSilence.asStateFlow()

    private val _sleepTimerRemainingMs = MutableStateFlow(0L)
    val sleepTimerRemainingMs: StateFlow<Long> = _sleepTimerRemainingMs.asStateFlow()

    private val _sleepAfterCurrentTrack = MutableStateFlow(false)
    val sleepAfterCurrentTrack: StateFlow<Boolean> = _sleepAfterCurrentTrack.asStateFlow()

    // Appearance & Preferences
    private val _themeMode = MutableStateFlow(ThemeMode.DARK_STUDIO)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _accentColor = MutableStateFlow(StudioCoral)
    val accentColor: StateFlow<Color> = _accentColor.asStateFlow()

    private val _showCovers = MutableStateFlow(true)
    val showCovers: StateFlow<Boolean> = _showCovers.asStateFlow()

    private val _visualizerEnabled = MutableStateFlow(true)
    val visualizerEnabled: StateFlow<Boolean> = _visualizerEnabled.asStateFlow()

    private val _pipEnabled = MutableStateFlow(true)
    val pipEnabled: StateFlow<Boolean> = _pipEnabled.asStateFlow()

    private val _interfaceScale = MutableStateFlow(1.0f)
    val interfaceScale: StateFlow<Float> = _interfaceScale.asStateFlow()

    private val _username = MutableStateFlow("Listener")
    val username: StateFlow<String> = _username.asStateFlow()

    // Real Analytics StateFlow from StatsRepository
    val stats: StateFlow<ListeningStats> = statsRepository.stats

    // Snackbar / Status feedback
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    var mediaController: MediaController? = null
        private set

    private var sharedPrefs: SharedPreferences? = null
    private var defaultArtworkBytes: ByteArray? = null
    private var sleepTimerJob: Job? = null

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                if (_isPlaying.value) {
                    statsRepository.addPlaySecond()
                }
            }
        }
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun initializeController(context: Context) {
        val appContext = context.applicationContext
        if (sharedPrefs == null) {
            val prefs = appContext.getSharedPreferences("vrag_prefs", Context.MODE_PRIVATE)
            sharedPrefs = prefs
            loadPreferences(prefs)
            prepareDefaultArtworkBytes(appContext)
        }

        if (mediaControllerFuture != null) return

        val sessionToken = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        mediaControllerFuture = MediaController.Builder(appContext, sessionToken).buildAsync()
        mediaControllerFuture?.addListener({
            try {
                val controller = mediaControllerFuture?.get() ?: return@addListener
                mediaController = controller
                attachPlayerListener(controller)
                syncFromExistingController(controller)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, MoreExecutors.directExecutor())
    }

    private fun prepareDefaultArtworkBytes(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                val bmp = BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.img_default_album_art_1795433575214,
                    options
                )
                if (bmp != null) {
                    val out = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 78, out)
                    defaultArtworkBytes = out.toByteArray()
                    bmp.recycle()
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun loadPreferences(prefs: SharedPreferences) {
        val likes = prefs.getStringSet("liked_songs", emptySet()) ?: emptySet()
        _likedSongs.value = likes.mapNotNull { it.toLongOrNull() }.toSet()

        _username.value = prefs.getString("profile_username", "Listener") ?: "Listener"
        _showCovers.value = prefs.getBoolean("settings_show_covers", true)
        _visualizerEnabled.value = prefs.getBoolean("settings_visualizer", true)
        _pipEnabled.value = prefs.getBoolean("settings_pip", true)
        _interfaceScale.value = prefs.getFloat("settings_interface_scale", 1.0f).coerceIn(0.85f, 1.20f)
        _themeMode.value = ThemeMode.fromKey(prefs.getString("theme_mode", ThemeMode.DARK_STUDIO.key))

        val savedAccentHex = prefs.getString("theme_accent_hex", "#FF6B4A") ?: "#FF6B4A"
        try {
            _accentColor.value = Color(android.graphics.Color.parseColor(savedAccentHex))
        } catch (_: Exception) {
            _accentColor.value = StudioCoral
        }

        _eqEnabled.value = prefs.getBoolean("eq_enabled", true)
        _equalizerPreset.value = prefs.getString("equalizer_preset", "Flat") ?: "Flat"
        val savedBands = prefs.getString("equalizer_bands", "0,0,0,0,0") ?: "0,0,0,0,0"
        val parsedBands = savedBands.split(",").map { it.toFloatOrNull() ?: 0f }
        _equalizerBands.value = if (parsedBands.size == 5) parsedBands else listOf(0f, 0f, 0f, 0f, 0f)
        _bassBoostStrength.value = prefs.getInt("bass_boost_strength", 0).coerceIn(0, 1000)
        _crossfadeSeconds.value = prefs.getInt("crossfade_seconds", 0).coerceIn(0, 8)
        _skipSilence.value = prefs.getBoolean("skip_silence", false)

        val searches = prefs.getString("recent_searches", "") ?: ""
        if (searches.isNotEmpty()) {
            _recentSearches.value = searches.split("||").filter { it.isNotBlank() }
        }

        val searchPlayed = prefs.getString("search_played_song_ids", "") ?: ""
        if (searchPlayed.isNotEmpty()) {
            _searchPlayedIds.value = searchPlayed.split(",").mapNotNull { it.toLongOrNull() }
        }

        loadPlaylists()
    }

    private fun attachPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
                if (!playing) {
                    statsRepository.flushPlayTime()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    _isPlaying.value = false
                    statsRepository.flushPlayTime()
                    if (_sleepAfterCurrentTrack.value) {
                        _sleepAfterCurrentTrack.value = false
                    }
                }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _repeatMode.value = when (repeatMode) {
                    Player.REPEAT_MODE_ALL -> 1
                    Player.REPEAT_MODE_ONE -> 2
                    else -> 0
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _shuffleModeEnabled.value = shuffleModeEnabled
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (_sleepAfterCurrentTrack.value && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    _sleepAfterCurrentTrack.value = false
                    controller.pause()
                    _isPlaying.value = false
                    showMessage("Sleep timer paused playback at end of track")
                }

                val songId = mediaItem?.mediaId?.toLongOrNull() ?: return
                val matchedSong = _queue.value.find { it.id == songId }
                    ?: _songs.value.find { it.id == songId }
                if (matchedSong != null && _currentSong.value?.id != matchedSong.id) {
                    recordCurrentSongChange(matchedSong)
                }
            }
        })
    }

    /**
     * Re-synchronizes ViewModel state when attaching to an already-running PlaybackService
     * (e.g. after returning from background, rotation, or process recreation).
     */
    private fun syncFromExistingController(controller: MediaController) {
        _isPlaying.value = controller.isPlaying
        _shuffleModeEnabled.value = controller.shuffleModeEnabled
        _repeatMode.value = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> 1
            Player.REPEAT_MODE_ONE -> 2
            else -> 0
        }
        _playbackSpeed.value = controller.playbackParameters.speed

        val activeId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        if (activeId != null) {
            val found = _songs.value.find { it.id == activeId }
            if (found != null) {
                _currentSong.value = found
            }
        }
        if (controller.mediaItemCount > 0 && _songs.value.isNotEmpty()) {
            val restoredQueue = (0 until controller.mediaItemCount).mapNotNull { idx ->
                val id = controller.getMediaItemAt(idx).mediaId.toLongOrNull()
                _songs.value.find { it.id == id }
            }
            if (restoredQueue.isNotEmpty()) {
                _queue.value = restoredQueue
            }
        }
    }

    fun loadMedia(includeBuiltInDemoIfEmpty: Boolean = true) {
        viewModelScope.launch {
            _isLoadingLibrary.value = true
            val audioFiles = mediaRepository.getAudioFiles(includeBuiltInDemoIfEmpty)
            val sorted = sortSongsList(audioFiles, _sortType.value, _sortAscending.value)
            _songs.value = sorted

            // Only seed queue if nothing is currently queued (NEVER clobber an active playlist queue!)
            if (_queue.value.isEmpty() && sorted.isNotEmpty()) {
                _queue.value = sorted
                _activeQueueSource.value = "All Tracks"
            }

            // Re-sync current song if PlaybackService was already playing before songs finished loading
            mediaController?.currentMediaItem?.mediaId?.toLongOrNull()?.let { activeId ->
                sorted.find { it.id == activeId }?.let { _currentSong.value = it }
            }

            val savedRecents = sharedPrefs?.getString("settings_recently_played", "") ?: ""
            if (savedRecents.isNotEmpty()) {
                val idList = savedRecents.split(",").mapNotNull { it.toLongOrNull() }
                val recentsList = idList.mapNotNull { id -> sorted.find { it.id == id } }
                _recentlyPlayed.value = if (recentsList.isNotEmpty()) recentsList else sorted.take(5)
            } else {
                _recentlyPlayed.value = sorted.take(5)
            }
            _isLoadingLibrary.value = false
        }
    }

    fun importAudioFiles(uris: List<Uri>) {
        viewModelScope.launch {
            val added = mediaRepository.importAudioUris(uris)
            if (added > 0) {
                loadMedia(includeBuiltInDemoIfEmpty = true)
                showMessage("Imported $added audio ${if (added == 1) "file" else "files"}")
            } else {
                showMessage("Selected audio is already in your library")
            }
        }
    }

    // --- MediaItem Builder with rich lock-screen / notification metadata ---

    private fun Song.toMediaItem(): MediaItem {
        val metaBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setGenre(genre)
        if (trackNumber > 0) {
            metaBuilder.setTrackNumber(trackNumber)
        }
        val artUri = albumArtUri
        if (artUri != null) {
            metaBuilder.setArtworkUri(artUri)
        } else {
            defaultArtworkBytes?.let { bytes ->
                metaBuilder.setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            }
        }

        return MediaItem.Builder()
            .setUri(uri)
            .setMediaId(id.toString())
            .setMediaMetadata(metaBuilder.build())
            .build()
    }

    // --- Single-Pass Atomic Playback & Strict Playlist Queue Isolation ---

    fun playFromList(
        song: Song,
        sourceList: List<Song>,
        sourceLabel: String = "All Tracks",
        playlistId: String? = null,
        shuffle: Boolean = false
    ) {
        val cleanList = sourceList.ifEmpty { listOf(song) }
        val finalQueue = if (shuffle && cleanList.size > 1) {
            val rest = cleanList.filter { it.id != song.id }.shuffled()
            listOf(song) + rest
        } else {
            cleanList
        }
        val startIndex = finalQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)

        _queue.value = finalQueue
        _activeQueueSource.value = sourceLabel
        _activePlaylistId.value = playlistId

        val controller = mediaController
        if (controller != null) {
            // Keep ExoPlayer shuffle synced: when playing a playlist in order, disable player shuffle
            controller.shuffleModeEnabled = false
            _shuffleModeEnabled.value = false

            val mediaItems = finalQueue.map { it.toMediaItem() }
            controller.setMediaItems(mediaItems, startIndex, 0L)
            controller.prepare()
            controller.play()
        }
        recordCurrentSongChange(song)
        _isPlaying.value = true
    }

    fun playPlaylistSequential(playlistId: String) {
        val playlist = _playlists.value.find { it.id == playlistId } ?: return
        val playlistSongs = resolvePlaylistSongs(playlist)
        if (playlistSongs.isEmpty()) {
            showMessage("Playlist \"${playlist.name}\" has no songs yet")
            return
        }
        playFromList(
            song = playlistSongs.first(),
            sourceList = playlistSongs,
            sourceLabel = "Playlist · ${playlist.name}",
            playlistId = playlist.id,
            shuffle = false
        )
    }

    fun playPlaylistRandom(playlistId: String) {
        val playlist = _playlists.value.find { it.id == playlistId } ?: return
        val playlistSongs = resolvePlaylistSongs(playlist)
        if (playlistSongs.isEmpty()) {
            showMessage("Playlist \"${playlist.name}\" has no songs yet")
            return
        }
        val shuffled = playlistSongs.shuffled()
        playFromList(
            song = shuffled.first(),
            sourceList = shuffled,
            sourceLabel = "Shuffled · ${playlist.name}",
            playlistId = playlist.id,
            shuffle = false // Already shuffled into explicit queue order so Queue screen matches playback 1:1
        )
    }

    fun playAllShuffled(sourceList: List<Song> = _songs.value, sourceLabel: String = "Shuffled Library") {
        if (sourceList.isEmpty()) return
        val shuffled = sourceList.shuffled()
        playFromList(
            song = shuffled.first(),
            sourceList = shuffled,
            sourceLabel = sourceLabel,
            playlistId = null,
            shuffle = false
        )
    }

    fun playSongAtIndex(index: Int) {
        val currentQueue = _queue.value
        if (index !in currentQueue.indices) return
        val song = currentQueue[index]
        val controller = mediaController
        if (controller != null) {
            if (controller.mediaItemCount != currentQueue.size) {
                controller.setMediaItems(currentQueue.map { it.toMediaItem() }, index, 0L)
            } else {
                controller.seekTo(index, 0L)
            }
            controller.prepare()
            controller.play()
        }
        recordCurrentSongChange(song)
        _isPlaying.value = true
    }

    fun playNextInQueue(song: Song) {
        val currentQueue = _queue.value.toMutableList()
        val controller = mediaController
        val currentIndex = controller?.currentMediaItemIndex
            ?.takeIf { it in currentQueue.indices }
            ?: currentQueue.indexOfFirst { it.id == _currentSong.value?.id }.coerceAtLeast(-1)

        val insertIndex = (currentIndex + 1).coerceIn(0, currentQueue.size)
        currentQueue.add(insertIndex, song)
        _queue.value = currentQueue
        controller?.addMediaItem(insertIndex, song.toMediaItem())
        showMessage("\"${song.title}\" will play next")
    }

    fun addToQueue(song: Song) {
        val currentQueue = _queue.value.toMutableList()
        currentQueue.add(song)
        _queue.value = currentQueue
        mediaController?.addMediaItem(song.toMediaItem())
        showMessage("Added \"${song.title}\" to queue")
    }

    fun addListToQueue(list: List<Song>, label: String) {
        if (list.isEmpty()) return
        val currentQueue = _queue.value.toMutableList()
        currentQueue.addAll(list)
        _queue.value = currentQueue
        mediaController?.addMediaItems(list.map { it.toMediaItem() })
        showMessage("Added $label (${list.size} tracks) to queue")
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val list = _queue.value.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        _queue.value = list
        mediaController?.moveMediaItem(fromIndex, toIndex)
    }

    fun removeQueueItem(index: Int) {
        val list = _queue.value.toMutableList()
        if (index !in list.indices) return
        val removed = list.removeAt(index)
        _queue.value = list
        mediaController?.removeMediaItem(index)
        if (list.isEmpty()) {
            _currentSong.value = null
            _isPlaying.value = false
        } else if (removed.id == _currentSong.value?.id) {
            val nextIdx = index.coerceAtMost(list.lastIndex)
            _currentSong.value = list[nextIdx]
        }
    }

    fun clearUpcomingQueue() {
        val current = _currentSong.value ?: return
        _queue.value = listOf(current)
        mediaController?.let { controller ->
            val currentIdx = controller.currentMediaItemIndex
            if (currentIdx >= 0 && controller.mediaItemCount > 1) {
                if (currentIdx + 1 < controller.mediaItemCount) {
                    controller.removeMediaItems(currentIdx + 1, controller.mediaItemCount)
                }
                if (currentIdx > 0) {
                    controller.removeMediaItems(0, currentIdx)
                }
            }
        }
        showMessage("Cleared upcoming tracks")
    }

    fun saveQueueAsPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || _queue.value.isEmpty()) return
        val newPlaylist = Playlist(
            name = trimmed,
            songIds = _queue.value.map { it.id }.distinct()
        )
        _playlists.value = _playlists.value + newPlaylist
        savePlaylists()
        showMessage("Saved queue as \"$trimmed\"")
    }

    fun togglePlayback() {
        val controller = mediaController
        if (_currentSong.value == null) {
            val seed = _queue.value.ifEmpty { _songs.value }
            if (seed.isNotEmpty()) {
                playFromList(seed.first(), seed, _activeQueueSource.value)
            }
            return
        }
        if (controller == null) {
            _isPlaying.value = !_isPlaying.value
            return
        }
        if (controller.isPlaying) {
            controller.pause()
            _isPlaying.value = false
        } else {
            if (controller.mediaItemCount == 0 && _queue.value.isNotEmpty()) {
                val idx = _queue.value.indexOfFirst { it.id == _currentSong.value?.id }.coerceAtLeast(0)
                controller.setMediaItems(_queue.value.map { it.toMediaItem() }, idx, 0L)
                controller.prepare()
            } else if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0, 0L)
            }
            controller.play()
            _isPlaying.value = true
        }
    }

    fun playNext() {
        val controller = mediaController
        val currentQueue = _queue.value
        if (controller != null) {
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
                if (!controller.isPlaying) {
                    controller.prepare()
                    controller.play()
                }
            } else if (currentQueue.isNotEmpty()) {
                // Respect queue boundaries strictly (e.g., stays inside active playlist!)
                playSongAtIndex(0)
            }
        } else if (currentQueue.isNotEmpty()) {
            val currentIdx = currentQueue.indexOfFirst { it.id == _currentSong.value?.id }
            val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % currentQueue.size else 0
            playSongAtIndex(nextIdx)
        }
    }

    fun playPrevious() {
        val controller = mediaController
        val currentQueue = _queue.value
        if (controller != null) {
            if (controller.currentPosition > 3000L) {
                controller.seekTo(0L)
            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
            } else if (currentQueue.isNotEmpty()) {
                playSongAtIndex(currentQueue.lastIndex)
            }
        } else if (currentQueue.isNotEmpty()) {
            val currentIdx = currentQueue.indexOfFirst { it.id == _currentSong.value?.id }
            val prevIdx = if (currentIdx > 0) currentIdx - 1 else currentQueue.lastIndex
            playSongAtIndex(prevIdx)
        }
    }

    fun stopPlayback() {
        mediaController?.let { controller ->
            controller.pause()
            controller.seekTo(0L)
        }
        _isPlaying.value = false
        statsRepository.flushPlayTime()
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun toggleRepeatMode() {
        val nextMode = (_repeatMode.value + 1) % 3
        _repeatMode.value = nextMode
        mediaController?.repeatMode = when (nextMode) {
            1 -> Player.REPEAT_MODE_ALL
            2 -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun toggleShuffleMode() {
        val nextMode = !_shuffleModeEnabled.value
        _shuffleModeEnabled.value = nextMode
        mediaController?.shuffleModeEnabled = nextMode
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        mediaController?.playbackParameters = PlaybackParameters(clamped)
        _playbackSpeed.value = clamped
    }

    private fun recordCurrentSongChange(song: Song) {
        if (_currentSong.value?.id == song.id) return
        _currentSong.value = song
        statsRepository.recordTrackPlay(song.id)

        val currentRecents = _recentlyPlayed.value.toMutableList()
        currentRecents.removeAll { it.id == song.id }
        currentRecents.add(0, song)
        val updatedRecents = currentRecents.take(12)
        _recentlyPlayed.value = updatedRecents
        sharedPrefs?.edit()
            ?.putString("settings_recently_played", updatedRecents.joinToString(",") { it.id.toString() })
            ?.apply()
    }

    // --- Likes & Playlists ---

    fun toggleLike(songId: Long) {
        val current = _likedSongs.value.toMutableSet()
        val added = if (current.contains(songId)) {
            current.remove(songId)
            false
        } else {
            current.add(songId)
            true
        }
        _likedSongs.value = current
        sharedPrefs?.edit()
            ?.putStringSet("liked_songs", current.map { it.toString() }.toSet())
            ?.apply()
        showMessage(if (added) "Added to Liked Songs" else "Removed from Liked Songs")
    }

    fun resolvePlaylistSongs(playlist: Playlist): List<Song> {
        val songMap = _songs.value.associateBy { it.id }
        return playlist.songIds.mapNotNull { songMap[it] }
    }

    fun createPlaylist(name: String, initialSongIds: List<Long> = emptyList()): Playlist? {
        val sanitized = sanitizePlaylistName(name)
        if (sanitized.isEmpty()) return null
        val created = Playlist(name = sanitized, songIds = initialSongIds.distinct())
        _playlists.value = _playlists.value + created
        savePlaylists()
        showMessage("Created playlist \"$sanitized\"")
        return created
    }

    fun renamePlaylist(id: String, newName: String) {
        val sanitized = sanitizePlaylistName(newName)
        if (sanitized.isEmpty()) return
        _playlists.value = _playlists.value.map {
            if (it.id == id) it.copy(name = sanitized) else it
        }
        if (_activePlaylistId.value == id) {
            _activeQueueSource.value = "Playlist · $sanitized"
        }
        savePlaylists()
        showMessage("Renamed playlist to \"$sanitized\"")
    }

    fun deletePlaylist(id: String) {
        val target = _playlists.value.find { it.id == id }
        _playlists.value = _playlists.value.filterNot { it.id == id }
        if (_activePlaylistId.value == id) {
            _activePlaylistId.value = null
        }
        savePlaylists()
        if (target != null) {
            showMessage("Deleted \"${target.name}\"")
        }
    }

    fun addSongToPlaylist(playlistId: String, songId: Long) {
        var added = false
        var playlistName = ""
        _playlists.value = _playlists.value.map { pl ->
            if (pl.id == playlistId) {
                playlistName = pl.name
                if (songId !in pl.songIds) {
                    added = true
                    pl.copy(songIds = pl.songIds + songId)
                } else pl
            } else pl
        }
        savePlaylists()
        if (added && _activePlaylistId.value == playlistId) {
            _songs.value.find { it.id == songId }?.let { song ->
                _queue.value = _queue.value + song
                mediaController?.addMediaItem(song.toMediaItem())
            }
        }
        if (playlistName.isNotEmpty()) {
            showMessage(if (added) "Added to \"$playlistName\"" else "Already in \"$playlistName\"")
        }
    }

    fun addSongsToPlaylist(playlistId: String, songIds: List<Long>) {
        if (songIds.isEmpty()) return
        var addedIds: List<Long> = emptyList()
        var playlistName = ""
        _playlists.value = _playlists.value.map { pl ->
            if (pl.id == playlistId) {
                playlistName = pl.name
                val existing = pl.songIds.toSet()
                val newOnes = songIds.filter { it !in existing }.distinct()
                addedIds = newOnes
                pl.copy(songIds = pl.songIds + newOnes)
            } else pl
        }
        savePlaylists()
        if (addedIds.isNotEmpty() && _activePlaylistId.value == playlistId) {
            val songMap = _songs.value.associateBy { it.id }
            val appended = addedIds.mapNotNull { songMap[it] }
            if (appended.isNotEmpty()) {
                _queue.value = _queue.value + appended
                mediaController?.addMediaItems(appended.map { it.toMediaItem() })
            }
        }
        if (addedIds.isNotEmpty()) {
            val addedCount = addedIds.size
            showMessage("Added $addedCount ${if (addedCount == 1) "track" else "tracks"} to \"$playlistName\"")
        }
    }

    fun removeSongFromPlaylist(playlistId: String, songId: Long) {
        _playlists.value = _playlists.value.map { pl ->
            if (pl.id == playlistId) pl.copy(songIds = pl.songIds.filterNot { it == songId }) else pl
        }
        savePlaylists()
        // If this playlist is currently playing, keep active queue strictly synced!
        if (_activePlaylistId.value == playlistId) {
            val idx = _queue.value.indexOfFirst { it.id == songId }
            if (idx != -1) {
                removeQueueItem(idx)
            }
        }
        showMessage("Removed track from playlist")
    }

    fun clearPlaylist(playlistId: String) {
        _playlists.value = _playlists.value.map { pl ->
            if (pl.id == playlistId) pl.copy(songIds = emptyList()) else pl
        }
        savePlaylists()
        if (_activePlaylistId.value == playlistId) {
            stopPlayback()
            _queue.value = emptyList()
            _currentSong.value = null
            mediaController?.clearMediaItems()
        }
        showMessage("Cleared playlist")
    }

    fun requestAddToPlaylist(song: Song?) {
        _songToAddToPlaylist.value = song
    }

    fun showSongInfo(song: Song?) {
        _songInfoTarget.value = song
    }

    private fun sanitizePlaylistName(raw: String): String =
        raw.trim().replace(";;", " ").replace("##", " ")

    private fun loadPlaylists() {
        val raw = sharedPrefs?.getString("playlists_data", "") ?: ""
        if (raw.isEmpty()) {
            _playlists.value = emptyList()
            return
        }
        val list = mutableListOf<Playlist>()
        for (part in raw.split(";;")) {
            if (part.isBlank()) continue
            val fields = part.split("##")
            if (fields.size >= 2) {
                val id = fields[0]
                val name = fields[1]
                val idsStr = fields.getOrNull(2).orEmpty()
                val songIds = if (idsStr.isEmpty()) emptyList()
                else idsStr.split(",").mapNotNull { it.toLongOrNull() }
                list.add(Playlist(id, name, songIds))
            }
        }
        _playlists.value = list
    }

    private fun savePlaylists() {
        val serialized = _playlists.value.joinToString(";;") { playlist ->
            "${playlist.id}##${playlist.name}##${playlist.songIds.joinToString(",")}"
        }
        sharedPrefs?.edit()?.putString("playlists_data", serialized)?.apply()
    }

    // --- Sorting & Search ---

    fun setSorting(type: String, ascending: Boolean) {
        _sortType.value = type
        _sortAscending.value = ascending
        _songs.value = sortSongsList(_songs.value, type, ascending)
    }

    internal fun sortSongsList(list: List<Song>, type: String, ascending: Boolean): List<Song> {
        return when (type) {
            "Artist" -> if (ascending) list.sortedBy { it.artist.lowercase() } else list.sortedByDescending { it.artist.lowercase() }
            "Duration" -> if (ascending) list.sortedBy { it.duration } else list.sortedByDescending { it.duration }
            "Date Added" -> if (ascending) list.sortedBy { it.dateAdded } else list.sortedByDescending { it.dateAdded }
            else -> if (ascending) list.sortedBy { it.title.lowercase() } else list.sortedByDescending { it.title.lowercase() }
        }
    }

    fun addRecentSearch(query: String) {
        val trimmed = query.trim().replace("||", " ")
        if (trimmed.isEmpty()) return
        val current = _recentSearches.value.toMutableList()
        current.removeAll { it.equals(trimmed, ignoreCase = true) }
        current.add(0, trimmed)
        val capped = current.take(8)
        _recentSearches.value = capped
        sharedPrefs?.edit()?.putString("recent_searches", capped.joinToString("||"))?.apply()
    }

    fun removeRecentSearch(query: String) {
        val updated = _recentSearches.value.filterNot { it == query }
        _recentSearches.value = updated
        sharedPrefs?.edit()?.putString("recent_searches", updated.joinToString("||"))?.apply()
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
        sharedPrefs?.edit()?.putString("recent_searches", "")?.apply()
    }

    fun registerSearchPlayedSong(songId: Long) {
        val current = _searchPlayedIds.value.toMutableList()
        current.remove(songId)
        current.add(0, songId)
        val capped = current.take(15)
        _searchPlayedIds.value = capped
        sharedPrefs?.edit()?.putString("search_played_song_ids", capped.joinToString(","))?.apply()
    }

    // --- Audio DSP & Settings ---

    fun setEqEnabled(enabled: Boolean) {
        _eqEnabled.value = enabled
        sharedPrefs?.edit()?.putBoolean("eq_enabled", enabled)?.apply()
    }

    fun setEqualizerPreset(presetName: String) {
        _equalizerPreset.value = presetName
        sharedPrefs?.edit()?.putString("equalizer_preset", presetName)?.apply()
        EqualizerPreset.fromLabel(presetName)?.let { preset ->
            setEqualizerBands(preset.bands)
        }
    }

    fun setEqualizerBands(bands: List<Float>) {
        val clamped = bands.map { it.coerceIn(-12f, 12f) }
        _equalizerBands.value = clamped
        sharedPrefs?.edit()?.putString("equalizer_bands", clamped.joinToString(","))?.apply()
    }

    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _bassBoostStrength.value = clamped
        sharedPrefs?.edit()?.putInt("bass_boost_strength", clamped)?.apply()
    }

    fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 8)
        _crossfadeSeconds.value = clamped
        sharedPrefs?.edit()?.putInt("crossfade_seconds", clamped)?.apply()
    }

    fun setSkipSilence(enabled: Boolean) {
        _skipSilence.value = enabled
        sharedPrefs?.edit()?.putBoolean("skip_silence", enabled)?.apply()
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        sharedPrefs?.edit()?.putString("theme_mode", mode.key)?.apply()
    }

    fun setAccentColor(color: Color) {
        _accentColor.value = color
        val r = (color.red * 255).toInt().coerceIn(0, 255)
        val g = (color.green * 255).toInt().coerceIn(0, 255)
        val b = (color.blue * 255).toInt().coerceIn(0, 255)
        val hex = String.format("#%02X%02X%02X", r, g, b)
        sharedPrefs?.edit()?.putString("theme_accent_hex", hex)?.apply()
    }

    fun setShowCovers(show: Boolean) {
        _showCovers.value = show
        sharedPrefs?.edit()?.putBoolean("settings_show_covers", show)?.apply()
    }

    fun setVisualizerEnabled(enabled: Boolean) {
        _visualizerEnabled.value = enabled
        sharedPrefs?.edit()?.putBoolean("settings_visualizer", enabled)?.apply()
    }

    fun setPipEnabled(enabled: Boolean) {
        _pipEnabled.value = enabled
        sharedPrefs?.edit()?.putBoolean("settings_pip", enabled)?.apply()
    }

    fun setInterfaceScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.20f)
        _interfaceScale.value = clamped
        sharedPrefs?.edit()?.putFloat("settings_interface_scale", clamped)?.apply()
    }

    fun setUsername(name: String) {
        val sanitized = name.trim().ifEmpty { "Listener" }
        _username.value = sanitized
        sharedPrefs?.edit()?.putString("profile_username", sanitized)?.apply()
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearImageCache(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val loader = context.applicationContext.imageLoader
            val diskSizeBytes = loader.diskCache?.size ?: 0L
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
            withContext(Dispatchers.Main) {
                val freedLabel = if (diskSizeBytes > 1024) {
                    "Cleared ${String.format(java.util.Locale.US, "%.1f MB", diskSizeBytes / (1024.0 * 1024.0))} cache"
                } else {
                    "Image cache cleared"
                }
                showMessage(freedLabel)
            }
        }
    }

    // --- Sleep Timer with Live Countdown ---

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        _sleepAfterCurrentTrack.value = false
        if (minutes <= 0) {
            _sleepTimerRemainingMs.value = 0L
            return
        }
        val targetEndMs = System.currentTimeMillis() + minutes * 60_000L
        _sleepTimerRemainingMs.value = minutes * 60_000L
        sleepTimerJob = viewModelScope.launch {
            while (isActive) {
                val remaining = (targetEndMs - System.currentTimeMillis()).coerceAtLeast(0L)
                _sleepTimerRemainingMs.value = remaining
                if (remaining == 0L) {
                    stopPlayback()
                    showMessage("Sleep timer paused playback")
                    break
                }
                delay(1000L)
            }
        }
        showMessage("Sleep timer set for $minutes min")
    }

    fun setSleepAfterCurrentTrack(enabled: Boolean) {
        sleepTimerJob?.cancel()
        _sleepTimerRemainingMs.value = 0L
        _sleepAfterCurrentTrack.value = enabled
        if (enabled) {
            showMessage("Playback will pause after this track")
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerRemainingMs.value = 0L
        _sleepAfterCurrentTrack.value = false
        showMessage("Sleep timer canceled")
    }

    override fun onCleared() {
        super.onCleared()
        statsRepository.flushPlayTime()
        sleepTimerJob?.cancel()
        try {
            mediaControllerFuture?.let { MediaController.releaseFuture(it) }
        } catch (_: Exception) {
        }
    }

    class Factory(
        private val repository: MediaRepository,
        private val statsRepository: StatsRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MusicViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MusicViewModel(repository, statsRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
