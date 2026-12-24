package com.tunerchords.studio

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object FavoriteRepository {
    fun observe(context: Context): Flow<List<UserFavorite>> =
        FavoriteDatabase.get(context).favoriteDao().observeAll().map { entities ->
            entities.map { entity -> entity.toUserFavorite() }
        }

    suspend fun add(context: Context, favorite: UserFavorite) {
        FavoriteDatabase.get(context).favoriteDao().upsert(favorite.toEntity())
    }

    suspend fun remove(context: Context, id: String) {
        FavoriteDatabase.get(context).favoriteDao().delete(id)
    }

    suspend fun contains(context: Context, id: String): Boolean =
        FavoriteDatabase.get(context).favoriteDao().contains(id)

    private fun FavoriteEntity.toUserFavorite() = UserFavorite(
        id = id,
        type = FavoriteType.entries.firstOrNull { it.storageKey == type } ?: FavoriteType.CHORD,
        title = title,
        subtitle = subtitle,
        details = details
    )

    private fun UserFavorite.toEntity() = FavoriteEntity(
        id = id,
        type = type.storageKey,
        title = title,
        subtitle = subtitle,
        details = details,
        savedAt = System.currentTimeMillis()
    )
}
