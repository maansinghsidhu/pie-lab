package com.northfield.pielab.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.pieLabDataStore: DataStore<Preferences> by preferencesDataStore(name = "pielab_prefs")

data class PieLabUserPrefs(
    val dynamicColorEnabled: Boolean = false,
    val useImperialUnits: Boolean = false,
    val useFahrenheit: Boolean = false,
    val activeFermentLabel: String = "",
    val activeFermentStartEpochMs: Long = 0L,
    val activeFermentTargetEpochMs: Long = 0L,
    val proPreviewEnabled: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
)

class PieLabPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.pieLabDataStore

    private object Keys {
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        val IMPERIAL_UNITS = booleanPreferencesKey("use_imperial_units")
        val FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val FERMENT_LABEL = stringPreferencesKey("active_ferment_label")
        val FERMENT_START = longPreferencesKey("active_ferment_start_ms")
        val FERMENT_TARGET = longPreferencesKey("active_ferment_target_ms")
        val PRO_PREVIEW = booleanPreferencesKey("pro_preview_enabled")
        val LAST_SYNC = longPreferencesKey("last_sync_epoch_ms")
    }

    val prefsFlow: Flow<PieLabUserPrefs> =
        dataStore.data.map { prefs ->
            PieLabUserPrefs(
                dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
                useImperialUnits = prefs[Keys.IMPERIAL_UNITS] ?: false,
                useFahrenheit = prefs[Keys.FAHRENHEIT] ?: false,
                activeFermentLabel = prefs[Keys.FERMENT_LABEL] ?: "",
                activeFermentStartEpochMs = prefs[Keys.FERMENT_START] ?: 0L,
                activeFermentTargetEpochMs = prefs[Keys.FERMENT_TARGET] ?: 0L,
                proPreviewEnabled = prefs[Keys.PRO_PREVIEW] ?: false,
                lastSyncEpochMs = prefs[Keys.LAST_SYNC] ?: 0L,
            )
        }

    suspend fun getSnapshot(): PieLabUserPrefs =
        withContext(Dispatchers.IO) {
            prefsFlow.first()
        }

    suspend fun setDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
        }
    }

    suspend fun setImperialUnits(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[Keys.IMPERIAL_UNITS] = enabled }
        }
    }

    suspend fun setFahrenheit(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[Keys.FAHRENHEIT] = enabled }
        }
    }

    suspend fun setActiveFermentTimer(
        label: String,
        startEpochMs: Long,
        targetEpochMs: Long,
    ) {
        withContext(Dispatchers.IO) {
            dataStore.edit {
                it[Keys.FERMENT_LABEL] = label
                it[Keys.FERMENT_START] = startEpochMs
                it[Keys.FERMENT_TARGET] = targetEpochMs
            }
        }
    }

    suspend fun setProPreviewEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[Keys.PRO_PREVIEW] = enabled }
        }
    }

    suspend fun setLastSyncEpochMs(epochMs: Long) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[Keys.LAST_SYNC] = epochMs }
        }
    }
}
