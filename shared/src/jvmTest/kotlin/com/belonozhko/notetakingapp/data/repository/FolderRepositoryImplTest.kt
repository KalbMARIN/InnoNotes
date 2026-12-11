package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.AppDatabase
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.data.model.CountDto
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
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        db.noteDao().insertNote(NoteEntity(folderId = 1, title = "N", createdAt = 0, updatedAt = 0))
        remote.folders = listOf(FolderDto(id = 1, name = "Work", createdAt = "2026-12-01T10:00:00Z", userId = "u1"))
        repository.syncFolders()
        assertEquals(1, db.noteDao().getNotesByFolder(1).first().size)
    }

    @Test
    fun `syncFolders updates folder name from server`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Old", createdAt = 0, ownerId = "u1", memberCount = 0))
        remote.folders = listOf(FolderDto(id = 1, name = "New", userId = "u1"))
        repository.syncFolders()
        assertEquals("New", repository.getAllFolders().first().single().name)
    }

    @Test
    fun `syncFolders stores owner and member count`() = runTest {
        remote.folders = listOf(
            FolderDto(
                id = 1,
                name = "Work",
                createdAt = "2026-12-01T10:00:00Z",
                userId = "u1",
                members = listOf(CountDto(2)),
            )
        )

        assertTrue(repository.syncFolders().isSuccess)

        assertEquals(
            Folder(id = 1, name = "Work", createdAt = 1_796_119_200_000, ownerId = "u1", memberCount = 2),
            repository.getAllFolders().first().single()
        )
    }

    @Test
    fun `syncFolders removes folder missing on server together with its notes`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Mine", createdAt = 0, ownerId = "u1", memberCount = 0))
        db.folderDao().upsertFolder(FolderEntity(id = 2, name = "Revoked", createdAt = 0, ownerId = "u2", memberCount = 1))
        db.noteDao().insertNote(NoteEntity(folderId = 2, title = "N", createdAt = 0, updatedAt = 0))
        remote.folders = listOf(FolderDto(id = 1, name = "Mine", userId = "u1"))

        assertTrue(repository.syncFolders().isSuccess)

        assertEquals(listOf(1L), repository.getAllFolders().first().map { it.id })
        assertTrue(db.noteDao().getNotesByFolder(2).first().isEmpty())
    }

    @Test
    fun `syncFolders with empty server list clears cache`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        remote.folders = emptyList()

        assertTrue(repository.syncFolders().isSuccess)

        assertTrue(repository.getAllFolders().first().isEmpty())
    }

    @Test
    fun `syncFolders with folder lacking owner returns failure and keeps local data`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        remote.folders = listOf(FolderDto(id = 2, name = "Broken", userId = null))

        assertTrue(repository.syncFolders().isFailure)

        assertEquals(listOf(1L), repository.getAllFolders().first().map { it.id })
    }

    @Test
    fun `syncFolders failure returns failure and keeps local data`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        db.noteDao().insertNote(NoteEntity(folderId = 1, title = "N", createdAt = 0, updatedAt = 0))
        remote.failWith = RuntimeException("offline")

        val result = repository.syncFolders()

        assertEquals("offline", result.exceptionOrNull()?.message)
        assertEquals(listOf("Work"), repository.getAllFolders().first().map { it.name })
        assertEquals(1, db.noteDao().getNotesByFolder(1).first().size)
    }

    @Test
    fun `syncFolders rethrows cancellation as is`() = runTest {
        remote.failWith = CancellationException("cancelled")
        val error = assertFailsWith<CancellationException> { repository.syncFolders() }
        assertEquals("cancelled", error.message)
    }

    @Test
    fun `insertFolder saves folder with server id and owner`() = runTest {
        repository.insertFolder(Folder(id = 0, name = "Work", createdAt = 0, ownerId = "", memberCount = 0))
        val saved = repository.getAllFolders().first().single()
        assertEquals(100L, saved.id)
        assertEquals("Work", saved.name)
        assertEquals(FakeFolderRemoteDataSource.OWNER_ID, saved.ownerId)
        assertEquals(0, saved.memberCount)
    }

    @Test
    fun `insertFolder without server owner saves nothing and throws`() = runTest {
        remote.createResult = FolderDto(id = 5, name = "Work", userId = null)
        assertFailsWith<FolderSaveException> {
            repository.insertFolder(Folder(id = 0, name = "Work", createdAt = 0, ownerId = "", memberCount = 0))
        }
        assertTrue(repository.getAllFolders().first().isEmpty())
    }

    @Test
    fun `insertFolder failure saves nothing and throws`() = runTest {
        remote.failWith = RuntimeException("offline")
        assertFailsWith<FolderSaveException> {
            repository.insertFolder(Folder(id = 0, name = "Work", createdAt = 0, ownerId = "", memberCount = 0))
        }
        assertTrue(repository.getAllFolders().first().isEmpty())
    }

    @Test
    fun `insertFolder without server id saves nothing and throws`() = runTest {
        remote.createResult = FolderDto(id = null, name = "Work", userId = "u1")
        assertFailsWith<FolderSaveException> {
            repository.insertFolder(Folder(id = 0, name = "Work", createdAt = 0, ownerId = "", memberCount = 0))
        }
        assertTrue(repository.getAllFolders().first().isEmpty())
    }

    @Test
    fun `insertFolder rethrows cancellation as is`() = runTest {
        remote.failWith = CancellationException("cancelled")
        val error = assertFailsWith<CancellationException> {
            repository.insertFolder(Folder(id = 0, name = "Work", createdAt = 0, ownerId = "", memberCount = 0))
        }
        assertEquals("cancelled", error.message)
        assertTrue(repository.getAllFolders().first().isEmpty())
    }

    @Test
    fun `deleteFolderById removes folder`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        repository.deleteFolderById(1)
        assertTrue(repository.getAllFolders().first().isEmpty())
    }

    @Test
    fun `deleteFolderById failure keeps folder and notes and throws`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        db.noteDao().insertNote(NoteEntity(folderId = 1, title = "N", createdAt = 0, updatedAt = 0))
        remote.failWith = RuntimeException("offline")

        assertFailsWith<FolderDeleteException> { repository.deleteFolderById(1) }

        assertEquals(listOf("Work"), repository.getAllFolders().first().map { it.name })
        assertEquals(1, db.noteDao().getNotesByFolder(1).first().size)
    }

    @Test
    fun `deleteFolderById rethrows cancellation as is`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        remote.failWith = CancellationException("cancelled")

        val error = assertFailsWith<CancellationException> { repository.deleteFolderById(1) }

        assertEquals("cancelled", error.message)
        assertEquals(1, repository.getAllFolders().first().size)
    }

    @Test
    fun `syncFolders stores note count from server`() = runTest {
        remote.folders = listOf(
            FolderDto(id = 1, name = "Work", userId = "u1", notes = listOf(CountDto(5)))
        )

        assertTrue(repository.syncFolders().isSuccess)

        assertEquals(5, repository.getAllFolders().first().single().noteCount)
    }
}
