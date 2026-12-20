package com.tunerchords.studio.core.instruments

enum class InstrumentFamily {
    GUITAR,
    UKULELE,
    VIOLA_CAIPIRA
}

enum class StringRelation {
    SINGLE,
    UNISON,
    OCTAVE,
    CUSTOM
}

data class StringPitch(
    val noteName: String,
    val octave: Int
) {
    init {
        require(noteName in setOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B"))
    }
}

data class PhysicalStringDefinition(
    val id: String,
    val orderInCourse: Int,
    val pitch: StringPitch?
) {
    init {
        require(id.isNotBlank())
        require(orderInCourse >= 0)
    }
}

data class StringCourseDefinition(
    val id: String,
    val order: Int,
    val relation: StringRelation,
    val strings: List<PhysicalStringDefinition>
) {
    init {
        require(id.isNotBlank())
        require(order >= 0)
        require(strings.isNotEmpty())
        require(strings.map { it.id }.distinct().size == strings.size)
        require(strings.map { it.orderInCourse }.distinct().size == strings.size)
        require(
            when (relation) {
                StringRelation.SINGLE -> strings.size == 1
                StringRelation.UNISON, StringRelation.OCTAVE -> strings.size == 2
                StringRelation.CUSTOM -> strings.size >= 1
            }
        )
    }
}

data class InstrumentDefinition(
    val id: String,
    val displayName: String,
    val family: InstrumentFamily,
    val courses: List<StringCourseDefinition>
) {
    init {
        require(id.isNotBlank())
        require(displayName.isNotBlank())
        require(courses.isNotEmpty())
        require(courses.map { it.id }.distinct().size == courses.size)
        require(courses.map { it.order }.distinct().size == courses.size)
    }

    val physicalStringCount: Int
        get() = courses.sumOf { it.strings.size }
}

object InstrumentCatalog {
    private fun singleCourse(order: Int, note: String, octave: Int) =
        StringCourseDefinition(
            id = "course-$order",
            order = order,
            relation = StringRelation.SINGLE,
            strings = listOf(
                PhysicalStringDefinition(
                    id = "string-$order",
                    orderInCourse = 0,
                    pitch = StringPitch(note, octave)
                )
            )
        )

    private fun pairedCourse(
        order: Int,
        low: StringPitch,
        high: StringPitch,
        relation: StringRelation
    ) = StringCourseDefinition(
        id = "course-$order",
        order = order,
        relation = relation,
        strings = listOf(
            PhysicalStringDefinition("string-$order-a", 0, low),
            PhysicalStringDefinition("string-$order-b", 1, high)
        )
    )

    val guitar6 = InstrumentDefinition(
        id = "guitar-6",
        displayName = "Guitarra de 6 cordas",
        family = InstrumentFamily.GUITAR,
        courses = listOf(
            singleCourse(0, "E", 2),
            singleCourse(1, "A", 2),
            singleCourse(2, "D", 3),
            singleCourse(3, "G", 3),
            singleCourse(4, "B", 3),
            singleCourse(5, "E", 4)
        )
    )

    val guitar7 = InstrumentDefinition(
        id = "guitar-7",
        displayName = "Guitarra de 7 cordas",
        family = InstrumentFamily.GUITAR,
        courses = listOf(
            singleCourse(0, "B", 1),
            singleCourse(1, "E", 2),
            singleCourse(2, "A", 2),
            singleCourse(3, "D", 3),
            singleCourse(4, "G", 3),
            singleCourse(5, "B", 3),
            singleCourse(6, "E", 4)
        )
    )

    val guitar8 = InstrumentDefinition(
        id = "guitar-8",
        displayName = "Guitarra de 8 cordas",
        family = InstrumentFamily.GUITAR,
        courses = listOf(
            singleCourse(0, "F♯", 1),
            singleCourse(1, "B", 1),
            singleCourse(2, "E", 2),
            singleCourse(3, "A", 2),
            singleCourse(4, "D", 3),
            singleCourse(5, "G", 3),
            singleCourse(6, "B", 3),
            singleCourse(7, "E", 4)
        )
    )

    val guitar12 = InstrumentDefinition(
        id = "guitar-12",
        displayName = "Violão de 12 cordas",
        family = InstrumentFamily.GUITAR,
        courses = listOf(
            pairedCourse(0, StringPitch("E", 2), StringPitch("E", 3), StringRelation.OCTAVE),
            pairedCourse(1, StringPitch("A", 2), StringPitch("A", 3), StringRelation.OCTAVE),
            pairedCourse(2, StringPitch("D", 3), StringPitch("D", 4), StringRelation.OCTAVE),
            pairedCourse(3, StringPitch("G", 3), StringPitch("G", 4), StringRelation.OCTAVE),
            pairedCourse(4, StringPitch("B", 3), StringPitch("B", 3), StringRelation.UNISON),
            pairedCourse(5, StringPitch("E", 4), StringPitch("E", 4), StringRelation.UNISON)
        )
    )

    val ukulele = InstrumentDefinition(
        id = "ukulele-4",
        displayName = "Ukulele",
        family = InstrumentFamily.UKULELE,
        courses = listOf(
            singleCourse(0, "G", 4),
            singleCourse(1, "C", 4),
            singleCourse(2, "E", 4),
            singleCourse(3, "A", 4)
        )
    )

    /** Template only: tuning is intentionally unset until the user chooses a viola tuning. */
    val violaCaipira = InstrumentDefinition(
        id = "viola-caipira-10",
        displayName = "Viola caipira",
        family = InstrumentFamily.VIOLA_CAIPIRA,
        courses = (0..4).map { order ->
            StringCourseDefinition(
                id = "course-$order",
                order = order,
                relation = StringRelation.CUSTOM,
                strings = listOf(
                    PhysicalStringDefinition("string-$order-a", 0, null),
                    PhysicalStringDefinition("string-$order-b", 1, null)
                )
            )
        }
    )

    val all = listOf(guitar6, guitar7, guitar8, guitar12, ukulele, violaCaipira)
}
