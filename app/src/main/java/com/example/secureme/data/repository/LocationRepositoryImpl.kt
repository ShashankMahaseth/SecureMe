package com.example.secureme.data.repository

import com.example.secureme.data.local.LocationDataStoreManager
import com.example.secureme.domain.model.LocationData
import com.example.secureme.domain.repository.LocationRepository
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val dataStoreManager: LocationDataStoreManager
) : LocationRepository {

    override suspend fun updateLiveLocation(uid: String, location: LocationData): Result<Unit> = try {
        // PROFESSIONAL FIX: Use updateChildren to prevent overwriting existing fields like 'isGpsEnabled'
        val updates = hashMapOf<String, Any>(
            "latitude" to location.latitude,
            "longitude" to location.longitude,
            "deviceName" to location.deviceName,
            "deviceManufacturer" to location.deviceManufacturer,
            "batteryPercentage" to location.batteryPercentage,
            "timestamp" to location.timestamp,
            "isGpsEnabled" to location.isGpsEnabled,
            "speed" to location.speed,
            "accuracy" to location.accuracy
        )
        
        database.getReference("locations")
            .child(uid)
            .updateChildren(updates)
            .await()

        dataStoreManager.setLastSyncTime(System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateGpsStatus(uid: String, isEnabled: Boolean): Result<Unit> = try {
        database.getReference("locations")
            .child(uid)
            .child("isGpsEnabled")
            .setValue(isEnabled)
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun isTrackingEnabled(): Flow<Boolean> = dataStoreManager.isTrackingEnabled

    override suspend fun setTrackingEnabled(enabled: Boolean) {
        dataStoreManager.setTrackingEnabled(enabled)
    }

    override fun getLastSyncTime(): Flow<Long> = dataStoreManager.lastSyncTime

    override suspend fun setLastSyncTime(time: Long) {
        dataStoreManager.setLastSyncTime(time)
    }
}
