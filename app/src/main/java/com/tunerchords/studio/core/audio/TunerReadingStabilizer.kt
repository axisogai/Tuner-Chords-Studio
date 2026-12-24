package com.tunerchords.studio.core.audio

import com.tunerchords.studio.core.music.PitchMath
import kotlin.math.ln

/**
 * Reduces frame-to-frame tuner jitter without delaying the first valid reading.
 * A different note must appear in two consecutive frames before replacing the
 * displayed note; short detector dropouts are tolerated for one frame.
 */
internal class TunerReadingStabilizer(
    private val referenceA4Hz: Double = 440.0,
    private val smoothingWindowSize: Int = 3,
    private val confirmationFrames: Int = 2,
    private val toleratedMissedFrames: Int = 1
) {
    private var stableReading: TunerReading? = null
    private var stableMidiNote: Int? = null
    private var candidateKey: String? = null
    private var candidateCount = 0
    private var missedFrames = 0
    private val recentFrequencies = ArrayDeque<Double>()

    init {
        require(referenceA4Hz.isFinite() && referenceA4Hz > 0.0)
        require(smoothingWindowSize > 0)
        require(confirmationFrames > 0)
        require(toleratedMissedFrames >= 0)
    }

    fun accept(reading: TunerReading?): TunerReading? {
        if (reading == null) {
            missedFrames++
            candidateKey = null
            candidateCount = 0
            if (missedFrames > toleratedMissedFrames) reset()
            return stableReading
        }

        missedFrames = 0
        val key = "${reading.noteName}${reading.octave}"
        val currentKey = stableReading?.let { "${it.noteName}${it.octave}" }

        if (currentKey == null) {
            stableReading = reading
            stableMidiNote = PitchMath.pitchForFrequency(reading.frequencyHz, referenceA4Hz).midiNote
            rememberFrequency(reading.frequencyHz)
            return reading
        }

        if (key != currentKey) {
            if (candidateKey == key) candidateCount++ else {
                candidateKey = key
                candidateCount = 1
            }
            if (candidateCount < confirmationFrames) return stableReading
            stableReading = reading
            stableMidiNote = PitchMath.pitchForFrequency(reading.frequencyHz, referenceA4Hz).midiNote
            candidateKey = null
            candidateCount = 0
            recentFrequencies.clear()
            rememberFrequency(reading.frequencyHz)
            return reading
        }

        candidateKey = null
        candidateCount = 0
        rememberFrequency(reading.frequencyHz)
        val smoothedFrequency = median(recentFrequencies)
        val stableNote = stableReading
            ?: return reading.also {
                stableReading = it
                stableMidiNote = PitchMath.pitchForFrequency(it.frequencyHz, referenceA4Hz).midiNote
            }
        val midiNote = stableMidiNote
            ?: PitchMath.pitchForFrequency(stableNote.frequencyHz, referenceA4Hz).midiNote
        val targetFrequency = PitchMath.frequencyForMidiNote(midiNote, referenceA4Hz)
        val centsFromStableNote = 1200.0 * ln(smoothedFrequency / targetFrequency) / ln(2.0)
        return reading.copy(
            frequencyHz = smoothedFrequency,
            noteName = stableNote.noteName,
            octave = stableNote.octave,
            cents = centsFromStableNote
        ).also { stableReading = it }
    }

    fun reset() {
        stableReading = null
        stableMidiNote = null
        candidateKey = null
        candidateCount = 0
        missedFrames = 0
        recentFrequencies.clear()
    }

    private fun rememberFrequency(frequencyHz: Double) {
        recentFrequencies.addLast(frequencyHz)
        while (recentFrequencies.size > smoothingWindowSize) {
            recentFrequencies.removeFirst()
        }
    }

    private fun median(values: Collection<Double>): Double {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        } else {
            sorted[middle]
        }
    }
}
