package com.belonozhko.notetakingapp.presentation.auth

import com.belonozhko.notetakingapp.domain.repository.SignUpOutcome
import com.belonozhko.notetakingapp.domain.usecase.auth.SignInUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.SignUpUseCase
import com.belonozhko.notetakingapp.testutil.FakeAuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.auth_confirm_email
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val auth = FakeAuthRepository()
    private lateinit var vm: AuthViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = AuthViewModel(
            signInUseCase = SignInUseCase(auth),
            signUpUseCase = SignUpUseCase(auth),
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `signUp without session shows confirmation message and does not navigate`() = runTest {
        auth.signUpResult = Result.success(SignUpOutcome.CONFIRMATION_REQUIRED)
        vm.onEmailChange("a@b.c"); vm.onPasswordChange("secret1")

        vm.signUp()

        with(vm.state.value) {
            assertFalse(isSuccess); assertFalse(isLoading)
            assertEquals(Res.string.auth_confirm_email, infoMessage)
        }
    }

    @Test
    fun `signUp with session navigates`() = runTest {
        auth.signUpResult = Result.success(SignUpOutcome.SIGNED_IN)
        vm.onEmailChange("a@b.c"); vm.onPasswordChange("secret1")

        vm.signUp()

        assertTrue(vm.state.value.isSuccess)
    }

    @Test
    fun `editing email clears confirmation message`() = runTest {
        auth.signUpResult = Result.success(SignUpOutcome.CONFIRMATION_REQUIRED)
        vm.onEmailChange("a@b.c"); vm.onPasswordChange("secret1")
        vm.signUp()

        vm.onEmailChange("a@b.cd")

        assertNull(vm.state.value.infoMessage)
    }
}
