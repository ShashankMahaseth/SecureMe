package com.example.secureme.domain.model

data class LoginActivity(
    val id: String = "",
    val deviceName: String = "",
    val deviceIp: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "Success"
)
