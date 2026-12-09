package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.AppDatabase
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.data.model.FolderDto
import com.belonozhko.notetakingapp.domain.exceptions.FolderDeleteException
import com.belonozhko.notetakingapp.domain.exceptions.FolderSaveException
import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.testutil.FakeFolderRemoteDataSource
import com.belonozhko.notetakingapp.testutil.createInMemoryDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FolderRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var remote: FakeFolderRemoteDataSource
    private lateinit var repository: FolderRepositoryImpl

    @BeforeTest
    fun setUp() {
        db = createInMemoryDatabase()
        remote = FakeFolderRemoteDataSource()
        repository = FolderRepositoryImpl(db.folderDao(), remote)
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    @Test
    fun `syncFolders keeps notes of already synced folder`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0))
        db.noteDao().insertNote(NoteEntity(folderId = 1, title = "N", createdAt = 0, updatedAt = 0))
        remote.folders = listOf(FolderDto(id = 1, name = "Work", createdAt = "2026-12-01T10:00:00Z"))
        repository.syncFolders()
        assertEquals(1, db.noteDao().getNotesByFolder(1).first().size)
    }

    @Test
    fun `syncFolders updates folder name from server`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Old", createdAt = 0))
        remote.folders = listOf(FolderDto(id = 1, name = "New"))
        repository.syncFolders()
        assertEquals("New", repository.getAllFolders().first().single().name)
    }

    @Test
    fun `syncFolders failure keeps local data`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0))
        remote.failWith = RuntimeException("offline")
        repository.syncFolders()
        assertEquals(listOf("Work"), repository.getAllFolders().first().map { it.name })
    }

    @Test
    fun `insertFolder saves folder with server id`() = runTest {
        repository.insertFolder(Folder(id = 0, name = "Work", createdAt = 0))
        val saved = repository.getAllFolders().first().single()
        assertEquals(100L, saved.id)
        assertEquals("Work", saved.name)
    }

    @Test
    fun `insertFolder failure saves nothing and throws`() = runTest {
        remote.failWith = RuntimeException("offline")
        assertFailsWith<FolderSaveException> {
            repository.insertFolder(Folder(id = 0, name = "Work", createdAt = 0))
        }
        assertTrue(repository.getAllFolders().first().isEmpty())
    }

    @Test
    fun `insertFolder without server id saves nothing and throws`() = runTest {
        remote.createResult = FolderDto(id = null, name = "Work")
        assertFailsWith<FolderSaveException> {
            repository.insertFolder(Folder(id = 0, name = "Work", createdAt = 0))
        }
        assertTrue(repository.getAllFolders().first().isEmpty())
    }

    @Test
    fun `insertFolder rethrows cancellation as is`() = runTest {
        remote.failWith = CancellationException("cancelled")
        val error = assertFailsWith<CancellationException> {
            repository.insertFolder(Folder(id = 0, name = "Work", createdAt = 0))
        }
        assertEquals("cancelled", error.message)
        assertTrue(repository.getAllFolders().first().isEmpty())
    }

    @Test
    fun `deleteFolderById removes folder`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0))
        repository.deleteFolderById(1)
        assertTrue(repository.getAllFolders().first().isEmpty())
    }

    @Test
    fun `deleteFolderById failure keeps folder and notes and throws`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0))
        db.noteDao().insertNote(NoteEntity(folderId = 1, title = "N", createdAt = 0, updatedAt = 0))
        remote.failWith = RuntimeException("offline")

        assertFailsWith<FolderDeleteException> { repository.deleteFolderById(1) }

        assertEquals(listOf("Work"), repository.getAllFolders().first().map { it.name })
        assertEquals(1, db.noteDao().getNotesByFolder(1).first().size)
    }

    @Test
    fun `deleteFolderById rethrows cancellation as is`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0))
        remote.failWith = CancellationException("cancelled")

        val error = assertFailsWith<CancellationException> { repository.deleteFolderById(1) }

        assertEquals("cancelled", error.message)
        assertEquals(1, repository.getAllFolders().first().size)
    }
}
