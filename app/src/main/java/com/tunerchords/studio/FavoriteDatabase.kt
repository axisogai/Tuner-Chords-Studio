package com.tunerchords.studio

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONArray

@Database(
    entities = [FavoriteEntity::class, HistoryEntity::class],
    version = 2,
    exportSchema = true
)
abstract class FavoriteDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var instance: FavoriteDatabase? = null

        fun get(context: Context): FavoriteDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FavoriteDatabase::class.java,
                    "tuner_chords_favorites.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(LegacyFavoritesMigration(context.applicationContext))
                    .build()
                    .also { instance = it }
            }
    }
}

internal class LegacyFavoritesMigration(
    private val context: Context
) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        val raw = context.getSharedPreferences("user_favorites", Context.MODE_PRIVATE)
            .getString("items", "[]") ?: "[]"
        val legacyItems = runCatching { JSONArray(raw) }.getOrNull() ?: return
        var favorites = emptyList<UserFavorite>()

        for (index in 0 until legacyItems.length()) {
            val item = legacyItems.optJSONObject(index) ?: continue
            val type = FavoriteType.entries.firstOrNull {
                it.storageKey == item.optString("type")
            } ?: continue
            val favorite = UserFavorite(
                id = item.optString("id"),
                type = type,
                title = item.optString("title"),
                subtitle = item.optString("subtitle"),
                details = item.optString("details")
            )
            if (favorite.id.isNotBlank() && favorite.title.isNotBlank()) {
                favorites = FavoriteCollection.add(favorites, favorite)
            }
        }

        favorites.forEachIndexed { index, favorite ->
            val values = ContentValues().apply {
                put("id", favorite.id)
                put("type", favorite.type.storageKey)
                put("title", favorite.title)
                put("subtitle", favorite.subtitle)
                put("details", favorite.details)
                put("savedAt", index.toLong())
            }
            db.insert("favorites", SQLiteDatabase.CONFLICT_REPLACE, values)
        }
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS history (id TEXT NOT NULL, type TEXT NOT NULL, title TEXT NOT NULL, subtitle TEXT NOT NULL, details TEXT NOT NULL, occurredAt INTEGER NOT NULL, PRIMARY KEY(id))")
    }
}
