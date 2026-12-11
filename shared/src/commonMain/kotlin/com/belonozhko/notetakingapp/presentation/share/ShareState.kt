package com.belonozhko.notetakingapp.presentation.share

import com.belonozhko.notetakingapp.domain.model.FolderMember
import org.jetbrains.compose.resources.StringResource

data class ShareState(
    val email: String = "",
    val members: List<FolderMember> = emptyList(),
    val isLoading: Boolean = false,
    /** Ошибка совместного доступа: показывается в snackbar, введённый email остаётся. */
    val error: StringResource? = null
)
