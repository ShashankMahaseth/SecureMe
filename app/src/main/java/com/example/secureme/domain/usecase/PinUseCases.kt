package com.example.secureme.domain.usecase

import com.example.secureme.core.SecurityUtils
import com.example.secureme.data.local.SecureDataStore
import javax.inject.Inject

import com.example.secureme.domain.repository.AuthRepository
import com.example.secureme.domain.repository.UserRepository

class SavePinUseCase @Inject constructor(
    private val secureDataStore: SecureDataStore,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(pin: String) {
        val uid = authRepository.getCurrentUser() ?: return
        val (encryptedPin, iv) = SecurityUtils.encryptPinAes(pin, uid)
        secureDataStore.saveSalt(iv)
        secureDataStore.savePinHash(encryptedPin)
        userRepository.updatePin(uid, encryptedPin, iv)
    }
}

class VerifyPinUseCase @Inject constructor(
    private val secureDataStore: SecureDataStore,
    private val authRepository: AuthRepository
) {
    operator fun invoke(pin: String): Boolean {
        val encryptedPin = secureDataStore.getPinHash() ?: return false
        val iv = secureDataStore.getSalt() ?: return false
        val uid = authRepository.getCurrentUser() ?: return false
        
        val decryptedPin = SecurityUtils.decryptPinAes(encryptedPin, iv, uid)
        return pin == decryptedPin
    }
}

class HasPinUseCase @Inject constructor(
    private val secureDataStore: SecureDataStore
) {
    operator fun invoke(): Boolean = secureDataStore.getPinHash() != null
}

class SaveAppLockPinUseCase @Inject constructor(
    private val secureDataStore: SecureDataStore,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(pin: String) {
        val uid = authRepository.getCurrentUser() ?: return
        val (encryptedPin, iv) = SecurityUtils.encryptPinAes(pin, uid)
        secureDataStore.saveAppLockSalt(iv)
        secureDataStore.saveAppLockPinHash(encryptedPin)
        userRepository.updateAppLockPin(uid, encryptedPin, iv)
    }
}

class VerifyAppLockPinUseCase @Inject constructor(
    private val secureDataStore: SecureDataStore,
    private val authRepository: AuthRepository
) {
    operator fun invoke(pin: String): Boolean {
        val encryptedPin = secureDataStore.getAppLockPinHash() ?: return false
        val iv = secureDataStore.getAppLockSalt() ?: return false
        val uid = authRepository.getCurrentUser() ?: return false
        
        val decryptedPin = SecurityUtils.decryptPinAes(encryptedPin, iv, uid)
        return pin == decryptedPin
    }
}

class HasAppLockPinUseCase @Inject constructor(
    private val secureDataStore: SecureDataStore
) {
    operator fun invoke(): Boolean = secureDataStore.getAppLockPinHash() != null
}
