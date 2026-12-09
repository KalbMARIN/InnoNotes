package com.belonozhko.notetakingapp.domain.repository

import kotlinx.coroutines.flow.Flow


enum class AuthStatus { LOADING, AUTHENTICATED, UNAUTHENTICATED }

/** Итог регистрации: сразу вошли или Supabase ждёт подтверждения почты (сессии нет). */
enum class SignUpOutcome { SIGNED_IN, CONFIRMATION_REQUIRED }

interface AuthRepository {
    suspend fun signUp(email: String, password: String): Result<SignUpOutcome>
    suspend fun signIn(email: String, password: String): Result<Unit>

    suspend fun signOut(): Result<Unit>
    fun getAuthStatus(): Flow<AuthStatus>

    /** id вошедшего пользователя или `null`, если сессии нет. */
    fun currentUserId(): String?
}