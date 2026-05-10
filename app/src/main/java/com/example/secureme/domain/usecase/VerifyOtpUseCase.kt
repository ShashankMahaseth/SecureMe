package com.example.secureme.domain.usecase

import com.example.secureme.domain.repository.AuthRepository
import javax.inject.Inject

class VerifyOtpUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    operator fun invoke(verificationId: String, otp: String) = repository.verifyOtp(verificationId, otp)
}
