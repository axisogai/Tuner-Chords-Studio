package com.tunerchords.studio.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.TuningDefinition
import com.tunerchords.studio.core.music.ChordFingering
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Small PCM synthesizer for chord and string previews.
 *
 * The class owns at most one AudioTrack. Starting a new preview replaces the previous
 * one; stop()/close() release it immediately. Call these from the screen lifecycle.
 */
class ChordAudioPlayer(
    private val sampleRateHz: Int = DEFAULT_SAMPLE_RATE_HZ
) : AutoCloseable {
    private val lock = Any()

    @Volatile
    private var currentTrack: AudioTrack? = null

    init {
        require(sampleRateHz in 22_050..48_000)
    }

    fun playChord(
        instrument: InstrumentDefinition,
        tuning: TuningDefinition,
        fingering: ChordFingering,
        durationMs: Int = DEFAULT_DURATION_MS
    ): Boolean {
        val notes = ChordAudioEngine.notesForChord(instrument, tuning, fingering)
        return playFrequencies(notes.map { it.frequencyHz }, durationMs)
    }

    /** Plays all physical strings in one course, including both strings of a paired course. */
    fun playCourse(
        instrument: InstrumentDefinition,
        tuning: TuningDefinition,
        fingering: ChordFingering,
        courseIndex: Int,
        durationMs: Int = DEFAULT_DURATION_MS
    ): Boolean {
        val notes = ChordAudioEngine.notesForCourse(instrument, tuning, fingering, courseIndex)
        return playFrequencies(notes.map { it.frequencyHz }, durationMs)
    }

    fun playPhysicalString(
        instrument: InstrumentDefinition,
        tuning: TuningDefinition,
        physicalStringIndex: Int,
        fret: Int = 0,
        durationMs: Int = DEFAULT_DURATION_MS
    ): Boolean {
        val note = ChordAudioEngine.noteForPhysicalString(
            instrument = instrument,
            tuning = tuning,
            physicalStringIndex = physicalStringIndex,
            fret = fret
        )
        return playFrequencies(listOf(note.frequencyHz), durationMs)
    }

    fun playFrequencies(
        frequenciesHz: List<Double>,
        durationMs: Int = DEFAULT_DURATION_MS
    ): Boolean {
        if (frequenciesHz.isEmpty() || durationMs !in 100..6_000) return false
        if (frequenciesHz.any { !it.isFinite() || it !in 20.0..12_000.0 }) return false

        val pcm = synthesizePcm(frequenciesHz, durationMs)
        var newTrack: AudioTrack? = null

        return try {
            val createdTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRateHz)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * Short.SIZE_BYTES)
                .build()
            newTrack = createdTrack

            synchronized(lock) {
                releaseCurrentTrackLocked()
                currentTrack = createdTrack
                createdTrack.setPlaybackPositionUpdateListener(
                    object : AudioTrack.OnPlaybackPositionUpdateListener {
                        override fun onMarkerReached(callbackTrack: AudioTrack) {
                            synchronized(lock) {
                                if (currentTrack === callbackTrack) {
                                    currentTrack = null
                                    runCatching { callbackTrack.release() }
                                }
                            }
                        }

                        override fun onPeriodicNotification(callbackTrack: AudioTrack) = Unit
                    }
                )
                val written = createdTrack.write(
                    pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING
                )
                check(written == pcm.size) { "Could not write the complete audio buffer." }
                createdTrack.setNotificationMarkerPosition(pcm.size)
                createdTrack.play()
            }
            true
        } catch (_: Exception) {
            synchronized(lock) {
                if (currentTrack === newTrack) currentTrack = null
                runCatching { newTrack?.release() }
            }
            false
        }
    }

    fun stop() {
        synchronized(lock) {
            releaseCurrentTrackLocked()
        }
    }

    override fun close() = stop()

    private fun releaseCurrentTrackLocked() {
        val oldTrack = currentTrack
        currentTrack = null
        if (oldTrack != null) {
            runCatching {
                if (oldTrack.playState == AudioTrack.PLAYSTATE_PLAYING) oldTrack.stop()
            }
            runCatching { oldTrack.release() }
        }
    }

    private fun synthesizePcm(frequenciesHz: List<Double>, durationMs: Int): ShortArray {
        val frameCount = sampleRateHz * durationMs / 1_000
        val output = ShortArray(frameCount)
        val amplitude = 0.72 / sqrt(frequenciesHz.size.toDouble())
        val attackFrames = (sampleRateHz * 0.008).coerceAtLeast(1.0)

        for (frame in 0 until frameCount) {
            val timeSeconds = frame.toDouble() / sampleRateHz
            val attack = min(1.0, frame.toDouble() / attackFrames)
            val decay = exp(-1.25 * timeSeconds)
            var mixed = 0.0

            frequenciesHz.forEach { frequency ->
                val phase = 2.0 * PI * frequency * timeSeconds
                // A restrained second and third harmonic gives the preview a plucked tone.
                mixed += sin(phase) + 0.16 * sin(2.0 * phase) + 0.05 * sin(3.0 * phase)
            }

            val normalized = (mixed * amplitude * attack * decay).coerceIn(-1.0, 1.0)
            output[frame] = (normalized * Short.MAX_VALUE).roundToInt().toShort()
        }
        return output
    }

    companion object {
        const val DEFAULT_SAMPLE_RATE_HZ = 44_100
        const val DEFAULT_DURATION_MS = 1_800
    }
}
