package com.belonozhko.notetakingapp.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.belonozhko.notetakingapp.presentation.note_detail.NoteDetailEffect


import com.belonozhko.notetakingapp.presentation.ui.main.MainViewModel
import com.belonozhko.notetakingapp.presentation.note_list.NoteListViewModel
import com.belonozhko.notetakingapp.presentation.note_detail.NoteDetailViewModel
import com.belonozhko.notetakingapp.presentation.ui.folder.FolderScreen
import com.belonozhko.notetakingapp.presentation.ui.main.MainScreen


import com.belonozhko.notetakingapp.presentation.ui.note_detail.NoteDetailScreen
import com.belonozhko.notetakingapp.presentation.ui.onboarding.OnboardingScreen


import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Onboarding.route
    ) {
        composable(route = Screen.Onboarding.route) {
            OnboardingScreen(
                onContinueClicked = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(route = Screen.Main.route) {
            val viewModel = koinViewModel<MainViewModel>()
            val state by viewModel.state.collectAsState()


            MainScreen(
                state = state,
                onFolderClick = { folderId ->
                    navController.navigate(Screen.Folder.createRoute(folderId))
                },
                onAddFolderClick = viewModel::addFolder,
                onDialogVisibilityChange = viewModel::onAddDialogVisibilityChange,
                onFolderNameChange = viewModel::onNewFolderNameChange
            )
        }

        composable(
            route = Screen.Folder.route,
            arguments = listOf(navArgument("folderId") { type = NavType.LongType })
        ) { backStackEntry ->
            val folderId = backStackEntry.savedStateHandle.get<Long>("folderId") ?: 0L

            val viewModel = koinViewModel<NoteListViewModel>(
                parameters = { parametersOf(folderId) }
            )
            val state by viewModel.state.collectAsState()


            FolderScreen(
                state = state,
                onNoteClick = { noteId ->
                    navController.navigate(Screen.NoteDetail.createRoute(folderId, noteId))
                },
                onAddNoteClick = {
                    navController.navigate(Screen.NoteDetail.createRoute(folderId, -1L))
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.NoteDetail.route,
            arguments = listOf(
                navArgument("folderId") { type = NavType.LongType },
                navArgument("noteId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val folderId = backStackEntry.savedStateHandle.get<Long>("folderId") ?: 0L
            val noteIdArg = backStackEntry.savedStateHandle.get<Long>("noteId") ?: -1L

            val noteId = if (noteIdArg == -1L) null else noteIdArg

            val viewModel = koinViewModel<NoteDetailViewModel>(
                parameters = { parametersOf(folderId, noteId) }
            )
            val state by viewModel.state.collectAsState()

            LaunchedEffect(Unit) {
                viewModel.effect.collect { effect ->
                    when (effect) {
                        NoteDetailEffect.NavigateBack -> navController.popBackStack()
                    }
                }
            }

            NoteDetailScreen(
                state = state,
                onTitleChange = viewModel::onTitleChange,
                onBlockTextChange = viewModel::updateTextBlock,
                onAddTextBlock = viewModel::addTextBlock,
                onAddImageBlock = viewModel::addImageBlock,
                onDeleteBlock = viewModel::removeBlock,
                onSaveClick = viewModel::saveNote,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}