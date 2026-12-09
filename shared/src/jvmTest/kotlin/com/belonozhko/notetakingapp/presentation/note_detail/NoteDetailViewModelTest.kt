package com.belonozhko.notetakingapp.presentation.note_detail

import com.belonozhko.notetakingapp.domain.exceptions.NoteSaveException
import com.belonozhko.notetakingapp.domain.exceptions.NoteUnavailableException
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.model.NoteBlock
import com.belonozhko.notetakingapp.domain.usecase.note.GetNoteByIdUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.InsertNoteUseCase
import com.belonozhko.notetakingapp.testutil.FakeNoteRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_note_save_failed
import notetakingapp.shared.generated.resources.error_note_unavailable
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NoteDetailViewModelTest {

    private val noteRepository = FakeNoteRepository()

    private val existingNote = Note(
        id = 7,
        folderId = 1,
        title = "Shopping",
        blocks = listOf(NoteBlock.Text(id = "b1", noteId = 7, orderIndex = 1.0, text = "Milk")),
        createdAt = 100,
        updatedAt = 100
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(noteId: Long?) = NoteDetailViewModel(
        getNoteByIdUseCase = GetNoteByIdUseCase(noteRepository),
        insertNoteUseCase = InsertNoteUseCase(noteRepository),
        folderId = 1,
        noteId = noteId
    )

    @Test
    fun `save offline shows error and stays on screen`() = runTest(UnconfinedTestDispatcher()) {
        noteRepository.notes.value = listOf(existingNote)
        noteRepository.insertFailWith = NoteSaveException(RuntimeException("offline"))
        val viewModel = createViewModel(noteId = 7)
        viewModel.onTitleChange("Shopping list")
        viewModel.updateTextBlock("b1", "Milk and bread")
        val stateBeforeSave = viewModel.state.value
        val effects = mutableListOf<NoteDetailEffect>()
        val collector = launch { viewModel.effect.collect { effects += it } }

        viewModel.saveNote()

        val state = viewModel.state.value
        assertEquals(Res.string.error_note_save_failed, state.saveError)
        assertTrue(effects.isEmpty())
        assertEquals(stateBeforeSave.title, state.title)
        assertEquals(stateBeforeSave.blocks, state.blocks)
        // Ошибка сохранения не подменяет ошибку пустого заголовка.
        assertNull(state.errorMessage)
        collector.cancel()
    }

    @Test
    fun `save of unavailable note shows unavailable error`() {
        noteRepository.notes.value = listOf(existingNote)
        noteRepository.insertFailWith = NoteUnavailableException()
        val viewModel = createViewModel(noteId = 7)

        viewModel.saveNote()

        assertEquals(Res.string.error_note_unavailable, viewModel.state.value.saveError)
    }

    @Test
    fun `save error is cleared after it is shown`() {
        noteRepository.insertFailWith = NoteSaveException(RuntimeException("offline"))
        val viewModel = createViewModel(noteId = null)
        viewModel.onTitleChange("New")
        viewModel.saveNote()

        viewModel.onSaveErrorShown()

        assertNull(viewModel.state.value.saveError)
    }

    @Test
    fun `cloud save error clears stale empty title error`() {
        noteRepository.insertFailWith = NoteSaveException(RuntimeException("offline"))
        val viewModel = createViewModel(noteId = null)
        viewModel.saveNote() // пустой заголовок
        viewModel.onTitleChange("New")

        viewModel.saveNote()

        assertNull(viewModel.state.value.errorMessage)
        assertEquals(Res.string.error_note_save_failed, viewModel.state.value.saveError)
    }

    @Test
    fun `second save while first is in flight is ignored`() = runTest(UnconfinedTestDispatcher()) {
        val gate = CompletableDeferred<Unit>()
        noteRepository.insertGate = gate
        val viewModel = createViewModel(noteId = null)
        viewModel.onTitleChange("New")
        val effects = mutableListOf<NoteDetailEffect>()
        val collector = launch { viewModel.effect.collect { effects += it } }

        viewModel.saveNote()
        assertTrue(viewModel.state.value.isSaving)
        viewModel.saveNote()
        gate.complete(Unit)

        assertEquals(1, noteRepository.insertCalls)
        assertEquals(listOf<NoteDetailEffect>(NoteDetailEffect.NavigateBack), effects)
        assertFalse(viewModel.state.value.isSaving)
        collector.cancel()
    }

    @Test
    fun `save failure resets saving flag`() {
        noteRepository.insertFailWith = NoteSaveException(RuntimeException("offline"))
        val viewModel = createViewModel(noteId = null)
        viewModel.onTitleChange("New")

        viewModel.saveNote()

        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun `successful save navigates back`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = createViewModel(noteId = null)
        viewModel.onTitleChange("New")
        val effects = mutableListOf<NoteDetailEffect>()
        val collector = launch { viewModel.effect.collect { effects += it } }

        viewModel.saveNote()

        assertEquals(listOf<NoteDetailEffect>(NoteDetailEffect.NavigateBack), effects)
        assertNull(viewModel.state.value.saveError)
        collector.cancel()
    }
}
