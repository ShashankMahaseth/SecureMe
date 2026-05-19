package com.example.secureme.domain.model

import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

@IgnoreExtraProperties
data class User(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val dob: Long = 0L,
    val gender: String = "",
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val lastLogin: Date? = null,
    val deviceInfo: String = "",
    val deviceIp: String = "",
    val encryptedPin: String = "",
    val pinIv: String = "",
    val loginCount: Int = 1,
    val encryptedAppLockPin: String = "",
    val appLockPinIv: String = "",
    val profileImg: String = ""
)
