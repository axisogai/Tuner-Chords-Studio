package com.tunerchords.studio.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PcmFrameProcessorTest {
    @Test
    fun removesDcOffsetFromConstantSignal() {
        val frame = PcmFrameProcessor.process(ShortArray(256) { 4096 })

        assertEquals(0.0, frame.rms, 0.000001)
        assertTrue(frame.rmsDbfs < -150.0)
    }

    @Test
    fun convertsPcmToNormalizedFloatSamples() {
        val frame = PcmFrameProcessor.process(shortArrayOf(-16384, 0, 16384))

        assertEquals(-0.5f, frame.samples[0], 0.0001f)
        assertEquals(0.0f, frame.samples[1], 0.0001f)
        assertEquals(0.5f, frame.samples[2], 0.0001f)
    }

    @Test
    fun detectsClippingEvenWhenDcOffsetWouldHideIt() {
        val frame = PcmFrameProcessor.process(
            shortArrayOf(32767, 16384, 16384, 16384)
        )

        assertEquals(0.25, frame.clippedSampleRatio, 0.000001)
    }

    @Test
    fun reportsClippedSamples() {
        val frame = PcmFrameProcessor.process(shortArrayOf(32767, -32768, 0, 0))

        assertTrue(frame.clippedSampleRatio > 0.0)
    }
}
