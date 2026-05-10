package com.example.secureme.domain.model

data class LocationData(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val deviceName: String = "",
    val deviceManufacturer: String = "",
    val batteryPercentage: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val isGpsEnabled: Boolean = false,
    val speed: Float = 0f,
    val accuracy: Float = 0f
)
