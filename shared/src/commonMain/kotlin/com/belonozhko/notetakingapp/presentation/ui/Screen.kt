package com.belonozhko.notetakingapp.presentation.ui

sealed class Screen {
    data object Onboarding : Screen()
    data object Main : Screen()
    data object FolderDetails : Screen()
}