package com.tunerchords.studio

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FavoriteDatabaseTest {
    @Test
    fun importsLegacyFavoritesOnFirstDatabaseCreation() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val legacy = JSONArray()
            .put(
                JSONObject()
                    .put("id", "chord:C:maj")
                    .put("type", "chord")
                    .put("title", "C")
                    .put("subtitle", "Guitarra")
                    .put("details", "Maior")
            )
            .put(
                JSONObject()
                    .put("id", "tuning:guitar:standard")
                    .put("type", "tuning")
                    .put("title", "Standard")
                    .put("subtitle", "Guitarra")
                    .put("details", "E2 · A2 · D3 · G3 · B3 · E4")
            )
            .put(
                JSONObject()
                    .put("id", "chord:C:maj")
                    .put("type", "chord")
                    .put("title", "C maior")
                    .put("subtitle", "Guitarra")
                    .put("details", "C · E · G")
            )
        context.getSharedPreferences("user_favorites", Context.MODE_PRIVATE)
            .edit().clear().putString("items", legacy.toString()).commit()

        val database = Room.inMemoryDatabaseBuilder(
            context,
            FavoriteDatabase::class.java
        )
            .addCallback(LegacyFavoritesMigration(context))
            .allowMainThreadQueries()
            .build()

        try {
            val favorites = database.favoriteDao().observeAll().first()

            assertEquals(2, favorites.size)
            assertEquals("C maior", favorites.first { it.id == "chord:C:maj" }.title)
            assertEquals("C · E · G", favorites.first { it.id == "chord:C:maj" }.details)
            assertEquals("Standard", favorites.first { it.id == "tuning:guitar:standard" }.title)
            assertEquals(
                legacy.toString(),
                context.getSharedPreferences("user_favorites", Context.MODE_PRIVATE)
                    .getString("items", null)
            )
        } finally {
            database.close()
            context.getSharedPreferences("user_favorites", Context.MODE_PRIVATE)
                .edit().clear().commit()
        }
    }

    @Test
    fun daoPersistsAndRemovesFavorites() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val database = Room.inMemoryDatabaseBuilder(
            context,
            FavoriteDatabase::class.java
        ).allowMainThreadQueries().build()

        try {
            val favorite = FavoriteEntity(
                id = "voicing:G:maj:open",
                type = FavoriteType.VOICING.storageKey,
                title = "G · posição 1",
                subtitle = "Guitarra · Standard",
                details = "320003",
                savedAt = 1L
            )

            database.favoriteDao().upsert(favorite)
            assertEquals(listOf(favorite), database.favoriteDao().observeAll().first())
            assertTrue(database.favoriteDao().contains(favorite.id))

            database.favoriteDao().delete(favorite.id)
            assertTrue(database.favoriteDao().observeAll().first().isEmpty())
            assertFalse(database.favoriteDao().contains(favorite.id))
        } finally {
            database.close()
        }
    }
}
