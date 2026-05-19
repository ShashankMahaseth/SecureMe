package com.example.secureme.domain.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class LoginActivity(
    val id: String = "",
    val deviceName: String = "",
    val deviceIp: String = "",
    @ServerTimestamp
    val timestamp: Date? = null,
    val status: String = "Success"
)
