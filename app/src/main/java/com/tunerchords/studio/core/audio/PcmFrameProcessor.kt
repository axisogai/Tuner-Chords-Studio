package com.tunerchords.studio.core.audio

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

data class ProcessedAudioFrame(
    val samples: FloatArray,
    val rms: Double,
    val rmsDbfs: Double,
    val clippedSampleRatio: Double
)

/**
 * Converts signed 16-bit mono PCM to normalized floats and removes DC offset.
 * No automatic gain is applied, so signal-level metrics remain meaningful.
 */
object PcmFrameProcessor {
    fun process(pcm: ShortArray): ProcessedAudioFrame {
        require(pcm.isNotEmpty()) { "PCM frame cannot be empty." }

        var mean = 0.0
        for (sample in pcm) {
            mean += sample.toDouble() / 32768.0
        }
        mean /= pcm.size

        val output = FloatArray(pcm.size)
        var squareSum = 0.0
        var clippedCount = 0

        for (index in pcm.indices) {
            val value = (pcm[index].toDouble() / 32768.0 - mean).toFloat()
            output[index] = value
            squareSum += value.toDouble() * value.toDouble()
            // Clipping is a property of the captured PCM, before DC removal.
            if (abs(pcm[index].toInt()) >= 32_735) clippedCount++
        }

        val rms = sqrt(squareSum / pcm.size)
        val dbfs = 20.0 * ln(max(rms, 1.0e-9)) / ln(10.0)

        return ProcessedAudioFrame(
            samples = output,
            rms = rms,
            rmsDbfs = dbfs,
            clippedSampleRatio = clippedCount.toDouble() / pcm.size
        )
    }
}
