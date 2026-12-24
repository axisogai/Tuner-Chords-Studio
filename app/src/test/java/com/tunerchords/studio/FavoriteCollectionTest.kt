package com.tunerchords.studio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteCollectionTest {
    private fun favorite(
        id: String,
        title: String = id,
        details: String = ""
    ) = UserFavorite(
        id = id,
        type = FavoriteType.CHORD,
        title = title,
        subtitle = "Guitarra",
        details = details
    )

    @Test
    fun addAppendsNewFavoriteWithoutChangingExistingItems() {
        val first = favorite("chord:C:maj")
        val second = favorite("chord:D:maj")

        val result = FavoriteCollection.add(listOf(first), second)

        assertEquals(listOf(first, second), result)
    }

    @Test
    fun addWithExistingIdReplacesItemWithoutCreatingDuplicate() {
        val first = favorite("chord:C:maj", title = "C")
        val second = favorite("chord:D:maj")
        val replacement = favorite("chord:C:maj", title = "C maior", details = "C E G")

        val result = FavoriteCollection.add(listOf(first, second), replacement)

        assertEquals(listOf(replacement, second), result)
        assertEquals(1, result.count { it.id == "chord:C:maj" })
    }

    @Test
    fun removeDeletesOnlyMatchingFavorite() {
        val first = favorite("chord:C:maj")
        val second = favorite("chord:D:maj")

        val result = FavoriteCollection.remove(listOf(first, second), first.id)

        assertEquals(listOf(second), result)
    }

    @Test
    fun removeUnknownIdLeavesCollectionUnchanged() {
        val items = listOf(favorite("chord:C:maj"))

        assertEquals(items, FavoriteCollection.remove(items, "missing"))
    }

    @Test
    fun containsChecksStableId() {
        val items = listOf(favorite("tuning:guitar:standard"))

        assertTrue(FavoriteCollection.contains(items, "tuning:guitar:standard"))
        assertFalse(FavoriteCollection.contains(items, "tuning:guitar:drop-d"))
    }
}
