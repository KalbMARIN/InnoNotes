package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.domain.repository.AuthRepository
import com.belonozhko.notetakingapp.domain.repository.AuthStatus
import com.belonozhko.notetakingapp.domain.repository.SignUpOutcome
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AuthRepositoryImpl(
    private val supabase: SupabaseClient
) : AuthRepository {

    override suspend fun signOut(): Result<Unit> {
        return try {
            supabase.auth.signOut()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Без сети supabase-kt бросает ошибку до очистки сессии, и пользователь
            // остался бы внутри приложения. Выходим локально, ошибку всё равно возвращаем.
            supabase.auth.clearSession()
            Result.failure(e)
        }
    }

    override fun getAuthStatus(): Flow<AuthStatus> {
        return supabase.auth.sessionStatus.map { status ->
            when (status) {
                is SessionStatus.Authenticated -> AuthStatus.AUTHENTICATED
                is SessionStatus.NotAuthenticated -> AuthStatus.UNAUTHENTICATED
                else -> AuthStatus.LOADING // Токен еще загружается из кэша
            }
        }
    }

    override fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    override suspend fun signUp(email: String, password: String): Result<SignUpOutcome> {
        return try {
            supabase.auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            // При включённом «Confirm email» Supabase создаёт пользователя, но сессию не выдаёт.
            val outcome = if (supabase.auth.currentSessionOrNull() != null) {
                SignUpOutcome.SIGNED_IN
            } else {
                SignUpOutcome.CONFIRMATION_REQUIRED
            }
            Result.success(outcome)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signIn(email: String, password: String): Result<Unit> {
        return try {
            supabase.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}