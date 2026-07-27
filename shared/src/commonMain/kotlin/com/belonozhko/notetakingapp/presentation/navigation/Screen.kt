package com.belonozhko.notetakingapp.presentation.navigation

sealed class Screen(val route: String) {

    data object Onboarding : Screen("onboarding")


    data object Main : Screen("main")


    data object Folder : Screen("folder/{folderId}") {
        fun createRoute(folderId: Long) = "folder/$folderId"
    }


    data object NoteDetail : Screen("note_detail/{folderId}/{noteId}") {
        fun createRoute(folderId: Long, noteId: Long? = null): String {
            return "note_detail/$folderId/${noteId ?: -1L}"
        }
    }
}