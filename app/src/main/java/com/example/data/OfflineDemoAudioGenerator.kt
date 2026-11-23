package com.example.data

import android.content.Context
import android.net.Uri
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates lightweight, warm, genuinely musical offline PCM WAV studio sessions
 * in app cache when the device has no local audio files. Runs strictly offline with zero network usage.
 */
object OfflineDemoAudioGenerator {

    data class DemoSpec(
        val id: Long,
        val fileName: String,
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val year: Int,
        val trackNumber: Int,
        val chordsHz: List<DoubleArray>,
        val arpPattern: IntArray,
        val tempoBpm: Double
    )

    internal val demoSpecs = listOf(
        DemoSpec(
            id = 90001L,
            fileName = "amber_horizon.wav",
            title = "Amber Horizon",
            artist = "Kora & Loom",
            album = "Warm Tape Sessions",
            genre = "Ambient",
            year = 2025,
            trackNumber = 1,
            chordsHz = listOf(
                doubleArrayOf(220.0, 261.63, 329.63, 392.00), // Am7
                doubleArrayOf(174.61, 220.0, 261.63, 329.63), // Fmaj7
                doubleArrayOf(196.00, 246.94, 293.66, 392.00), // G6
                doubleArrayOf(164.81, 196.00, 246.94, 329.63)  // Em7
            ),
            arpPattern = intArrayOf(0, 1, 2, 3, 2, 1),
            tempoBpm = 76.0
        ),
        DemoSpec(
            id = 90002L,
            fileName = "midnight_velvet.wav",
            title = "Midnight Velvet",
            artist = "Nocturne Ensemble",
            album = "After Hours Analog",
            genre = "Lo-Fi",
            year = 2025,
            trackNumber = 2,
            chordsHz = listOf(
                doubleArrayOf(146.83, 220.00, 261.63, 329.63), // Dm9
                doubleArrayOf(196.00, 246.94, 329.63, 349.23), // G13
                doubleArrayOf(130.81, 196.00, 246.94, 329.63), // Cmaj7
                doubleArrayOf(110.00, 196.00, 261.63, 329.63)  // Am7
            ),
            arpPattern = intArrayOf(0, 2, 1, 3, 1, 2),
            tempoBpm = 84.0
        ),
        DemoSpec(
            id = 90003L,
            fileName = "solstice_pulse.wav",
            title = "Solstice Pulse",
            artist = "Solis & Vane",
            album = "Prismatics",
            genre = "Electronic",
            year = 2026,
            trackNumber = 3,
            chordsHz = listOf(
                doubleArrayOf(164.81, 246.94, 329.63, 392.00), // Em7
                doubleArrayOf(130.81, 196.00, 261.63, 329.63), // Cmaj
                doubleArrayOf(196.00, 293.66, 392.00, 493.88), // Gmaj
                doubleArrayOf(146.83, 220.00, 293.66, 369.99)  // Dmaj
            ),
            arpPattern = intArrayOf(0, 1, 3, 2, 3, 1),
            tempoBpm = 104.0
        ),
        DemoSpec(
            id = 90004L,
            fileName = "glass_rain.wav",
            title = "Glass Rain",
            artist = "Maren Solberg",
            album = "Quiet Rooms",
            genre = "Acoustic",
            year = 2024,
            trackNumber = 4,
            chordsHz = listOf(
                doubleArrayOf(174.61, 220.00, 261.63, 349.23), // F
                doubleArrayOf(130.81, 164.81, 196.00, 261.63), // C
                doubleArrayOf(146.83, 174.61, 220.00, 293.66), // Dm
                doubleArrayOf(116.54, 174.61, 233.08, 293.66)  // Bb
            ),
            arpPattern = intArrayOf(0, 3, 2, 1, 2, 3),
            tempoBpm = 72.0
        ),
        DemoSpec(
            id = 90005L,
            fileName = "velodrome_drift.wav",
            title = "Velodrome Drift",
            artist = "Nocturne Ensemble",
            album = "After Hours Analog",
            genre = "Synthwave",
            year = 2026,
            trackNumber = 5,
            chordsHz = listOf(
                doubleArrayOf(110.00, 164.81, 220.00, 261.63), // Am
                doubleArrayOf(130.81, 196.00, 261.63, 329.63), // C
                doubleArrayOf(146.83, 220.00, 293.66, 349.23), // Dm
                doubleArrayOf(164.81, 246.94, 329.63, 392.00)  // Em
            ),
            arpPattern = intArrayOf(0, 1, 2, 3, 1, 2),
            tempoBpm = 96.0
        )
    )

    private const val SAMPLE_RATE = 22050
    private const val DURATION_SECONDS = 24

    fun ensureDemoSongs(context: Context): List<Song> {
        val demoDir = File(context.cacheDir, "vrag_studio_tracks")
        if (!demoDir.exists()) demoDir.mkdirs()

        val nowSec = System.currentTimeMillis() / 1000L
        return demoSpecs.mapIndexed { idx, spec ->
            val file = File(demoDir, spec.fileName)
            if (!file.exists() || file.length() < 1024L) {
                writeSynthesizedWav(file, spec)
            }
            Song(
                id = spec.id,
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                duration = DURATION_SECONDS * 1000L,
                uri = Uri.fromFile(file),
                albumId = 0L,
                year = spec.year,
                composer = spec.artist,
                path = file.absolutePath,
                dateAdded = nowSec - (idx * 3600L),
                size = file.length(),
                mimeType = "audio/wav",
                trackNumber = spec.trackNumber,
                genre = spec.genre,
                isBuiltInDemo = true
            )
        }
    }

    internal fun writeSynthesizedWav(file: File, spec: DemoSpec) {
        val totalSamples = SAMPLE_RATE * DURATION_SECONDS
        val dataBytes = totalSamples * 2
        val byteRate = SAMPLE_RATE * 2
        val header = buildWavHeader(dataBytes, SAMPLE_RATE, 1, 16, byteRate)

        val chordDurationSamples = totalSamples / spec.chordsHz.size
        val stepDurationSec = 60.0 / (spec.tempoBpm * 2.0)
        val stepSamples = (stepDurationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)

        BufferedOutputStream(FileOutputStream(file), 32768).use { out ->
            out.write(header)
            val buffer = ByteArray(4096)
            var bufIdx = 0

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val chordIdx = (i / chordDurationSamples).coerceAtMost(spec.chordsHz.size - 1)
                val chord = spec.chordsHz[chordIdx]
                val posInChord = (i % chordDurationSamples).toDouble() / chordDurationSamples

                // Smooth pad crossfade envelope inside each chord bar
                val chordEnv = when {
                    posInChord < 0.08 -> posInChord / 0.08
                    posInChord > 0.92 -> (1.0 - posInChord) / 0.08
                    else -> 1.0
                }

                // Warm lush harmonic pad
                var pad = 0.0
                for (n in chord.indices) {
                    val freq = chord[n]
                    pad += sin(2.0 * PI * freq * t) * 0.14
                    pad += sin(2.0 * PI * (freq * 2.0) * t) * 0.03
                }
                // Sub bass root note
                val bass = sin(2.0 * PI * (chord[0] * 0.5) * t) * 0.20

                // Gentle plucked bell/rhodes arpeggio note
                val stepIndex = (i / stepSamples) % spec.arpPattern.size
                val noteIdx = spec.arpPattern[stepIndex] % chord.size
                val stepProgress = (i % stepSamples).toDouble() / stepSamples
                val pluckEnv = if (stepProgress < 0.03) {
                    stepProgress / 0.03
                } else {
                    kotlin.math.exp(-4.5 * (stepProgress - 0.03))
                }
                val arpFreq = chord[noteIdx] * 2.0
                val pluck = (sin(2.0 * PI * arpFreq * t) + 0.25 * sin(2.0 * PI * arpFreq * 2.0 * t)) * 0.16 * pluckEnv

                // Global fade-in / fade-out (1.0s) for seamless loops
                val globalEnv = when {
                    i < SAMPLE_RATE -> i.toDouble() / SAMPLE_RATE
                    i > totalSamples - SAMPLE_RATE -> (totalSamples - i).toDouble() / SAMPLE_RATE
                    else -> 1.0
                }

                val sampleDouble = ((pad + bass) * chordEnv + pluck) * globalEnv * 0.85
                val pcm = (sampleDouble.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt()

                buffer[bufIdx++] = (pcm and 0xFF).toByte()
                buffer[bufIdx++] = ((pcm shr 8) and 0xFF).toByte()
                if (bufIdx >= buffer.size) {
                    out.write(buffer, 0, bufIdx)
                    bufIdx = 0
                }
            }
            if (bufIdx > 0) {
                out.write(buffer, 0, bufIdx)
            }
        }
    }

    internal fun buildWavHeader(
        dataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
        byteRate: Int
    ): ByteArray {
        val totalSize = dataSize + 36
        val blockAlign = channels * (bitsPerSample / 8)
        return byteArrayOf(
            'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
            (totalSize and 0xFF).toByte(), ((totalSize shr 8) and 0xFF).toByte(),
            ((totalSize shr 16) and 0xFF).toByte(), ((totalSize shr 24) and 0xFF).toByte(),
            'W'.code.toByte(), 'A'.code.toByte(), 'V'.code.toByte(), 'E'.code.toByte(),
            'f'.code.toByte(), 'm'.code.toByte(), 't'.code.toByte(), ' '.code.toByte(),
            16, 0, 0, 0, // PCM chunk size
            1, 0,        // AudioFormat = 1 (PCM)
            channels.toByte(), 0,
            (sampleRate and 0xFF).toByte(), ((sampleRate shr 8) and 0xFF).toByte(),
            ((sampleRate shr 16) and 0xFF).toByte(), ((sampleRate shr 24) and 0xFF).toByte(),
            (byteRate and 0xFF).toByte(), ((byteRate shr 8) and 0xFF).toByte(),
            ((byteRate shr 16) and 0xFF).toByte(), ((byteRate shr 24) and 0xFF).toByte(),
            blockAlign.toByte(), 0,
            bitsPerSample.toByte(), 0,
            'd'.code.toByte(), 'a'.code.toByte(), 't'.code.toByte(), 'a'.code.toByte(),
            (dataSize and 0xFF).toByte(), ((dataSize shr 8) and 0xFF).toByte(),
            ((dataSize shr 16) and 0xFF).toByte(), ((dataSize shr 24) and 0xFF).toByte()
        )
    }
}
