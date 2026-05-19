package com.example.secureme.domain.repository

import com.example.secureme.domain.model.LocationData
import kotlinx.coroutines.flow.Flow

interface LocationRepository {
    suspend fun updateLiveLocation(uid: String, location: LocationData): Result<Unit>
    suspend fun updateGpsStatus(uid: String, isEnabled: Boolean): Result<Unit>
    fun isTrackingEnabled(): Flow<Boolean>
    suspend fun setTrackingEnabled(enabled: Boolean)
    fun getLastSyncTime(): Flow<Long>
    suspend fun setLastSyncTime(time: Long)
}
