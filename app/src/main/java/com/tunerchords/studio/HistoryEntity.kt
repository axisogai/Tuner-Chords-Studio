package com.tunerchords.studio

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val id: String,
    val type: String,
    val title: String,
    val subtitle: String,
    val details: String,
    val occurredAt: Long
)

enum class HistoryType(val storageKey: String, val label: String) {
    TUNING("tuning", "Afinação"),
    CHORD("chord", "Acorde")
}
