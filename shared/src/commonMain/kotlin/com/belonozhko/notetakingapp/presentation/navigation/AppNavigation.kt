package com.belonozhko.notetakingapp.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.belonozhko.notetakingapp.presentation.RootViewModel
import com.belonozhko.notetakingapp.presentation.auth.AuthScreen
import com.belonozhko.notetakingapp.presentation.auth.AuthViewModel
import com.belonozhko.notetakingapp.presentation.note_detail.NoteDetailEffect


import com.belonozhko.notetakingapp.presentation.ui.main.MainViewModel
import com.belonozhko.notetakingapp.presentation.note_list.NoteListViewModel
import com.belonozhko.notetakingapp.presentation.note_detail.NoteDetailViewModel
import com.belonozhko.notetakingapp.presentation.ui.folder.FolderScreen
import com.belonozhko.notetakingapp.presentation.ui.main.MainScreen
import com.belonozhko.notetakingapp.presentation.share.ShareViewModel
import com.belonozhko.notetakingapp.presentation.ui.share.ShareScreen


import com.belonozhko.notetakingapp.presentation.ui.note_detail.NoteDetailScreen
import com.belonozhko.notetakingapp.presentation.ui.onboarding.OnboardingScreen


import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
    val rootViewModel = koinViewModel<RootViewModel>()
    // Стартовый экран выбирает RootViewModel: главный, вход или онбординг.
    // При выходе из аккаунта он меняется, и NavHost пересоздаёт граф уже с экраном входа,
    // поэтому переходы «вслепую» из эффектов здесь не нужны.
    val startScreen by rootViewModel.startRoute.collectAsState()
    val navController = rememberNavController()

    // Пока SDK читает токен из защищённого хранилища, показываем индикатор загрузки
    val route = startScreen ?: run {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    NavHost(
        navController = navController,
        startDestination = route
    ) {
        composable(route = Screen.Onboarding.route) {
            OnboardingScreen(
                onContinueClicked = {
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(route = Screen.Auth.route) {
            val viewModel = koinViewModel<AuthViewModel>()

            AuthScreen(
                viewModel = viewModel,
                onAuthSuccess = {
                    // При успешном входе переходим на Main и очищаем Auth из стека
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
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
                onFolderNameChange = viewModel::onNewFolderNameChange,
                onSignOutClick = viewModel::signOut,
                onDeleteErrorShown = viewModel::onDeleteErrorShown,
                onRefresh = viewModel::refresh,
                onRefreshErrorShown = viewModel::onRefreshErrorShown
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
                onShareClick = {
                    navController.navigate(Screen.Share.createRoute(folderId))
                },
                onBackClick = { navController.popBackStack() },
                onRefresh = viewModel::refresh,
                onRefreshErrorShown = viewModel::onRefreshErrorShown
            )
        }

        composable(
            route = Screen.Share.route,
            arguments = listOf(navArgument("folderId") { type = NavType.LongType })
        ) { backStackEntry ->
            val folderId = backStackEntry.savedStateHandle.get<Long>("folderId") ?: 0L

            val viewModel = koinViewModel<ShareViewModel>(
                parameters = { parametersOf(folderId) }
            )
            val state by viewModel.state.collectAsState()

            ShareScreen(
                state = state,
                onBackClick = { navController.popBackStack() },
                onEmailChange = viewModel::onEmailChange,
                onShareClick = viewModel::share,
                onRemoveMember = viewModel::removeMember,
                onErrorShown = viewModel::onErrorShown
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
                onAddImageBlock = viewModel::addImageBlock,
                onDeleteBlock = viewModel::removeBlock,
                onSaveClick = viewModel::saveNote,
                onBackClick = { navController.popBackStack() },
                onSaveErrorShown = viewModel::onSaveErrorShown
            )
        }
    }
}