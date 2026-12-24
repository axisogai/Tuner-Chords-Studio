package com.tunerchords.studio

import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppPreferencesMigrationTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun migratesInstrumentAndTunerPreferencesWithoutChangingValues() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("instrument_settings", 0).edit()
            .putString("instrument_id", "guitar-7")
            .putString("tuning_id", "guitar-7-drop-a")
            .putString("headstock_preset", "inline-7")
            .commit()
        context.getSharedPreferences("tuner_settings", 0).edit()
            .putFloat("reference_a4_hz", 442f)
            .commit()

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val preferencesFile = temporaryFolder.newFolder().resolve("app_preferences.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            migrations = listOf(
                SharedPreferencesMigration(context, "instrument_settings"),
                SharedPreferencesMigration(context, "tuner_settings")
            ),
            scope = scope,
            produceFile = { preferencesFile }
        )

        try {
            val migrated = dataStore.data.first()
            assertEquals("guitar-7", migrated[stringPreferencesKey("instrument_id")])
            assertEquals("guitar-7-drop-a", migrated[stringPreferencesKey("tuning_id")])
            assertEquals("inline-7", migrated[stringPreferencesKey("headstock_preset")])
            assertEquals(442f, migrated[floatPreferencesKey("reference_a4_hz")])
        } finally {
            scope.cancel()
            context.getSharedPreferences("instrument_settings", 0).edit().clear().commit()
            context.getSharedPreferences("tuner_settings", 0).edit().clear().commit()
        }
    }
}
