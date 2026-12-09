package com.belonozhko.notetakingapp.presentation.ui.main

import com.belonozhko.notetakingapp.domain.exceptions.FolderSaveException
import com.belonozhko.notetakingapp.domain.usecase.auth.SignOutUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.DeleteFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.GetFoldersUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.InsertFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.SyncFoldersUseCase
import com.belonozhko.notetakingapp.testutil.FakeAuthRepository
import com.belonozhko.notetakingapp.testutil.FakeFolderRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_folder_save_failed
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val folderRepository = FakeFolderRepository()
    private val authRepository = FakeAuthRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = MainViewModel(
        getFoldersUseCase = GetFoldersUseCase(folderRepository),
        insertFolderUseCase = InsertFolderUseCase(folderRepository),
        deleteFolderUseCase = DeleteFolderUseCase(folderRepository),
        signOutUseCase = SignOutUseCase(authRepository),
        syncFoldersUseCase = SyncFoldersUseCase(folderRepository),
    )

    @Test
    fun `addFolder failure shows error and keeps dialog open`() {
        folderRepository.insertFailWith = FolderSaveException(RuntimeException("offline"))
        val viewModel = createViewModel()
        viewModel.onAddDialogVisibilityChange(true)
        viewModel.onNewFolderNameChange("Work")

        viewModel.addFolder()

        val state = viewModel.state.value
        assertEquals(Res.string.error_folder_save_failed, state.errorMessage)
        assertTrue(state.showAddDialog)
        assertEquals("Work", state.newFolderName)
    }

    @Test
    fun `closing add dialog clears folder save error`() {
        folderRepository.insertFailWith = FolderSaveException(RuntimeException("offline"))
        val viewModel = createViewModel()
        viewModel.onAddDialogVisibilityChange(true)
        viewModel.onNewFolderNameChange("Work")
        viewModel.addFolder()

        viewModel.onAddDialogVisibilityChange(false)
        viewModel.onAddDialogVisibilityChange(true)

        assertNull(viewModel.state.value.errorMessage)
    }
}
