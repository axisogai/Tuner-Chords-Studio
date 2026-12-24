package com.tunerchords.studio

import android.content.Context
import com.tunerchords.studio.core.audio.TunerReading
import kotlinx.coroutines.flow.Flow
import java.util.UUID

object HistoryRepository {
    private const val MAX_ITEMS = 200
    private const val RETENTION_DAYS = 90L
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun observe(context: Context, type: HistoryType? = null): Flow<List<HistoryEntity>> =
        FavoriteDatabase.get(context).historyDao().observeByType(type?.storageKey)

    suspend fun recordTuningSession(
        context: Context, reading: TunerReading, instrumentName: String,
        tuningName: String, referenceA4Hz: Double, stringNumber: Int?, stringNote: String?
    ) {
        if (!reading.frequencyHz.isFinite() || reading.frequencyHz <= 0.0 ||
            !reading.confidence.isFinite() || reading.confidence < 0.5
        ) return
        val subtitle = listOfNotNull(instrumentName, tuningName.takeIf { it.isNotBlank() },
            stringNumber?.let { "${it}ª corda" }).joinToString(" · ")
        val details = buildString {
            append("%.2f Hz · %+.1f cents".format(reading.frequencyHz, reading.cents))
            append(" · A4 %.0f Hz".format(referenceA4Hz))
            if (!stringNote.isNullOrBlank()) append(" · Corda: $stringNote")
        }
        insertAndTrim(context, HistoryEntity(
            id = "tuning:${UUID.randomUUID()}", type = HistoryType.TUNING.storageKey,
            title = "${reading.noteName}${reading.octave}", subtitle = subtitle,
            details = details, occurredAt = System.currentTimeMillis()
        ))
    }

    suspend fun recordChordLookup(
        context: Context, rootNote: String, formulaSymbol: String, formulaId: String,
        instrumentName: String, tuningName: String?, inversion: String, fingeringSummary: String
    ) {
        val title = rootNote + formulaSymbol
        val tuning = tuningName ?: "Afinação não definida"
        val id = "chord:$instrumentName:$tuningName:$rootNote:$formulaId:$inversion"
        insertAndTrim(context, HistoryEntity(
            id = id, type = HistoryType.CHORD.storageKey, title = title,
            subtitle = "$instrumentName · $tuning", details = fingeringSummary,
            occurredAt = System.currentTimeMillis()
        ))
    }

    suspend fun delete(context: Context, id: String) { FavoriteDatabase.get(context).historyDao().delete(id) }
    suspend fun clear(context: Context) { FavoriteDatabase.get(context).historyDao().deleteAll() }

    private suspend fun insertAndTrim(context: Context, item: HistoryEntity) {
        val dao = FavoriteDatabase.get(context).historyDao()
        dao.upsert(item)
        dao.deleteOlderThan(System.currentTimeMillis() - RETENTION_DAYS * DAY_MS)
        dao.keepNewest(MAX_ITEMS)
    }
}
