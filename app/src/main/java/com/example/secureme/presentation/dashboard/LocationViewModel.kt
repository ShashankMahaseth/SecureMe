package com.example.secureme.presentation.dashboard

import android.app.Application
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureme.domain.repository.LocationRepository
import com.example.secureme.service.LocationService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LocationViewModel @Inject constructor(
    application: Application,
    private val locationRepository: LocationRepository
) : AndroidViewModel(application) {

    val isTrackingActive: StateFlow<Boolean> = locationRepository.isTrackingEnabled()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val lastSyncTime: StateFlow<Long> = locationRepository.getLastSyncTime()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    fun toggleTracking() {
        viewModelScope.launch {
            val newState = !isTrackingActive.value
            locationRepository.setTrackingEnabled(newState)
            
            val intent = Intent(getApplication(), LocationService::class.java).apply {
                action = if (newState) LocationService.ACTION_START else LocationService.ACTION_STOP
            }
            
            if (newState) {
                getApplication<Application>().startForegroundService(intent)
            } else {
                getApplication<Application>().startService(intent)
            }
        }
    }

    fun isGpsEnabled(): Boolean {
        val locationManager = getApplication<Application>().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }
}
