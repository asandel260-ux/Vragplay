package com.example.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var crossfadeMonitorJob: Job? = null
    private var fadeInJob: Job? = null

    private lateinit var sharedPrefs: SharedPreferences

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            "equalizer_bands", "eq_enabled", "bass_boost_strength" -> applyAudioEffects()
            "skip_silence" -> applySkipSilence()
            "crossfade_seconds" -> restartCrossfadeMonitor()
        }
    }

    override fun onCreate() {
        super.onCreate()
        sharedPrefs = getSharedPreferences("vrag_prefs", Context.MODE_PRIVATE)
        sharedPrefs.registerOnSharedPreferenceChangeListener(prefListener)

        // Configure Media3's MediaStyle notification provider with clean branding
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(NOTIFICATION_CHANNEL_ID)
            .setChannelName(R.string.notification_channel_name)
            .setNotificationId(NOTIFICATION_ID)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_stat_music)
        setMediaNotificationProvider(notificationProvider)

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        applySkipSilence()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                    attachAudioEffects(audioSessionId)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    restartCrossfadeMonitor()
                } else {
                    crossfadeMonitorJob?.cancel()
                    fadeInJob?.cancel()
                    player.volume = 1f
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val crossfadeSec = sharedPrefs.getInt("crossfade_seconds", 0)
                if (crossfadeSec > 0 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && player.isPlaying) {
                    runFadeIn(crossfadeSec)
                } else {
                    fadeInJob?.cancel()
                    player.volume = 1f
                }
            }
        })

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()

        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            attachAudioEffects(player.audioSessionId)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    private fun attachAudioEffects(audioSessionId: Int) {
        releaseAudioEffects()
        try {
            equalizer = Equalizer(0, audioSessionId)
        } catch (_: Exception) {
            equalizer = null
        }
        try {
            bassBoost = BassBoost(0, audioSessionId)
        } catch (_: Exception) {
            bassBoost = null
        }
        applyAudioEffects()
    }

    private fun applyAudioEffects() {
        val eqEnabled = sharedPrefs.getBoolean("eq_enabled", true)
        val bassStrength = sharedPrefs.getInt("bass_boost_strength", 0).coerceIn(0, 1000)

        try {
            equalizer?.let { eq ->
                eq.enabled = eqEnabled
                if (eqEnabled) {
                    val bandsStr = sharedPrefs.getString("equalizer_bands", "0,0,0,0,0") ?: "0,0,0,0,0"
                    val bandLevels = bandsStr.split(",").map { it.toFloatOrNull() ?: 0f }
                    val numBands = eq.numberOfBands.toInt()
                    val levelRange = eq.bandLevelRange
                    val minLevel = levelRange[0].toInt()
                    val maxLevel = levelRange[1].toInt()
                    for (i in 0 until minOf(numBands, bandLevels.size)) {
                        val millibels = (bandLevels[i] * 100f).toInt().coerceIn(minLevel, maxLevel)
                        eq.setBandLevel(i.toShort(), millibels.toShort())
                    }
                }
            }
        } catch (_: Exception) {
            // AudioEffect can fail on some emulators without hardware DSP
        }

        try {
            bassBoost?.let { bb ->
                bb.enabled = eqEnabled && bassStrength > 0
                if (bb.strengthSupported && eqEnabled) {
                    bb.setStrength(bassStrength.toShort())
                }
            }
        } catch (_: Exception) {
            // Ignore unsupported BassBoost hardware
        }
    }

    private fun applySkipSilence() {
        try {
            player.skipSilenceEnabled = sharedPrefs.getBoolean("skip_silence", false)
        } catch (_: Exception) {
        }
    }

    private fun restartCrossfadeMonitor() {
        crossfadeMonitorJob?.cancel()
        val crossfadeSec = sharedPrefs.getInt("crossfade_seconds", 0)
        if (crossfadeSec <= 0 || !player.isPlaying) {
            player.volume = 1f
            return
        }
        val fadeMs = crossfadeSec * 1000L
        crossfadeMonitorJob = serviceScope.launch {
            while (isActive && player.isPlaying) {
                val duration = player.duration
                val position = player.currentPosition
                if (duration > fadeMs * 2 && position >= 0) {
                    val remaining = duration - position
                    if (remaining in 1..fadeMs && (player.hasNextMediaItem() || player.repeatMode != Player.REPEAT_MODE_OFF)) {
                        val fraction = (remaining.toFloat() / fadeMs.toFloat()).coerceIn(0.05f, 1f)
                        player.volume = fraction
                        delay(80L)
                        continue
                    } else if (fadeInJob?.isActive != true && player.volume < 0.99f) {
                        player.volume = 1f
                    }
                }
                delay(250L)
            }
        }
    }

    private fun runFadeIn(crossfadeSec: Int) {
        fadeInJob?.cancel()
        fadeInJob = serviceScope.launch {
            val steps = 20
            val stepDelay = ((crossfadeSec * 1000L) / steps).coerceAtLeast(35L)
            for (s in 1..steps) {
                if (!player.isPlaying) break
                player.volume = (s.toFloat() / steps.toFloat()).coerceIn(0.05f, 1f)
                delay(stepDelay)
            }
            player.volume = 1f
        }
    }

    private fun releaseAudioEffects() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        bassBoost = null
    }

    override fun onDestroy() {
        serviceScope.cancel()
        sharedPrefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        releaseAudioEffects()

        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_CHANNEL_ID = "vrag_playback_channel"
        private const val NOTIFICATION_ID = 1001
    }
}
