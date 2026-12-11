package com.belonozhko.notetakingapp.presentation.ui.main

import com.belonozhko.notetakingapp.domain.exceptions.FolderDeleteException
import com.belonozhko.notetakingapp.domain.exceptions.FolderSaveException
import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.domain.usecase.auth.GetCurrentUserIdUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.SignOutUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.DeleteFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.GetFoldersUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.InsertFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.SyncFoldersUseCase
import com.belonozhko.notetakingapp.testutil.FakeAuthRepository
import com.belonozhko.notetakingapp.testutil.FakeLocalCacheRepository
import com.belonozhko.notetakingapp.testutil.FakeFolderRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_folder_delete_failed
import notetakingapp.shared.generated.resources.error_folder_save_failed
import notetakingapp.shared.generated.resources.error_refresh_failed
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val folderRepository = FakeFolderRepository()
    private val authRepository = FakeAuthRepository(currentUserId = "u1")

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
        signOutUseCase = SignOutUseCase(authRepository, FakeLocalCacheRepository()),
        syncFoldersUseCase = SyncFoldersUseCase(folderRepository),
        getCurrentUserIdUseCase = GetCurrentUserIdUseCase(authRepository),
    )

    private fun folder(id: Long, ownerId: String, memberCount: Int = 0) =
        Folder(id = id, name = "Folder $id", createdAt = 0, ownerId = ownerId, memberCount = memberCount)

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

    @Test
    fun `deleteFolder failure shows delete error and keeps folder`() {
        folderRepository.folders.value = listOf(Folder(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        folderRepository.deleteFailWith = FolderDeleteException(RuntimeException("offline"))
        val viewModel = createViewModel()

        viewModel.deleteFolder(1)

        val state = viewModel.state.value
        assertEquals(Res.string.error_folder_delete_failed, state.deleteErrorMessage)
        assertEquals(listOf(1L), state.folders.map { it.id })
    }

    @Test
    fun `delete error is cleared after it is shown`() {
        folderRepository.folders.value = listOf(Folder(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        folderRepository.deleteFailWith = FolderDeleteException(RuntimeException("offline"))
        val viewModel = createViewModel()
        viewModel.deleteFolder(1)

        viewModel.onDeleteErrorShown()

        assertNull(viewModel.state.value.deleteErrorMessage)
    }

    @Test
    fun `deleteFolder success removes folder without error`() {
        folderRepository.folders.value = listOf(Folder(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        val viewModel = createViewModel()

        viewModel.deleteFolder(1)

        val state = viewModel.state.value
        assertTrue(state.folders.isEmpty())
        assertNull(state.deleteErrorMessage)
    }

    @Test
    fun `main refresh failure shows error`() {
        folderRepository.syncResult = Result.failure(RuntimeException("offline"))

        val viewModel = createViewModel()

        val state = viewModel.state.value
        assertEquals(Res.string.error_refresh_failed, state.refreshError)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `main refresh error is cleared after it is shown`() {
        folderRepository.syncResult = Result.failure(RuntimeException("offline"))
        val viewModel = createViewModel()

        viewModel.onRefreshErrorShown()

        assertNull(viewModel.state.value.refreshError)
    }

    @Test
    fun `shared folder shows badge for member`() {
        authRepository.currentUserId = "u2"
        folderRepository.folders.value = listOf(folder(1, ownerId = "u1"))

        val folder = createViewModel().state.value.folders.single()

        assertTrue(folder.isShared)
        assertFalse(folder.isOwner)
    }

    @Test
    fun `own folder with members shows badge`() {
        folderRepository.folders.value = listOf(folder(1, ownerId = "u1", memberCount = 1))

        val folder = createViewModel().state.value.folders.single()

        assertTrue(folder.isShared)
        assertTrue(folder.isOwner)
    }

    @Test
    fun `own folder without members has no badge`() {
        folderRepository.folders.value = listOf(folder(1, ownerId = "u1"))

        val folder = createViewModel().state.value.folders.single()

        assertFalse(folder.isShared)
        assertTrue(folder.isOwner)
    }

    @Test
    fun `member cannot delete shared folder`() {
        authRepository.currentUserId = "u2"
        folderRepository.folders.value = listOf(folder(1, ownerId = "u1"))
        val viewModel = createViewModel()

        assertFalse(viewModel.state.value.folders.single().isOwner)
        viewModel.deleteFolder(1)

        assertEquals(listOf(1L), folderRepository.folders.value.map { it.id })
        assertEquals(listOf(1L), viewModel.state.value.folders.map { it.id })
        assertNull(viewModel.state.value.deleteErrorMessage)
    }

    @Test
    fun `empty hint is hidden until the first sync finishes`() {
        val gate = CompletableDeferred<Unit>()
        folderRepository.syncGate = gate

        val viewModel = createViewModel()
        assertFalse(viewModel.state.value.showEmptyState)

        gate.complete(Unit)
        assertTrue(viewModel.state.value.showEmptyState)
    }

    @Test
    fun `empty hint stays on screen during pull to refresh`() {
        val viewModel = createViewModel()
        folderRepository.syncGate = CompletableDeferred()

        viewModel.refresh()

        assertTrue(viewModel.state.value.isRefreshing)
        assertTrue(viewModel.state.value.showEmptyState)
    }

    @Test
    fun `no empty hint when there are folders`() {
        folderRepository.folders.value = listOf(folder(id = 1, ownerId = "u1"))

        val viewModel = createViewModel()

        assertFalse(viewModel.state.value.showEmptyState)
    }
}
