package com.example.secureme.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "location_settings")

@Singleton
class LocationDataStoreManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val TRACKING_ENABLED = booleanPreferencesKey("tracking_enabled")
        val GPS_ENABLED_STATE = booleanPreferencesKey("gps_enabled_state")
        val LAST_SYNC_TIME = longPreferencesKey("last_sync_time")
    }

    val isTrackingEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[TRACKING_ENABLED] ?: false
    }

    val isGpsEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[GPS_ENABLED_STATE] ?: false
    }

    val lastSyncTime: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[LAST_SYNC_TIME] ?: 0L
    }

    suspend fun setTrackingEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[TRACKING_ENABLED] = enabled
        }
    }

    suspend fun setGpsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[GPS_ENABLED_STATE] = enabled
        }
    }

    suspend fun setLastSyncTime(time: Long) {
        context.dataStore.edit { preferences ->
            preferences[LAST_SYNC_TIME] = time
        }
    }
}
