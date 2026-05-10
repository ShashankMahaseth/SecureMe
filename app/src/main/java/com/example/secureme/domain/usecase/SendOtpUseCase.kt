package com.example.secureme.domain.usecase

import android.app.Activity
import com.example.secureme.domain.repository.AuthRepository
import javax.inject.Inject

class SendOtpUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    operator fun invoke(phoneNumber: String, activity: Activity) = repository.sendOtp(phoneNumber, activity)
}
