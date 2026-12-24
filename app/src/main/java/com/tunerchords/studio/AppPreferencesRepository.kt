package com.tunerchords.studio

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_preferences",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(context, "instrument_settings"),
            SharedPreferencesMigration(context, "tuner_settings")
        )
    }
)

data class AppPreferences(
    val instrumentId: String = "guitar-6",
    val tuningId: String = "guitar-6-standard",
    val headstockPresetId: String = "",
    val referenceA4Hz: Float = 440f
)

object AppPreferencesRepository {
    private val instrumentIdKey = stringPreferencesKey("instrument_id")
    private val tuningIdKey = stringPreferencesKey("tuning_id")
    private val headstockPresetKey = stringPreferencesKey("headstock_preset")
    private val referenceA4Key = floatPreferencesKey("reference_a4_hz")

    fun observe(context: Context): Flow<AppPreferences> =
        context.applicationContext.appPreferencesDataStore.data.map { preferences ->
            AppPreferences(
                instrumentId = preferences[instrumentIdKey] ?: "guitar-6",
                tuningId = preferences[tuningIdKey] ?: "guitar-6-standard",
                headstockPresetId = preferences[headstockPresetKey] ?: "",
                referenceA4Hz = preferences[referenceA4Key]
                    ?.takeIf { it in 430f..450f }
                    ?: 440f
            )
        }

    suspend fun updateInstrumentSetup(
        context: Context,
        instrumentId: String,
        tuningId: String,
        headstockPresetId: String
    ) {
        context.applicationContext.appPreferencesDataStore.edit { preferences ->
            preferences[instrumentIdKey] = instrumentId
            preferences[tuningIdKey] = tuningId
            preferences[headstockPresetKey] = headstockPresetId
        }
    }

    suspend fun updateTuning(context: Context, tuningId: String) {
        context.applicationContext.appPreferencesDataStore.edit { it[tuningIdKey] = tuningId }
    }

    suspend fun updateHeadstockPreset(context: Context, presetId: String) {
        context.applicationContext.appPreferencesDataStore.edit { it[headstockPresetKey] = presetId }
    }

    suspend fun updateReferenceA4(context: Context, frequencyHz: Float) {
        val safeFrequency = frequencyHz.coerceIn(430f, 450f).toInt().toFloat()
        context.applicationContext.appPreferencesDataStore.edit { it[referenceA4Key] = safeFrequency }
    }
}
