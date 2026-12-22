package com.tunerchords.studio.core.audio

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * YIN-based fundamental frequency estimator for mono PCM frames normalized to [-1, 1].
 *
 * The detector returns an estimate only when the periodicity confidence is sufficient.
 * It does not choose a guitar string; instrument/tuning matching is a separate layer.
 */
class YinPitchDetector(
    private val minimumFrequencyHz: Double = 25.0,
    private val maximumFrequencyHz: Double = 1200.0,
    private val threshold: Double = 0.15,
    private val minimumConfidence: Double = 0.60
) {
    data class Estimate(
        val frequencyHz: Double,
        val confidence: Double
    )

    init {
        require(minimumFrequencyHz > 0.0)
        require(maximumFrequencyHz > minimumFrequencyHz)
        require(threshold in 0.0..1.0)
        require(minimumConfidence in 0.0..1.0)
    }

    fun detect(samples: FloatArray, sampleRateHz: Int): Estimate? {
        if (sampleRateHz <= 0 || samples.size < 64) return null
        if (samples.any { !it.isFinite() }) return null

        val minTau = max(2, floor(sampleRateHz / maximumFrequencyHz).toInt())
        val maxTau = min(
            samples.size / 2 - 1,
            floor(sampleRateHz / minimumFrequencyHz).toInt()
        )
        if (maxTau <= minTau + 1) return null

        val difference = DoubleArray(maxTau + 1)
        for (tau in 1..maxTau) {
            var sum = 0.0
            val limit = samples.size - tau
            for (index in 0 until limit) {
                val delta = samples[index].toDouble() - samples[index + tau].toDouble()
                sum += delta * delta
            }
            difference[tau] = sum
        }

        val normalized = DoubleArray(maxTau + 1)
        normalized[0] = 1.0
        var runningSum = 0.0
        for (tau in 1..maxTau) {
            runningSum += difference[tau]
            normalized[tau] = if (runningSum > 0.0) {
                difference[tau] * tau / runningSum
            } else {
                1.0
            }
        }

        var selectedTau = -1
        var tau = minTau
        while (tau <= maxTau) {
            if (normalized[tau] < threshold) {
                while (tau < maxTau && normalized[tau + 1] < normalized[tau]) {
                    tau++
                }
                selectedTau = tau
                break
            }
            tau++
        }

        if (selectedTau < 0) {
            var bestValue = Double.POSITIVE_INFINITY
            for (candidate in minTau..maxTau) {
                if (normalized[candidate] < bestValue) {
                    bestValue = normalized[candidate]
                    selectedTau = candidate
                }
            }
        }

        if (selectedTau <= 0) return null
        selectedTau = refineSubharmonicCandidate(normalized, selectedTau, maxTau)

        val confidence = (1.0 - normalized[selectedTau]).coerceIn(0.0, 1.0)
        if (confidence < minimumConfidence) return null

        val refinedTau = parabolicOffset(normalized, selectedTau)
        val period = selectedTau + refinedTau
        if (period <= 0.0) return null

        val frequency = sampleRateHz / period
        if (!frequency.isFinite() ||
            frequency < minimumFrequencyHz ||
            frequency > maximumFrequencyHz
        ) return null

        return Estimate(frequencyHz = frequency, confidence = confidence)
    }

    private fun refineSubharmonicCandidate(
        normalized: DoubleArray,
        initialTau: Int,
        maxTau: Int
    ): Int {
        var selectedTau = initialTau
        var selectedValue = normalized[initialTau]

        // Do not move an already strong periodicity minimum: pure tones can
        // also produce very low CMND values at integer multiples of a period.
        // This refinement is intended for ambiguous harmonic-dominated minima.
        if (selectedValue <= 0.01) return initialTau

        // A strong upper harmonic can create an earlier YIN minimum than the
        // fundamental. Check integer multiples for a substantially better
        // periodicity minimum before accepting that shorter period.
        for (multiple in 2..4) {
            val expectedTau = initialTau * multiple
            if (expectedTau > maxTau) break

            val searchStart = max(initialTau + 1, expectedTau - 2)
            val searchEnd = min(maxTau, expectedTau + 2)
            for (candidate in searchStart..searchEnd) {
                if (candidate <= 0) continue
                val value = normalized[candidate]
                if (value < selectedValue * 0.5) {
                    selectedTau = candidate
                    selectedValue = value
                }
            }
        }
        return selectedTau
    }

    private fun parabolicOffset(values: DoubleArray, index: Int): Double {
        if (index <= 0 || index >= values.lastIndex) return 0.0
        val left = values[index - 1]
        val center = values[index]
        val right = values[index + 1]
        val denominator = left - 2.0 * center + right
        if (denominator == 0.0) return 0.0
        return (0.5 * (left - right) / denominator).coerceIn(-1.0, 1.0)
    }
}
