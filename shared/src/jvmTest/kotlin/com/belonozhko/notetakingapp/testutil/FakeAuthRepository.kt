package com.belonozhko.notetakingapp.testutil

import com.belonozhko.notetakingapp.domain.repository.AuthRepository
import com.belonozhko.notetakingapp.domain.repository.AuthStatus
import com.belonozhko.notetakingapp.domain.repository.SignUpOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAuthRepository(
    var signInResult: Result<Unit> = Result.success(Unit),
    var signUpResult: Result<SignUpOutcome> = Result.success(SignUpOutcome.SIGNED_IN),
    var signOutResult: Result<Unit> = Result.success(Unit),
    var currentUserId: String? = null,
) : AuthRepository {

    val authStatus = MutableStateFlow(AuthStatus.UNAUTHENTICATED)

    override suspend fun signUp(email: String, password: String): Result<SignUpOutcome> = signUpResult

    override suspend fun signIn(email: String, password: String): Result<Unit> = signInResult

    /** Вызывается внутри signOut(), например чтобы смоделировать уход с экрана. */
    var onSignOut: suspend () -> Unit = {}

    override suspend fun signOut(): Result<Unit> {
        onSignOut()
        return signOutResult
    }

    override fun getAuthStatus(): Flow<AuthStatus> = authStatus

    override fun currentUserId(): String? = currentUserId
}
