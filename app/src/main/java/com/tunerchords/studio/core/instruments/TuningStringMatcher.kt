package com.tunerchords.studio.core.instruments

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/** Identifies the closest open string in the selected tuning. */
data class TuningStringMatch(
    val physicalStringNumber: Int,
    val noteName: String,
    val octave: Int,
    val targetFrequencyHz: Double,
    val centsFromOpenString: Double,
    /** Physical strings with the same open pitch; frequency alone cannot distinguish them. */
    val equivalentPhysicalStringNumbers: List<Int> = listOf(physicalStringNumber)
)

object TuningStringMatcher {
    private val noteIndices = mapOf(
        "C" to 0, "C♯" to 1, "D" to 2, "D♯" to 3, "E" to 4, "F" to 5,
        "F♯" to 6, "G" to 7, "G♯" to 8, "A" to 9, "A♯" to 10, "B" to 11
    )

    fun match(
        frequencyHz: Double,
        tuning: TuningDefinition,
        referenceA4Hz: Double = 440.0,
        maximumDistanceCents: Double = 50.0,
        physicalStringNumber: Int? = null
    ): TuningStringMatch? {
        if (!frequencyHz.isFinite() || frequencyHz <= 0.0) return null
        require(referenceA4Hz.isFinite() && referenceA4Hz > 0.0)
        require(maximumDistanceCents >= 0.0)
        if (physicalStringNumber != null && physicalStringNumber !in 1..tuning.physicalStringPitches.size) {
            return null
        }

        val matches = tuning.physicalStringPitches.mapIndexedNotNull { index, pitch ->
            val currentStringNumber = tuning.physicalStringPitches.size - index
            if (physicalStringNumber != null && currentStringNumber != physicalStringNumber) {
                return@mapIndexedNotNull null
            }
            val noteIndex = noteIndices[pitch.noteName] ?: return@mapIndexedNotNull null
            val midi = (pitch.octave + 1) * 12 + noteIndex
            val targetHz = referenceA4Hz * 2.0.pow((midi - 69) / 12.0)
            val cents = 1200.0 * ln(frequencyHz / targetHz) / ln(2.0)
            if (abs(cents) > maximumDistanceCents) return@mapIndexedNotNull null
            TuningStringMatch(
                physicalStringNumber = currentStringNumber,
                noteName = pitch.noteName,
                octave = pitch.octave,
                targetFrequencyHz = targetHz,
                centsFromOpenString = cents
            )
        }
        val best = matches.minByOrNull { abs(it.centsFromOpenString) } ?: return null
        val equivalentNumbers = tuning.physicalStringPitches.mapIndexedNotNull { index, pitch ->
            val number = tuning.physicalStringPitches.size - index
            if (physicalStringNumber != null && number != physicalStringNumber) return@mapIndexedNotNull null
            val noteIndex = noteIndices[pitch.noteName] ?: return@mapIndexedNotNull null
            val midi = (pitch.octave + 1) * 12 + noteIndex
            val targetHz = referenceA4Hz * 2.0.pow((midi - 69) / 12.0)
            if (kotlin.math.abs(1200.0 * ln(targetHz / best.targetFrequencyHz) / ln(2.0)) < 0.01) number else null
        }
        return best.copy(equivalentPhysicalStringNumbers = equivalentNumbers)
    }
}
