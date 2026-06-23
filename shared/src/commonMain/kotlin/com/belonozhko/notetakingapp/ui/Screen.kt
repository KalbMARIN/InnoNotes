package com.belonozhko.notetakingapp.ui

sealed class Screen {
    data object Onboarding : Screen()
    data object Main : Screen()
    data object FolderDetails : Screen()
}