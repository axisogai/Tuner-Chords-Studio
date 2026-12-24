package com.tunerchords.studio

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
