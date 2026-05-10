package com.example.secureme.domain.model

data class User(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val dob: Long = 0L,
    val gender: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastLogin: Long = System.currentTimeMillis(),
    val deviceInfo: String = "",
    val deviceIp: String = "",
    val encryptedPin: String = "",
    val pinIv: String = "",
    val loginCount: Int = 1
)
