package com.tunerchords.studio.core.instruments

enum class HeadstockSide {
    LEFT,
    RIGHT,
    CENTER
}

enum class PegOrientation {
    INWARD,
    OUTWARD,
    UP,
    DOWN
}

data class PegPlacement(
    val physicalStringId: String,
    val normalizedX: Float,
    val normalizedY: Float,
    val side: HeadstockSide,
    val orientation: PegOrientation
) {
    init {
        require(physicalStringId.isNotBlank())
        require(normalizedX in 0f..1f)
        require(normalizedY in 0f..1f)
    }
}

data class HeadstockLayout(
    val id: String,
    val instrumentId: String,
    val displayName: String,
    val pegs: List<PegPlacement>
) {
    init {
        require(id.isNotBlank())
        require(instrumentId.isNotBlank())
        require(displayName.isNotBlank())
        require(pegs.isNotEmpty())
        require(pegs.map { it.physicalStringId }.distinct().size == pegs.size) {
            "Each physical string must have exactly one tuning peg."
        }
    }

    fun validateFor(instrument: InstrumentDefinition): List<String> {
        if (instrument.id != instrumentId) {
            return listOf("Headstock instrument does not match the selected instrument.")
        }

        val expected = instrument.courses.flatMap { course -> course.strings }
            .map { it.id }
            .toSet()
        val actual = pegs.map { it.physicalStringId }.toSet()

        return buildList {
            val missing = expected - actual
            val unknown = actual - expected
            if (missing.isNotEmpty()) add("Missing pegs for: ${missing.sorted().joinToString()}")
            if (unknown.isNotEmpty()) add("Unknown string references: ${unknown.sorted().joinToString()}")
        }
    }

    val isSymmetric: Boolean
        get() {
            val left = pegs.count { it.side == HeadstockSide.LEFT }
            val right = pegs.count { it.side == HeadstockSide.RIGHT }
            return left == right && pegs.none { it.side == HeadstockSide.CENTER }
        }
}
