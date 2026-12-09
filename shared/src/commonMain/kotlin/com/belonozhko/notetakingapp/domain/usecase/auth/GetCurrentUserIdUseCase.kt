package com.belonozhko.notetakingapp.domain.usecase.auth

import com.belonozhko.notetakingapp.domain.repository.AuthRepository

class GetCurrentUserIdUseCase(private val repository: AuthRepository) {
    operator fun invoke(): String? = repository.currentUserId()
}
