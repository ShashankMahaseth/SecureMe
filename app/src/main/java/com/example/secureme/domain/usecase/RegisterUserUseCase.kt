package com.example.secureme.domain.usecase

import com.example.secureme.domain.model.User
import com.example.secureme.domain.repository.UserRepository
import javax.inject.Inject

class RegisterUserUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(user: User) = repository.saveUser(user)
}
