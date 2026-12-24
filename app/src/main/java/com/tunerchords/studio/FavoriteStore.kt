package com.tunerchords.studio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class FavoriteType(val storageKey: String, val label: String) {
    CHORD("chord", "Acorde"),
    TUNING("tuning", "Afinação"),
    VOICING("voicing", "Posição")
}

data class UserFavorite(
    val id: String,
    val type: FavoriteType,
    val title: String,
    val subtitle: String,
    val details: String = ""
)

object FavoriteStore {
    private const val PREFERENCES = "user_favorites"
    private const val KEY_ITEMS = "items"

    fun all(context: Context): List<UserFavorite> {
        val raw = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, "[]") ?: "[]"
        return runCatching {
            val json = JSONArray(raw)
            (0 until json.length()).mapNotNull { index ->
                val item = json.optJSONObject(index) ?: return@mapNotNull null
                val type = FavoriteType.entries.firstOrNull {
                    it.storageKey == item.optString("type")
                } ?: return@mapNotNull null
                UserFavorite(
                    id = item.optString("id"),
                    type = type,
                    title = item.optString("title"),
                    subtitle = item.optString("subtitle"),
                    details = item.optString("details")
                ).takeIf { it.id.isNotBlank() && it.title.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    fun contains(context: Context, id: String): Boolean =
        all(context).any { it.id == id }

    fun add(context: Context, favorite: UserFavorite) {
        val items = all(context).filterNot { it.id == favorite.id } + favorite
        save(context, items)
    }

    fun remove(context: Context, id: String) {
        save(context, all(context).filterNot { it.id == id })
    }

    private fun save(context: Context, favorites: List<UserFavorite>) {
        val json = JSONArray()
        favorites.forEach { favorite ->
            json.put(JSONObject().apply {
                put("id", favorite.id)
                put("type", favorite.type.storageKey)
                put("title", favorite.title)
                put("subtitle", favorite.subtitle)
                put("details", favorite.details)
            })
        }
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit().putString(KEY_ITEMS, json.toString()).apply()
    }
}
