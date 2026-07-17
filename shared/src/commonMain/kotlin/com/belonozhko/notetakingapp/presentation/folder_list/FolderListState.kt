package com.belonozhko.notetakingapp.presentation.folder_list

import com.belonozhko.notetakingapp.presentation.model.FolderUiModel
import org.jetbrains.compose.resources.StringResource

data class FolderListState(
    val folders: List<FolderUiModel> = emptyList(),
    val errorMessage: StringResource? = null
)