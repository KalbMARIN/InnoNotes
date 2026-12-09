package com.belonozhko.notetakingapp.presentation.note_list

import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.usecase.auth.GetCurrentUserIdUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.GetFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.DeleteNoteUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.GetNotesByFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.InsertNoteUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.SyncNotesUseCase
import com.belonozhko.notetakingapp.testutil.FakeAuthRepository
import com.belonozhko.notetakingapp.testutil.FakeFolderRepository
import com.belonozhko.notetakingapp.testutil.FakeNoteRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_refresh_failed
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NoteListViewModelTest {

    private val noteRepository = FakeNoteRepository()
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

    private fun createViewModel() = NoteListViewModel(
        getNotesByFolderUseCase = GetNotesByFolderUseCase(noteRepository),
        insertNoteUseCase = InsertNoteUseCase(noteRepository),
        deleteNoteUseCase = DeleteNoteUseCase(noteRepository),
        syncNotesUseCase = SyncNotesUseCase(noteRepository),
        getFolderUseCase = GetFolderUseCase(folderRepository),
        getCurrentUserIdUseCase = GetCurrentUserIdUseCase(authRepository),
        folderId = 1
    )

    private fun note(id: Long) = Note(
        id = id, folderId = 1, title = "Note $id", blocks = emptyList(), createdAt = 0, updatedAt = 0
    )

    @Test
    fun `refresh failure shows error and keeps notes`() {
        noteRepository.notes.value = listOf(note(1), note(2))
        noteRepository.syncResult = Result.failure(RuntimeException("offline"))

        val viewModel = createViewModel()

        val state = viewModel.state.value
        assertEquals(Res.string.error_refresh_failed, state.refreshError)
        assertEquals(listOf(1L, 2L), state.notes.map { it.id })
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `refresh syncs notes of the folder on start and on gesture`() {
        val viewModel = createViewModel()

        viewModel.refresh()

        assertEquals(listOf(1L, 1L), noteRepository.syncedFolderIds)
        assertNull(viewModel.state.value.refreshError)
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test
    fun `refresh while refreshing does not sync twice`() {
        val gate = CompletableDeferred<Unit>()
        noteRepository.syncGate = gate
        val viewModel = createViewModel() // refresh из init ждёт gate

        assertTrue(viewModel.state.value.isRefreshing)
        viewModel.refresh()
        gate.complete(Unit)

        assertEquals(listOf(1L), noteRepository.syncedFolderIds)
        assertFalse(viewModel.state.value.isRefreshing)
    }

    @Test
    fun `refresh error is cleared after it is shown`() {
        noteRepository.syncResult = Result.failure(RuntimeException("offline"))
        val viewModel = createViewModel()

        viewModel.onRefreshErrorShown()

        assertNull(viewModel.state.value.refreshError)
    }

    @Test
    fun `only owner can share`() {
        folderRepository.folders.value = listOf(
            Folder(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0)
        )

        val ownerState = createViewModel().state.value
        assertEquals("Work", ownerState.folderName)
        assertTrue(ownerState.canShare)

        authRepository.currentUserId = "u2"
        val memberState = createViewModel().state.value
        assertEquals("Work", memberState.folderName)
        assertFalse(memberState.canShare)
    }

    @Test
    fun `missing folder cannot be shared`() {
        val state = createViewModel().state.value

        assertEquals("", state.folderName)
        assertFalse(state.canShare)
    }
}
