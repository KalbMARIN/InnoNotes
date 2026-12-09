package com.belonozhko.notetakingapp.presentation.share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.exceptions.ShareError
import com.belonozhko.notetakingapp.domain.exceptions.ShareException
import com.belonozhko.notetakingapp.domain.usecase.sharing.GetFolderMembersUseCase
import com.belonozhko.notetakingapp.domain.usecase.sharing.RemoveFolderMemberUseCase
import com.belonozhko.notetakingapp.domain.usecase.sharing.ShareFolderUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.share_error_already_member
import notetakingapp.shared.generated.resources.share_error_network
import notetakingapp.shared.generated.resources.share_error_not_owner
import notetakingapp.shared.generated.resources.share_error_self
import notetakingapp.shared.generated.resources.share_error_server
import notetakingapp.shared.generated.resources.share_error_user_not_found
import org.jetbrains.compose.resources.StringResource

class ShareViewModel(
    private val shareFolderUseCase: ShareFolderUseCase,
    private val getFolderMembersUseCase: GetFolderMembersUseCase,
    private val removeFolderMemberUseCase: RemoveFolderMemberUseCase,
    private val folderId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(ShareState())
    val state: StateFlow<ShareState> = _state.asStateFlow()

    init {
        runOperation { loadMembers() }
    }

    fun onEmailChange(email: String) {
        _state.update { it.copy(email = email) }
    }

    /** Добавляет участника. При успехе поле очищается, при ошибке email остаётся для исправления. */
    fun share() {
        val email = _state.value.email
        if (email.isBlank()) return
        runOperation {
            shareFolderUseCase(folderId, email)
            _state.update { it.copy(email = "") }
            loadMembers()
        }
    }

    fun removeMember(userId: String) {
        runOperation {
            removeFolderMemberUseCase(folderId, userId)
            loadMembers()
        }
    }

    fun onErrorShown() {
        _state.update { it.copy(error = null) }
    }

    private suspend fun loadMembers() {
        val members = getFolderMembersUseCase(folderId)
        _state.update { it.copy(members = members) }
    }

    /** Одна операция за раз: повторное нажатие «Добавить» во время запроса игнорируется. */
    private fun runOperation(block: suspend () -> Unit) {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: ShareException) {
                _state.update { it.copy(error = e.error.toMessage()) }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }
}

private fun ShareError.toMessage(): StringResource = when (this) {
    ShareError.NOT_OWNER -> Res.string.share_error_not_owner
    ShareError.USER_NOT_FOUND -> Res.string.share_error_user_not_found
    ShareError.CANNOT_SHARE_WITH_SELF -> Res.string.share_error_self
    ShareError.ALREADY_MEMBER -> Res.string.share_error_already_member
    ShareError.NETWORK -> Res.string.share_error_network
    ShareError.SERVER -> Res.string.share_error_server
}
