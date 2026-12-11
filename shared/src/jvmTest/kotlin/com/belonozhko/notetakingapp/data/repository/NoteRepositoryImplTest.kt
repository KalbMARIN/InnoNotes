package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.AppDatabase
import com.belonozhko.notetakingapp.data.local.entity.BlockType
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteBlockEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.data.model.NoteDto
import com.belonozhko.notetakingapp.domain.exceptions.NoteDeleteException
import com.belonozhko.notetakingapp.domain.exceptions.NoteSaveException
import com.belonozhko.notetakingapp.domain.exceptions.NoteUnavailableException
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.model.NoteBlock
import com.belonozhko.notetakingapp.testutil.FakeNoteRemoteDataSource
import com.belonozhko.notetakingapp.testutil.createInMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NoteRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var remote: FakeNoteRemoteDataSource
    private lateinit var repository: NoteRepositoryImpl

    @BeforeTest
    fun setUp() = runTest {
        db = createInMemoryDatabase()
        db.folderDao().upsertFolder(FolderEntity(id = FOLDER, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        remote = FakeNoteRemoteDataSource()
        repository = NoteRepositoryImpl(db.noteDao(), remote)
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    @Test
    fun `syncNotes stores server notes with blocks`() = runTest {
        remote.notes = mutableListOf(serverNote(10, TEXT_BLOCK))

        val result = repository.syncNotes(FOLDER)

        assertTrue(result.isSuccess)
        val block = repository.getNoteById(10)!!.blocks.single()
        assertEquals("hi", (block as NoteBlock.Text).text)
    }

    @Test
    fun `syncNotes removes local notes missing on server`() = runTest {
        insertLocal(10)
        insertLocal(11)
        remote.notes = mutableListOf(serverNote(10, TEXT_BLOCK))

        repository.syncNotes(FOLDER)

        assertEquals(listOf(10L), repository.getNotesByFolder(FOLDER).first().map { it.id })
    }

    @Test
    fun `syncNotes skips unknown block types but keeps note`() = runTest {
        remote.notes = mutableListOf(
            serverNote(
                10,
                TEXT_BLOCK,
                """{"id":"b2","type":"VIDEO","content":"v","orderIndex":2.0}""",
                """{"oops":1}"""
            )
        )

        repository.syncNotes(FOLDER)

        assertEquals(1, repository.getNoteById(10)!!.blocks.size)
    }

    @Test
    fun `syncNotes failure keeps local notes`() = runTest {
        insertLocal(10)
        remote.failWith = RuntimeException("offline")

        val result = repository.syncNotes(FOLDER)

        assertTrue(result.isFailure)
        assertNotNull(repository.getNoteById(10))
    }

    @Test
    fun `insertNote new note saves with server id`() = runTest {
        remote.nextId = 42

        repository.insertNote(note(id = 0, title = "New"))

        assertEquals("New", repository.getNoteById(42)!!.title)
        assertEquals(1, repository.getNotesByFolder(FOLDER).first().size)
    }

    @Test
    fun `insertNote offline saves nothing and throws`() = runTest {
        remote.failWith = RuntimeException("offline")

        assertFailsWith<NoteSaveException> { repository.insertNote(note(id = 0, title = "New")) }

        assertTrue(repository.getNotesByFolder(FOLDER).first().isEmpty())
    }

    @Test
    fun `update of missing note throws NoteUnavailableException`() = runTest {
        insertLocal(10, title = "Old")
        remote.updateReturnsNull = true

        assertFailsWith<NoteUnavailableException> { repository.insertNote(note(id = 10, title = "New")) }

        assertEquals("Old", repository.getNoteById(10)!!.title)
    }

    @Test
    fun `deleteNoteById offline keeps note and throws`() = runTest {
        insertLocal(10)
        remote.failWith = RuntimeException("offline")

        assertFailsWith<NoteDeleteException> { repository.deleteNoteById(10) }

        assertNotNull(repository.getNoteById(10))
    }

    @Test
    fun `syncNotes replaces blocks of existing local note`() = runTest {
        insertLocal(10)
        db.noteDao().insertBlocks(
            listOf(NoteBlockEntity(id = "old", noteId = 10, type = BlockType.TEXT, content = "stale", orderIndex = 0.0))
        )
        remote.notes = mutableListOf(serverNote(10, TEXT_BLOCK))

        repository.syncNotes(FOLDER)

        assertEquals(listOf("b1"), repository.getNoteById(10)!!.blocks.map { it.id })
    }

    @Test
    fun `insertNote existing note updates Room with server version`() = runTest {
        insertLocal(10, title = "Old")

        repository.insertNote(note(id = 10, title = "New"))

        val saved = repository.getNoteById(10)!!
        assertEquals("New", saved.title)
        assertEquals("hi", (saved.blocks.single() as NoteBlock.Text).text)
        assertEquals(1, repository.getNotesByFolder(FOLDER).first().size)
        assertEquals(listOf(10L), remote.notes.map { it.id })
    }

    @Test
    fun `deleteNoteById removes note in cloud and Room`() = runTest {
        insertLocal(10)
        remote.notes = mutableListOf(serverNote(10, TEXT_BLOCK))

        repository.deleteNoteById(10)

        assertNull(repository.getNoteById(10))
        assertTrue(remote.notes.isEmpty())
    }

    @Test
    fun `syncNotes sets folder note count to the synced notes`() = runTest {
        remote.notes = mutableListOf(serverNote(10, TEXT_BLOCK), serverNote(11, TEXT_BLOCK))

        repository.syncNotes(FOLDER)

        assertEquals(2, folderNoteCount())
    }

    @Test
    fun `creating a note increases folder note count`() = runTest {
        repository.insertNote(note(id = 0, title = "New"))

        assertEquals(1, folderNoteCount())
    }

    @Test
    fun `updating a note keeps folder note count`() = runTest {
        remote.notes = mutableListOf(serverNote(10, TEXT_BLOCK))
        repository.syncNotes(FOLDER)

        repository.insertNote(note(id = 10, title = "Edited"))

        assertEquals(1, folderNoteCount())
    }

    @Test
    fun `deleting a note decreases folder note count`() = runTest {
        remote.notes = mutableListOf(serverNote(10, TEXT_BLOCK), serverNote(11, TEXT_BLOCK))
        repository.syncNotes(FOLDER)

        repository.deleteNoteById(10)

        assertEquals(1, folderNoteCount())
    }

    @Test
    fun `deleting a note missing in Room keeps folder note count`() = runTest {
        remote.notes = mutableListOf(serverNote(10, TEXT_BLOCK))
        repository.syncNotes(FOLDER)
        remote.notes += serverNote(99, TEXT_BLOCK)

        repository.deleteNoteById(99)

        assertEquals(1, folderNoteCount())
    }

    @Test
    fun `folder note count never goes below zero`() = runTest {
        insertLocal(10)

        repository.deleteNoteById(10)

        assertEquals(0, folderNoteCount())
    }

    private suspend fun folderNoteCount(): Int = db.folderDao().getFolderById(FOLDER)!!.noteCount

    private suspend fun insertLocal(id: Long, title: String = "N") {
        db.noteDao().insertNote(NoteEntity(id = id, folderId = FOLDER, title = title, createdAt = 0, updatedAt = 0))
    }

    private fun note(id: Long, title: String) = Note(
        id = id,
        folderId = FOLDER,
        title = title,
        blocks = listOf(NoteBlock.Text(id = "b1", noteId = id, orderIndex = 1.0, text = "hi")),
        createdAt = 0,
        updatedAt = 0
    )

    private fun serverNote(id: Long, vararg blocks: String) = NoteDto(
        id = id,
        createdAt = "2026-12-09T10:00:00Z",
        updatedAt = "2026-12-09T11:00:00Z",
        title = "Server $id",
        content = blocks.map { Json.parseToJsonElement(it) },
        folderId = FOLDER
    )

    private companion object {
        const val FOLDER = 1L
        const val TEXT_BLOCK = """{"id":"b1","type":"TEXT","content":"hi","orderIndex":1.0}"""
    }
}
