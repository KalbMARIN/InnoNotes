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

    @Test
    fun `adding an image adds an empty text block after it to keep writing`() {
        val viewModel = createViewModel(noteId = null)
        val firstText = viewModel.state.value.blocks.single()
        viewModel.updateTextBlock(firstText.id, "Intro")

        viewModel.addImageBlock("file:///pic.jpg")

        val blocks = viewModel.state.value.blocks
        assertEquals(3, blocks.size)
        assertEquals("Intro", (blocks[0] as NoteBlock.Text).text)
        assertTrue(blocks[1] is NoteBlock.Image)
        assertEquals("", (blocks[2] as NoteBlock.Text).text)
    }

    @Test
    fun `image added after an empty paragraph takes its place`() {
        val viewModel = createViewModel(noteId = null)

        viewModel.addImageBlock("file:///pic.jpg")

        val blocks = viewModel.state.value.blocks
        assertEquals(2, blocks.size)
        assertTrue(blocks[0] is NoteBlock.Image)
        assertEquals("", (blocks[1] as NoteBlock.Text).text)
    }

    @Test
    fun `loaded note ending with an image gets an empty text block to type into`() {
        noteRepository.notes.value = listOf(
            existingNote.copy(
                blocks = existingNote.blocks + NoteBlock.Image(id = "b2", noteId = 7, orderIndex = 2.0, imageUrl = "file:///pic.jpg")
            )
        )

        val viewModel = createViewModel(noteId = 7)

        val blocks = viewModel.state.value.blocks
        assertEquals(3, blocks.size)
        assertEquals("", (blocks.last() as NoteBlock.Text).text)
    }

    @Test
    fun `loaded note ending with text is shown as is`() {
        noteRepository.notes.value = listOf(existingNote)

        val viewModel = createViewModel(noteId = 7)

        assertEquals(existingNote.blocks, viewModel.state.value.blocks)
    }

    @Test
    fun `loaded note exposes its modification time`() {
        noteRepository.notes.value = listOf(existingNote.copy(updatedAt = 12345))

        val viewModel = createViewModel(noteId = 7)

        assertEquals(12345L, viewModel.state.value.updatedAt)
    }

    @Test
    fun `blank text blocks are not saved`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = createViewModel(noteId = null)
        viewModel.onTitleChange("Trip")
        val firstText = viewModel.state.value.blocks.single()
        viewModel.updateTextBlock(firstText.id, "Pack bags")
        viewModel.addImageBlock("file:///pic.jpg")

        viewModel.saveNote()

        val saved = noteRepository.notes.value.single().blocks
        assertEquals(2, saved.size)
        assertEquals("Pack bags", (saved[0] as NoteBlock.Text).text)
        assertTrue(saved[1] is NoteBlock.Image)
    }

    @Test
    fun `loaded note with two images in a row gets a paragraph between them`() {
        noteRepository.notes.value = listOf(
            existingNote.copy(
                blocks = listOf(
                    NoteBlock.Image(id = "i1", noteId = 7, orderIndex = 1.0, imageUrl = "file:///a.jpg"),
                    NoteBlock.Image(id = "i2", noteId = 7, orderIndex = 2.0, imageUrl = "file:///b.jpg"),
                )
            )
        )

        val viewModel = createViewModel(noteId = 7)

        val blocks = viewModel.state.value.blocks
        assertEquals(listOf("i1", null, "i2", null), blocks.map { if (it is NoteBlock.Image) it.id else null })
        val between = blocks[1]
        assertTrue(between.orderIndex > 1.0 && between.orderIndex < 2.0)
    }

    @Test
    fun `removing an image that separated two images keeps a paragraph between the rest`() {
        val viewModel = createViewModel(noteId = null)
        viewModel.addImageBlock("file:///a.jpg")
        viewModel.addImageBlock("file:///b.jpg")
        viewModel.addImageBlock("file:///c.jpg")
        val middle = viewModel.state.value.blocks.filterIsInstance<NoteBlock.Image>()[1]

        viewModel.removeBlock(middle.id)

        val blocks = viewModel.state.value.blocks
        blocks.zipWithNext().forEach { (first, second) ->
            assertFalse(first is NoteBlock.Image && second is NoteBlock.Image)
        }
        assertTrue(blocks.last() is NoteBlock.Text)
    }

    @Test
    fun `new note shows the moment it was opened as its date`() {
        val before = System.currentTimeMillis()

        val viewModel = createViewModel(noteId = null)

        val shownAt = viewModel.state.value.updatedAt
        assertTrue(shownAt != null && shownAt >= before && shownAt <= System.currentTimeMillis())
    }
}
