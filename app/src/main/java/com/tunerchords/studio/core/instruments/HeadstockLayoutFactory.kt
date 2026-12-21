package com.tunerchords.studio.core.instruments

enum class HeadstockPreset(
    val id: String,
    val displayName: String,
    val leftCount: Int,
    val rightCount: Int,
    val inline: Boolean = false
) {
    INLINE_4("inline-4", "4 em linha", 0, 0, inline = true),
    INLINE_6("inline-6", "6 em linha", 0, 0, inline = true),
    THREE_BY_THREE("3x3", "3 + 3", 3, 3),
    FOUR_BY_TWO("4x2", "4 + 2", 4, 2),
    FOUR_BY_THREE("4x3", "4 + 3", 4, 3),
    FOUR_BY_FOUR("4x4", "4 + 4", 4, 4),
    SIX_BY_SIX("6x6", "6 + 6", 6, 6),
    FIVE_BY_FIVE("5x5", "5 + 5", 5, 5)
}

object HeadstockLayoutFactory {
    fun supportedPresets(instrument: InstrumentDefinition): List<HeadstockPreset> =
        HeadstockPreset.entries.filter { preset ->
            val total = if (preset.inline) {
                when (preset) {
                    HeadstockPreset.INLINE_4 -> 4
                    HeadstockPreset.INLINE_6 -> 6
                    else -> 0
                }
            } else {
                preset.leftCount + preset.rightCount
            }
            total == instrument.physicalStringCount
        }

    fun create(
        instrument: InstrumentDefinition,
        preset: HeadstockPreset
    ): HeadstockLayout {
        val count = instrument.physicalStringCount
        val expectedCount = when (preset) {
            HeadstockPreset.INLINE_4 -> 4
            HeadstockPreset.INLINE_6 -> 6
            else -> preset.leftCount + preset.rightCount
        }
        require(count == expectedCount) {
            "Preset ${preset.displayName} expects $expectedCount pegs, but ${instrument.displayName} has $count physical strings."
        }

        val physicalStrings = instrument.courses
            .sortedBy { it.order }
            .flatMap { course -> course.strings.sortedBy { it.orderInCourse } }

        val pegs = physicalStrings.mapIndexed { index, string ->
            val side = when {
                preset.inline -> HeadstockSide.CENTER
                index < preset.leftCount -> HeadstockSide.LEFT
                else -> HeadstockSide.RIGHT
            }
            val indexOnSide = when {
                preset.inline -> index
                side == HeadstockSide.LEFT -> index
                else -> index - preset.leftCount
            }
            val countOnSide = when {
                preset.inline -> count
                side == HeadstockSide.LEFT -> preset.leftCount
                else -> preset.rightCount
            }
            val normalizedY = if (countOnSide == 1) 0.5f
                else 0.12f + (0.76f * indexOnSide / (countOnSide - 1))

            PegPlacement(
                physicalStringId = string.id,
                normalizedX = when (side) {
                    HeadstockSide.LEFT -> 0.2f
                    HeadstockSide.RIGHT -> 0.8f
                    HeadstockSide.CENTER -> 0.5f
                },
                normalizedY = normalizedY,
                side = side,
                orientation = if (side == HeadstockSide.RIGHT) {
                    PegOrientation.INWARD
                } else {
                    PegOrientation.OUTWARD
                }
            )
        }

        return HeadstockLayout(
            id = "${instrument.id}-${preset.id}",
            instrumentId = instrument.id,
            displayName = preset.displayName,
            pegs = pegs
        )
    }
}
