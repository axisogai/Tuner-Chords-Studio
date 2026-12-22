package com.tunerchords.studio.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class TunerFrameAnalyzerTest {
    @Test
    fun mapsCapturedPcmFrameToMusicalNote() {
        val pcm = pcmSineWave(440.0)
        val reading = TunerFrameAnalyzer().analyze(pcm, SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals("A", reading!!.noteName)
        assertEquals(4, reading.octave)
        assertEquals(440.0, reading.frequencyHz, 0.5)
        assertEquals(0.0, reading.cents, 2.0)
    }

    @Test
    fun preservesLowGuitarEAfterMobileOptimizedDownsampling() {
        val reading = TunerFrameAnalyzer().analyze(pcmSineWave(82.4069), SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals(82.4069, reading!!.frequencyHz, 1.0)
        assertEquals("E", reading.noteName)
        assertEquals(2, reading.octave)
    }

    @Test
    fun tracksLowFSharpOfEightStringGuitarAfterDownsampling() {
        val reading = TunerFrameAnalyzer().analyze(pcmSineWave(46.2493), SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals(46.2493, reading!!.frequencyHz, 1.5)
        assertEquals(1, reading.octave)
    }

    @Test
    fun tracksLowEOfExtendedRangeGuitarAfterDownsampling() {
        val reading = TunerFrameAnalyzer().analyze(pcmSineWave(41.2034), SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals(41.2034, reading!!.frequencyHz, 1.5)
        assertEquals("E", reading.noteName)
        assertEquals(1, reading.octave)
    }

    @Test
    fun tracksLowBOfFiveStringBassAfterDownsampling() {
        val reading = TunerFrameAnalyzer().analyze(pcmSineWave(30.8677), SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals(30.8677, reading!!.frequencyHz, 2.0)
        assertEquals("B", reading.noteName)
        assertEquals(0, reading.octave)
    }

    @Test
    fun appliesCustomA4ReferenceFrequency() {
        val reading = TunerFrameAnalyzer(referenceA4Hz = 432.0)
            .analyze(pcmSineWave(432.0), SAMPLE_RATE)

        assertNotNull(reading)
        assertEquals("A", reading!!.noteName)
        assertEquals(4, reading.octave)
        assertEquals(0.0, reading.cents, 2.0)
    }

    @Test
    fun silenceDoesNotProducePitchReading() {
        assertNull(TunerFrameAnalyzer().analyze(ShortArray(FRAME_SIZE), SAMPLE_RATE))
    }


    @Test
    fun detectsFundamentalWhenSecondAndThirdHarmonicsAreStronger() {
        val reading = TunerFrameAnalyzer().analyze(
            pcmHarmonicRichSignal(fundamentalHz = 110.0),
            SAMPLE_RATE
        )

        assertNotNull(reading)
        assertEquals("A", reading!!.noteName)
        assertEquals(2, reading.octave)
        assertEquals(110.0, reading.frequencyHz, 1.0)
    }

    @Test
    fun tracksFundamentalWithDeterministicBackgroundNoise() {
        val reading = TunerFrameAnalyzer().analyze(
            pcmHarmonicRichSignal(
                fundamentalHz = 82.4069,
                fundamentalAmplitude = 0.18,
                secondHarmonicAmplitude = 0.42,
                thirdHarmonicAmplitude = 0.20,
                noiseAmplitude = 0.035
            ),
            SAMPLE_RATE
        )

        assertNotNull(reading)
        assertEquals("E", reading!!.noteName)
        assertEquals(2, reading.octave)
        assertEquals(82.4069, reading.frequencyHz, 1.5)
    }


    @Test
    fun randomBackgroundNoiseDoesNotProduceFalsePitch() {
        val random = java.util.Random(9876L)
        val noise = ShortArray(FRAME_SIZE) {
            (random.nextDouble() * 2.0 * 0.025 * Short.MAX_VALUE).toInt()
                .minus((0.025 * Short.MAX_VALUE).toInt())
                .toShort()
        }

        assertNull(TunerFrameAnalyzer().analyze(noise, SAMPLE_RATE))
    }

    @Test
    fun isolatedTransientDoesNotProduceFalsePitch() {
        val transient = ShortArray(FRAME_SIZE)
        transient[FRAME_SIZE / 3] = (0.9 * Short.MAX_VALUE).toInt().toShort()

        assertNull(TunerFrameAnalyzer().analyze(transient, SAMPLE_RATE))
    }

    @Test
    fun detectsNoteWithGraduallyIncreasingAttack() {
        val reading = TunerFrameAnalyzer().analyze(
            pcmSineWaveWithGrowingAttack(frequencyHz = 110.0),
            SAMPLE_RATE
        )

        assertNotNull(reading)
        assertEquals("A", reading!!.noteName)
        assertEquals(2, reading.octave)
        assertEquals(110.0, reading.frequencyHz, 1.5)
    }

    @Test
    fun detectsNoteWithNaturalPluckedStringDecay() {
        val reading = TunerFrameAnalyzer().analyze(
            pcmSineWaveWithNaturalDecay(frequencyHz = 110.0),
            SAMPLE_RATE
        )

        assertNotNull(reading)
        assertEquals("A", reading!!.noteName)
        assertEquals(2, reading.octave)
        assertEquals(110.0, reading.frequencyHz, 1.5)
    }
    @Test
    fun tracksNoteWithSmallNaturalPitchModulation() {
        val reading = TunerFrameAnalyzer().analyze(
            pcmSineWaveWithGentleVibrato(frequencyHz = 110.0),
            SAMPLE_RATE
        )

        assertNotNull(reading)
        assertEquals("A", reading!!.noteName)
        assertEquals(2, reading.octave)
        assertEquals(110.0, reading.frequencyHz, 2.0)
    }

    @Test
    fun tracksPluckedStringWithHarmonicsVibratoDecayAndNoise() {
        val reading = TunerFrameAnalyzer().analyze(
            pcmRealisticPluckedString(frequencyHz = 110.0),
            SAMPLE_RATE
        )

        assertNotNull(reading)
        assertEquals("A", reading!!.noteName)
        assertEquals(2, reading.octave)
        assertEquals(110.0, reading.frequencyHz, 2.0)
    }

    @Test
    fun keepsRealisticPluckedStringReadingStableAcrossConsecutiveFrames() {
        val analyzer = TunerFrameAnalyzer()
        val stabilizer = TunerReadingStabilizer()
        var result: TunerReading? = null

        repeat(4) { frameIndex ->
            val frame = pcmRealisticPluckedString(
                frequencyHz = 110.0,
                frameIndex = frameIndex
            )
            val reading = analyzer.analyze(frame, SAMPLE_RATE)
            assertNotNull("Frame $frameIndex should contain a detectable pitch", reading)
            result = stabilizer.accept(reading)
        }

        assertNotNull(result)
        assertEquals("A", result!!.noteName)
        assertEquals(2, result!!.octave)
        assertEquals(110.0, result!!.frequencyHz, 2.0)
    }
    private fun pcmSineWave(frequencyHz: Double): ShortArray =
        ShortArray(FRAME_SIZE) { index ->
            val sample = 0.6 * sin(2.0 * PI * frequencyHz * index / SAMPLE_RATE)
            (sample * Short.MAX_VALUE).toInt().toShort()
        }

    private fun pcmSineWaveWithNaturalDecay(frequencyHz: Double): ShortArray =
        ShortArray(FRAME_SIZE) { index ->
            val time = index.toDouble() / SAMPLE_RATE
            val fundamental = 0.58 * kotlin.math.exp(-7.0 * time) *
                sin(2.0 * PI * frequencyHz * time)
            val secondHarmonic = 0.22 * kotlin.math.exp(-17.0 * time) *
                sin(2.0 * PI * frequencyHz * 2.0 * time)
            val thirdHarmonic = 0.07 * kotlin.math.exp(-28.0 * time) *
                sin(2.0 * PI * frequencyHz * 3.0 * time)
            ((fundamental + secondHarmonic + thirdHarmonic) * Short.MAX_VALUE)
                .toInt().toShort()
        }
    private fun pcmSineWaveWithGentleVibrato(frequencyHz: Double): ShortArray {
        var phase = 0.0
        return ShortArray(FRAME_SIZE) { index ->
            val time = index.toDouble() / SAMPLE_RATE
            val instantaneousFrequency = frequencyHz +
                0.65 * sin(2.0 * PI * 5.0 * time)
            val sample = 0.58 * sin(phase)
            phase += 2.0 * PI * instantaneousFrequency / SAMPLE_RATE
            (sample * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun pcmRealisticPluckedString(
        frequencyHz: Double,
        frameIndex: Int = 0
    ): ShortArray {
        val random = java.util.Random(2468L + frameIndex)
        return ShortArray(FRAME_SIZE) { index ->
            val time = (frameIndex * FRAME_SIZE + index).toDouble() / SAMPLE_RATE
            val vibratoPhase = 2.0 * PI * 4.5 * time
            val phase = 2.0 * PI * frequencyHz * time -
                (0.45 / 4.5) * kotlin.math.cos(vibratoPhase)
            val fundamental = 0.48 * kotlin.math.exp(-5.5 * time) * sin(phase)
            val secondHarmonic = 0.28 * kotlin.math.exp(-15.0 * time) * sin(2.0 * phase)
            val thirdHarmonic = 0.12 * kotlin.math.exp(-25.0 * time) * sin(3.0 * phase)
            val noise = 0.012 * (random.nextDouble() * 2.0 - 1.0)
            val sample = fundamental + secondHarmonic + thirdHarmonic + noise
            (sample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
    }
    private fun pcmSineWaveWithGrowingAttack(frequencyHz: Double): ShortArray =
        ShortArray(FRAME_SIZE) { index ->
            val attackProgress = index.toDouble() / (FRAME_SIZE - 1)
            val amplitude = 0.03 + 0.57 * attackProgress
            val sample = amplitude * sin(2.0 * PI * frequencyHz * index / SAMPLE_RATE)
            (sample * Short.MAX_VALUE).toInt().toShort()
        }


    private fun pcmHarmonicRichSignal(
        fundamentalHz: Double,
        fundamentalAmplitude: Double = 0.12,
        secondHarmonicAmplitude: Double = 0.48,
        thirdHarmonicAmplitude: Double = 0.22,
        noiseAmplitude: Double = 0.025
    ): ShortArray {
        val random = java.util.Random(1234L)
        return ShortArray(FRAME_SIZE) { index ->
            val time = index.toDouble() / SAMPLE_RATE
            val signal =
                fundamentalAmplitude * sin(2.0 * PI * fundamentalHz * time) +
                secondHarmonicAmplitude * sin(2.0 * PI * fundamentalHz * 2.0 * time) +
                thirdHarmonicAmplitude * sin(2.0 * PI * fundamentalHz * 3.0 * time) +
                noiseAmplitude * (random.nextDouble() * 2.0 - 1.0)
            (signal.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private companion object {
        const val SAMPLE_RATE = 48_000
        const val FRAME_SIZE = 4096
    }
}
