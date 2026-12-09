package com.belonozhko.notetakingapp.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.repository.AuthStatus
import com.belonozhko.notetakingapp.domain.usecase.auth.EnsureCacheOwnerUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.GetAuthStatusUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class RootViewModel(
    getAuthStatusUseCase: GetAuthStatusUseCase,
    ensureCacheOwnerUseCase: EnsureCacheOwnerUseCase
) : ViewModel() {

    // AUTHENTICATED выдаётся только после проверки владельца кэша,
    // поэтому экраны с данными не успеют показать папки прошлого пользователя.
    val authStatus: StateFlow<AuthStatus> = getAuthStatusUseCase()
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
