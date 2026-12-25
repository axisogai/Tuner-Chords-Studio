package com.tunerchords.studio.core.audio

import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.StringPitch
import com.tunerchords.studio.core.instruments.TuningDefinition
import com.tunerchords.studio.core.music.ChordFingering
import com.tunerchords.studio.core.music.PitchMath

/**
 * Converts the app's physical-string/course model into playable equal-tempered notes.
 *
 * Indices are zero-based and follow the instrument's course order and each course's
 * physical-string order. Paired strings are kept separate so octave/unison courses
 * can be auditioned accurately.
 */
object ChordAudioEngine {
    data class AudioNote(
        val physicalStringIndex: Int,
        val courseIndex: Int,
        val fret: Int,
        val midiNote: Int,
        val frequencyHz: Double
    )

    private val pitchClasses = mapOf(
        "C" to 0, "C♯" to 1, "D" to 2, "D♯" to 3, "E" to 4, "F" to 5,
        "F♯" to 6, "G" to 7, "G♯" to 8, "A" to 9, "A♯" to 10, "B" to 11
    )

    fun notesForChord(
        instrument: InstrumentDefinition,
        tuning: TuningDefinition,
        fingering: ChordFingering
    ): List<AudioNote> {
        require(tuning.validateFor(instrument).isEmpty()) {
            tuning.validateFor(instrument).joinToString(" ")
        }
        val orderedCourses = instrument.courses.sortedBy { it.order }
        require(fingering.courses.size == orderedCourses.size) {
            "Fingering course count does not match the selected instrument."
        }

        val notes = mutableListOf<AudioNote>()
        var physicalIndex = 0
        orderedCourses.forEachIndexed { courseIndex, course ->
            val fret = fingering.courses[courseIndex].fret
            val strings = course.strings.sortedBy { it.orderInCourse }
            strings.forEach {
                val pitch = tuning.physicalStringPitches[physicalIndex]
                if (fret != null) {
                    notes += toAudioNote(
                        pitch = pitch,
                        fret = fret,
                        physicalStringIndex = physicalIndex,
                        courseIndex = courseIndex,
                        referenceA4Hz = tuning.referenceFrequencyHz
                    )
                }
                physicalIndex++
            }
        }
        return notes
    }

    fun notesForCourse(
        instrument: InstrumentDefinition,
        tuning: TuningDefinition,
        fingering: ChordFingering,
        courseIndex: Int
    ): List<AudioNote> {
        require(courseIndex in instrument.courses.indices) { "Course index is out of range." }
        return notesForChord(instrument, tuning, fingering)
            .filter { it.courseIndex == courseIndex }
    }

    fun noteForPhysicalString(
        instrument: InstrumentDefinition,
        tuning: TuningDefinition,
        physicalStringIndex: Int,
        fret: Int = 0
    ): AudioNote {
        require(tuning.validateFor(instrument).isEmpty()) {
            tuning.validateFor(instrument).joinToString(" ")
        }
        require(fret >= 0) { "Fret must be zero or greater." }
        require(physicalStringIndex in tuning.physicalStringPitches.indices) {
            "Physical-string index is out of range."
        }

        var offset = 0
        val orderedCourses = instrument.courses.sortedBy { it.order }
        orderedCourses.forEachIndexed { courseIndex, course ->
            val count = course.strings.size
            if (physicalStringIndex in offset until offset + count) {
                return toAudioNote(
                    pitch = tuning.physicalStringPitches[physicalStringIndex],
                    fret = fret,
                    physicalStringIndex = physicalStringIndex,
                    courseIndex = courseIndex,
                    referenceA4Hz = tuning.referenceFrequencyHz
                )
            }
            offset += count
        }
        error("Physical string is not mapped to an instrument course.")
    }

    private fun toAudioNote(
        pitch: StringPitch,
        fret: Int,
        physicalStringIndex: Int,
        courseIndex: Int,
        referenceA4Hz: Double
    ): AudioNote {
        val pitchClass = pitchClasses[pitch.noteName]
            ?: error("Unsupported pitch name: ${pitch.noteName}")
        val midiNote = (pitch.octave + 1) * 12 + pitchClass + fret
        return AudioNote(
            physicalStringIndex = physicalStringIndex,
            courseIndex = courseIndex,
            fret = fret,
            midiNote = midiNote,
            frequencyHz = PitchMath.frequencyForMidiNote(midiNote, referenceA4Hz)
        )
    }
}
