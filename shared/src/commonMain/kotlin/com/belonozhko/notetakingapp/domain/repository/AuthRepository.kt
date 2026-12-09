package com.belonozhko.notetakingapp.domain.repository

import kotlinx.coroutines.flow.Flow


enum class AuthStatus { LOADING, AUTHENTICATED, UNAUTHENTICATED }

interface AuthRepository {
    suspend fun signUp(email: String, password: String): Result<Unit>
    suspend fun signIn(email: String, password: String): Result<Unit>

    suspend fun signOut(): Result<Unit>
    fun getAuthStatus(): Flow<AuthStatus>
}