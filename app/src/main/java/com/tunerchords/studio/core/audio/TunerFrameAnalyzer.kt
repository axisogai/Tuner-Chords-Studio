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

        // 48 kHz capture is reduced to 24 kHz before YIN. A pairwise averaging
        // low-pass step preserves guitar fundamentals while cutting the detector's
        // quadratic workload by roughly four times on mobile CPUs.
        val analysisSamples: FloatArray
        val analysisSampleRate: Int
        if (sampleRateHz > 24_000 && frame.samples.size >= 128) {
            val outputSize = frame.samples.size / 2
            analysisSamples = FloatArray(outputSize) { index ->
                (frame.samples[index * 2] + frame.samples[index * 2 + 1]) * 0.5f
            }
            analysisSampleRate = sampleRateHz / 2
        } else {
            analysisSamples = frame.samples
            analysisSampleRate = sampleRateHz
        }

        val estimate = detector.detect(analysisSamples, analysisSampleRate) ?: return null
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
