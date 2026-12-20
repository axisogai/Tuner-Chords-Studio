package com.tunerchords.studio.core.audio

import com.tunerchords.studio.core.music.PitchMath

data class TunerReading(
    val frequencyHz: Double,
    val noteName: String,
    val octave: Int,
    val cents: Double,
    val confidence: Double,
    val signalLevelDbfs: Double,
    val clippedSampleRatio: Double
)

/**
 * Analyzes one mono PCM frame. This class is independent of Android audio capture,
 * which makes the signal-to-pitch pipeline deterministic and unit-testable.
 */
class TunerFrameAnalyzer(
    private val detector: YinPitchDetector = YinPitchDetector(),
    private val referenceA4Hz: Double = 440.0,
    private val minimumSignalLevelDbfs: Double = -60.0
) {
    init {
        require(referenceA4Hz.isFinite() && referenceA4Hz > 0.0)
    }

    fun analyze(pcm: ShortArray, sampleRateHz: Int): TunerReading? {
        if (sampleRateHz <= 0 || pcm.isEmpty()) return null

        val frame = PcmFrameProcessor.process(pcm)
        if (frame.rmsDbfs < minimumSignalLevelDbfs) return null

        val estimate = detector.detect(frame.samples, sampleRateHz) ?: return null
        val pitch = PitchMath.pitchForFrequency(estimate.frequencyHz, referenceA4Hz)

        return TunerReading(
            frequencyHz = estimate.frequencyHz,
            noteName = pitch.noteName,
            octave = pitch.octave,
            cents = pitch.cents,
            confidence = estimate.confidence,
            signalLevelDbfs = frame.rmsDbfs,
            clippedSampleRatio = frame.clippedSampleRatio
        )
    }
}
