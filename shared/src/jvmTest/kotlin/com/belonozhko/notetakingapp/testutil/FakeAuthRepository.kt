package com.belonozhko.notetakingapp.testutil

import com.belonozhko.notetakingapp.domain.repository.AuthRepository
import com.belonozhko.notetakingapp.domain.repository.AuthStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAuthRepository(
    var signInResult: Result<Unit> = Result.success(Unit),
    var signUpResult: Result<Unit> = Result.success(Unit),
    var signOutResult: Result<Unit> = Result.success(Unit),
) : AuthRepository {

    val authStatus = MutableStateFlow(AuthStatus.UNAUTHENTICATED)

    override suspend fun signUp(email: String, password: String): Result<Unit> = signUpResult

    override suspend fun signIn(email: String, password: String): Result<Unit> = signInResult

    override suspend fun signOut(): Result<Unit> = signOutResult

    override fun getAuthStatus(): Flow<AuthStatus> = authStatus
}
