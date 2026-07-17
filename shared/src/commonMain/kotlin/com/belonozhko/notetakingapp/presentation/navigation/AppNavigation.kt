package com.belonozhko.notetakingapp.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument


import com.belonozhko.notetakingapp.presentation.folder_list.FolderViewModel
import com.belonozhko.notetakingapp.presentation.note_list.NoteListViewModel
import com.belonozhko.notetakingapp.presentation.note_detail.NoteDetailViewModel


import com.belonozhko.notetakingapp.presentation.ui.note_detail.NoteDetailScreen


import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Main.route // Запускаем приложение с главного экрана
    ) {

        // 1. Экран Main (Список папок)
        composable(route = Screen.Main.route) {
            val viewModel = koinViewModel<FolderViewModel>()
            val state by viewModel.state.collectAsState()

            // TODO: Раскомментировать, когда напишем MainScreen
            /*
            MainScreen(
                state = state,
                onAddFolder = viewModel::addFolder,
                onDeleteFolder = viewModel::deleteFolder,
                onFolderClick = { folderId ->
                    // Переходим на экран Folder и передаем ID папки
                    navController.navigate(Screen.Folder.createRoute(folderId))
                }
            )
            */
        }

        // 2. Экран Folder (Список заметок в конкретной папке)
        composable(
            route = Screen.Folder.route,
            arguments = listOf(navArgument("folderId") { type = NavType.LongType })
        ) { backStackEntry ->
            val folderId = backStackEntry.savedStateHandle.get<Long>("folderId") ?: 0L

            // Koin создает ВьюМодель и прокидывает туда folderId
            val viewModel = koinViewModel<NoteListViewModel>(
                parameters = { parametersOf(folderId) }
            )
            val state by viewModel.state.collectAsState()

            // TODO: Раскомментировать, когда напишем FolderScreen
            /*
            FolderScreen(
                state = state,
                onNoteClick = { noteId ->
                    navController.navigate(Screen.NoteDetail.createRoute(folderId, noteId))
                },
                onCreateNoteClick = {
                    navController.navigate(Screen.NoteDetail.createRoute(folderId, null))
                },
                onBackClick = { navController.popBackStack() }
            )
            */
        }

        // 3. Экран NoteDetail (Редактор) — тут уже всё готово!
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

            NoteDetailScreen(
                state = state,
                onTitleChange = viewModel::onTitleChange,
                onContentChange = viewModel::onContentChange,
                onSaveClick = viewModel::saveNote,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}