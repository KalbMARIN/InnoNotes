package com.belonozhko.notetakingapp.presentation

import com.belonozhko.notetakingapp.domain.repository.AuthStatus
import com.belonozhko.notetakingapp.domain.usecase.auth.EnsureCacheOwnerUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.GetAuthStatusUseCase
import com.belonozhko.notetakingapp.testutil.FakeAuthRepository
import com.belonozhko.notetakingapp.testutil.FakeLocalCacheRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class RootViewModelTest {

    private val authRepository = FakeAuthRepository()
    private val localCache = FakeLocalCacheRepository(owner = "u1")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = RootViewModel(
        getAuthStatusUseCase = GetAuthStatusUseCase(authRepository),
        ensureCacheOwnerUseCase = EnsureCacheOwnerUseCase(authRepository, localCache),
    )

    @Test
    fun `authenticated status arrives after cache owner check`() = runTest(UnconfinedTestDispatcher()) {
        authRepository.currentUserId = "u2"
        authRepository.authStatus.value = AuthStatus.AUTHENTICATED
        val viewModel = createViewModel()
        viewModel.authStatus.launchIn(backgroundScope)

        assertEquals(AuthStatus.AUTHENTICATED, viewModel.authStatus.value)
        assertEquals(1, localCache.clearCount)
        assertEquals("u2", localCache.owner)
    }

    @Test
    fun `unauthenticated status does not touch cache`() = runTest(UnconfinedTestDispatcher()) {
        authRepository.authStatus.value = AuthStatus.UNAUTHENTICATED
        val viewModel = createViewModel()
        viewModel.authStatus.launchIn(backgroundScope)

        assertEquals(AuthStatus.UNAUTHENTICATED, viewModel.authStatus.value)
        assertEquals(0, localCache.clearCount)
        assertEquals("u1", localCache.owner)
    }

    @Test
    fun `transient loading after sign in keeps the app on screen`() = runTest(UnconfinedTestDispatcher()) {
        // Supabase снова отдаёт «загрузку», когда приложение возвращается из другого экрана
        // (например, из галереи). Если её пропустить в UI, навигация пересоздаётся и теряет результат.
        authRepository.currentUserId = "u1"
        authRepository.authStatus.value = AuthStatus.AUTHENTICATED
        val viewModel = createViewModel()
        viewModel.authStatus.launchIn(backgroundScope)

        authRepository.authStatus.value = AuthStatus.LOADING

        assertEquals(AuthStatus.AUTHENTICATED, viewModel.authStatus.value)
    }

    @Test
    fun `sign out after sign in is still reported`() = runTest(UnconfinedTestDispatcher()) {
        authRepository.currentUserId = "u1"
        authRepository.authStatus.value = AuthStatus.AUTHENTICATED
        val viewModel = createViewModel()
        viewModel.authStatus.launchIn(backgroundScope)

        authRepository.authStatus.value = AuthStatus.LOADING
        authRepository.authStatus.value = AuthStatus.UNAUTHENTICATED

        assertEquals(AuthStatus.UNAUTHENTICATED, viewModel.authStatus.value)
    }
}
