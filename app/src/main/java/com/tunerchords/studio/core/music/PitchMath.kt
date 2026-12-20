package com.tunerchords.studio.core.music

import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Stateless equal-temperament pitch calculations.
 *
 * Audio detection is deliberately kept separate: this class converts an already
 * estimated frequency into musical pitch information.
 */
object PitchMath {
    private val noteNames = listOf(
        "C", "C♯", "D", "D♯", "E", "F",
        "F♯", "G", "G♯", "A", "A♯", "B"
    )

    data class Pitch(
        val midiNote: Int,
        val noteName: String,
        val octave: Int,
        val targetFrequencyHz: Double,
        val cents: Double
    )

    fun frequencyForMidiNote(
        midiNote: Int,
        referenceA4Hz: Double = 440.0
    ): Double {
        require(referenceA4Hz.isFinite() && referenceA4Hz > 0.0) {
            "A4 reference frequency must be finite and positive."
        }
        return referenceA4Hz * 2.0.pow((midiNote - 69) / 12.0)
    }

    fun pitchForFrequency(
        frequencyHz: Double,
        referenceA4Hz: Double = 440.0
    ): Pitch {
        require(frequencyHz.isFinite() && frequencyHz > 0.0) {
            "Frequency must be finite and positive."
        }
        require(referenceA4Hz.isFinite() && referenceA4Hz > 0.0) {
            "A4 reference frequency must be finite and positive."
        }

        val fractionalMidi = 69.0 + 12.0 * ln(frequencyHz / referenceA4Hz) / ln(2.0)
        val midiNote = fractionalMidi.roundToInt()
        val targetHz = frequencyForMidiNote(midiNote, referenceA4Hz)
        val cents = 1200.0 * ln(frequencyHz / targetHz) / ln(2.0)

        return Pitch(
            midiNote = midiNote,
            noteName = noteNames[Math.floorMod(midiNote, 12)],
            octave = Math.floorDiv(midiNote, 12) - 1,
            targetFrequencyHz = targetHz,
            cents = cents
        )
    }
}
