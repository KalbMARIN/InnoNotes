package com.belonozhko.notetakingapp.presentation

import com.belonozhko.notetakingapp.domain.repository.AuthStatus
import com.belonozhko.notetakingapp.domain.usecase.auth.EnsureCacheOwnerUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.GetAuthStatusUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.HasSignedInBeforeUseCase
import com.belonozhko.notetakingapp.presentation.navigation.Screen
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
        hasSignedInBeforeUseCase = HasSignedInBeforeUseCase(localCache),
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
    fun `start route is unknown while session is loading`() = runTest(UnconfinedTestDispatcher()) {
        authRepository.authStatus.value = AuthStatus.LOADING
        val viewModel = createViewModel()
        viewModel.startRoute.launchIn(backgroundScope)

        assertNull(viewModel.startRoute.value)
    }

    @Test
    fun `first launch without session starts at onboarding`() = runTest(UnconfinedTestDispatcher()) {
        authRepository.authStatus.value = AuthStatus.UNAUTHENTICATED
        val viewModel = createViewModel()
        viewModel.startRoute.launchIn(backgroundScope)

        assertEquals(Screen.Onboarding.route, viewModel.startRoute.value)
    }

    @Test
    fun `signed in user starts at main and device is remembered`() = runTest(UnconfinedTestDispatcher()) {
        authRepository.currentUserId = "u1"
        authRepository.authStatus.value = AuthStatus.AUTHENTICATED
        val viewModel = createViewModel()
        viewModel.startRoute.launchIn(backgroundScope)

        assertEquals(Screen.Main.route, viewModel.startRoute.value)
        assertTrue(localCache.signedInBefore)
    }

    @Test
    fun `sign out after sign in starts at auth`() = runTest(UnconfinedTestDispatcher()) {
        authRepository.currentUserId = "u1"
        authRepository.authStatus.value = AuthStatus.AUTHENTICATED
        val viewModel = createViewModel()
        viewModel.startRoute.launchIn(backgroundScope)

        authRepository.authStatus.value = AuthStatus.UNAUTHENTICATED

        assertEquals(Screen.Auth.route, viewModel.startRoute.value)
    }

    @Test
    fun `expired session on a known device starts at auth`() = runTest(UnconfinedTestDispatcher()) {
        // Холодный запуск: сохранённую сессию не удалось обновить, но здесь уже входили.
        localCache.signedInBefore = true
        authRepository.authStatus.value = AuthStatus.UNAUTHENTICATED
        val viewModel = createViewModel()
        viewModel.startRoute.launchIn(backgroundScope)

        assertEquals(Screen.Auth.route, viewModel.startRoute.value)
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
