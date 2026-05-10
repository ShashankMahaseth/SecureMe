package com.example.secureme.domain.repository

import android.app.Activity
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun sendOtp(phoneNumber: String, activity: Activity): Flow<Result<String>>
    fun verifyOtp(verificationId: String, otp: String): Flow<Result<Unit>>
    fun getCurrentUser(): String?
    fun signOut()
}
