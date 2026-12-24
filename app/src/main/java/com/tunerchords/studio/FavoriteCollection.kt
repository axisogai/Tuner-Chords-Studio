package com.tunerchords.studio

/**
 * Pure collection operations shared by the persistence layer and unit tests.
 * IDs are stable keys: adding an existing ID replaces that entry in place.
 */
internal object FavoriteCollection {
    fun contains(favorites: List<UserFavorite>, id: String): Boolean =
        favorites.any { it.id == id }

    fun add(favorites: List<UserFavorite>, favorite: UserFavorite): List<UserFavorite> {
        val existingIndex = favorites.indexOfFirst { it.id == favorite.id }
        return if (existingIndex < 0) {
            favorites + favorite
        } else {
            favorites.toMutableList().apply { set(existingIndex, favorite) }
        }
    }

    fun remove(favorites: List<UserFavorite>, id: String): List<UserFavorite> =
        favorites.filterNot { it.id == id }
}
