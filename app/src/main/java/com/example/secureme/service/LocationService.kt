package com.example.secureme.service

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import com.example.secureme.domain.model.LocationData
import com.example.secureme.domain.repository.AuthRepository
import com.example.secureme.domain.repository.LocationRepository
import com.google.android.gms.location.*
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import javax.inject.Inject

@AndroidEntryPoint
class LocationService : Service() {

    @Inject lateinit var locationRepository: LocationRepository
    @Inject lateinit var authRepository: AuthRepository
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var fusedLocationClient: FusedLocationProviderClient

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var locationCallback: LocationCallback? = null
    private var pulseJob: Job? = null
    private var pulseCounter = 0

    override fun onCreate() {
        super.onCreate()
        notificationHelper.createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_STOP -> stopTracking()
        }
        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startTracking() {
        // TACTICAL PULSE: Initiate periodic notification updates for cybersecurity specialist feel
        pulseJob?.cancel()
        pulseJob = serviceScope.launch {
            while (isActive) {
                notificationHelper.updateLocationNotification(pulseCounter++)
                delay(1500L) // Tactical frequency for scanning/transmitting effect
            }
        }

        val notification = notificationHelper.buildNotification(pulseCounter)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.LOCATION_NOTIFICATION_ID, 
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NotificationHelper.LOCATION_NOTIFICATION_ID, notification)
        }

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000L)
            .setMinUpdateIntervalMillis(2000L)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    updateLocationInDatabase(location)
                }
            }
        }

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback!!,
            Looper.getMainLooper()
        )
    }

    private fun updateLocationInDatabase(location: Location) {
        val uid = authRepository.getCurrentUser() ?: return
        val batteryManager = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val batteryLevel = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        
        val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)

        val locationData = LocationData(
            latitude = location.latitude,
            longitude = location.longitude,
            deviceName = "${Build.MANUFACTURER} ${Build.MODEL}",
            deviceManufacturer = Build.MANUFACTURER,
            batteryPercentage = batteryLevel,
            timestamp = System.currentTimeMillis(),
            isGpsEnabled = isGpsEnabled,
            speed = location.speed,
            accuracy = location.accuracy
        )

        serviceScope.launch {
            locationRepository.updateLiveLocation(uid, locationData)
        }
    }

    private fun stopTracking() {
        pulseJob?.cancel()
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        pulseJob?.cancel()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "ACTION_START_TRACKING"
        const val ACTION_STOP = "ACTION_STOP_TRACKING"
    }
}
