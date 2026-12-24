package com.tunerchords.studio

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY savedAt DESC, id ASC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE id = :id)")
    suspend fun contains(id: String): Boolean
}

@androidx.room.Dao
interface HistoryDao {
    @androidx.room.Query("SELECT * FROM history ORDER BY occurredAt DESC, id ASC")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<HistoryEntity>>
    @androidx.room.Query("SELECT * FROM history WHERE (:type IS NULL OR type = :type) ORDER BY occurredAt DESC, id ASC")
    fun observeByType(type: String?): kotlinx.coroutines.flow.Flow<List<HistoryEntity>>
    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun upsert(item: HistoryEntity)
    @androidx.room.Query("DELETE FROM history WHERE id = :id")
    suspend fun delete(id: String)
    @androidx.room.Query("DELETE FROM history")
    suspend fun deleteAll()
    @androidx.room.Query("DELETE FROM history WHERE occurredAt < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)
    @androidx.room.Query("DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY occurredAt DESC, id ASC LIMIT :maxCount)")
    suspend fun keepNewest(maxCount: Int)
    @androidx.room.Query("SELECT COUNT(*) FROM history")
    suspend fun count(): Int
}
