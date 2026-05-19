package com.example.secureme.domain.repository

import com.example.secureme.domain.model.LoginActivity
import com.example.secureme.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    suspend fun saveUser(user: User): Result<Unit>
    suspend fun getUser(uid: String): Result<User?>
    suspend fun updatePin(uid: String, encryptedPin: String, pinIv: String): Result<Unit>
    suspend fun updateAppLockPin(uid: String, encryptedPin: String, pinIv: String): Result<Unit>
    suspend fun updateDeviceIp(uid: String, ip: String): Result<Unit>
    suspend fun recordLoginActivity(uid: String, activity: LoginActivity): Result<Unit>
    suspend fun getRecentActivities(uid: String, limit: Long = 10): Result<List<LoginActivity>>
    suspend fun updateProfileImage(uid: String, imageUrl: String): Result<Unit>
}
