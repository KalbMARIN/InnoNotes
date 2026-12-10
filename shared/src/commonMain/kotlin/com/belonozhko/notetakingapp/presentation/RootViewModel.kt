package com.belonozhko.notetakingapp.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.repository.AuthStatus
import com.belonozhko.notetakingapp.domain.usecase.auth.EnsureCacheOwnerUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.GetAuthStatusUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn

class RootViewModel(
    getAuthStatusUseCase: GetAuthStatusUseCase,
    ensureCacheOwnerUseCase: EnsureCacheOwnerUseCase
) : ViewModel() {

    // AUTHENTICATED выдаётся только после проверки владельца кэша,
    // поэтому экраны с данными не успеют показать папки прошлого пользователя.
    val authStatus: StateFlow<AuthStatus> = getAuthStatusUseCase()
        // «Загрузка» нужна только при старте, пока токен читается из хранилища. Позже Supabase
        // отдаёт её на короткое время при возврате приложения на экран; если пропустить её в UI,
        // навигация пересоздаётся и теряет состояние экранов (например, выбранную в галерее картинку).
        .runningFold(AuthStatus.LOADING) { previous, status ->
            if (status == AuthStatus.LOADING && previous != AuthStatus.LOADING) previous else status
        }
        .distinctUntilChanged()
        .map { status ->
            if (status == AuthStatus.AUTHENTICATED) ensureCacheOwnerUseCase()
            status
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AuthStatus.LOADING
        )
}
