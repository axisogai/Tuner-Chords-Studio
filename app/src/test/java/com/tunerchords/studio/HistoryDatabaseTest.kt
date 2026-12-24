package com.tunerchords.studio

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HistoryDatabaseTest {
    @Test
    fun historyDaoOrdersFiltersAndDeletesRecords() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val database = Room.inMemoryDatabaseBuilder(context, FavoriteDatabase::class.java)
            .addMigrations(MIGRATION_1_2).allowMainThreadQueries().build()
        try {
            val dao = database.historyDao()
            val older = HistoryEntity("a", "chord", "C", "Guitarra", "x02210", 100L)
            val newer = HistoryEntity("b", "tuning", "E2", "Guitarra", "82.4 Hz", 200L)
            dao.upsert(older)
            dao.upsert(newer)
            assertEquals(listOf(newer, older), dao.observeAll().first())
            assertEquals(listOf(older), dao.observeByType("chord").first())
            dao.delete("a")
            assertEquals(listOf(newer), dao.observeAll().first())
            dao.deleteAll()
            assertTrue(dao.observeAll().first().isEmpty())
        } finally { database.close() }
    }

    @Test
    fun retentionKeepsNewestItemsAndRemovesExpiredEntries() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val database = Room.inMemoryDatabaseBuilder(context, FavoriteDatabase::class.java)
            .addMigrations(MIGRATION_1_2).allowMainThreadQueries().build()
        try {
            val dao = database.historyDao()
            dao.upsert(HistoryEntity("old", "chord", "Old", "", "", 1L))
            dao.upsert(HistoryEntity("new-1", "chord", "New 1", "", "", 300L))
            dao.upsert(HistoryEntity("new-2", "chord", "New 2", "", "", 200L))
            dao.deleteOlderThan(100L)
            dao.keepNewest(1)
            assertEquals(listOf("new-1"), dao.observeAll().first().map { it.id })
            assertEquals(1, dao.count())
        } finally { database.close() }
    }

    @Test
    fun migrationAddsHistoryWithoutDeletingExistingFavorites() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "history-migration-test.db"
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        val legacy = SQLiteDatabase.openOrCreateDatabase(file, null)
        legacy.execSQL("CREATE TABLE favorites (id TEXT NOT NULL PRIMARY KEY, type TEXT NOT NULL, title TEXT NOT NULL, subtitle TEXT NOT NULL, details TEXT NOT NULL, savedAt INTEGER NOT NULL)")
        legacy.execSQL("INSERT INTO favorites VALUES ('keep-me', 'chord', 'C', 'Guitarra', 'Maior', 1)")
        legacy.version = 1
        legacy.close()
        val database = Room.databaseBuilder(context, FavoriteDatabase::class.java, name)
            .addMigrations(MIGRATION_1_2).allowMainThreadQueries().build()
        try {
            val favorite = database.favoriteDao().observeAll().first().single()
            assertEquals("keep-me", favorite.id)
            assertEquals("C", favorite.title)
            assertTrue(database.historyDao().observeAll().first().isEmpty())
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }
}
