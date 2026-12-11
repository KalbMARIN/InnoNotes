package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.AppDatabase
import com.belonozhko.notetakingapp.data.local.entity.BlockType
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteBlockEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.testutil.createInMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalCacheRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: LocalCacheRepositoryImpl

    @BeforeTest
    fun setUp() {
        db = createInMemoryDatabase()
        repository = LocalCacheRepositoryImpl(db.cacheDao())
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    @Test
    fun `clearAll removes folders notes and blocks`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        db.noteDao().insertNote(NoteEntity(id = 10, folderId = 1, title = "N", createdAt = 0, updatedAt = 0))
        db.noteDao().insertBlocks(
            listOf(NoteBlockEntity(id = "b1", noteId = 10, type = BlockType.TEXT, content = "hi", orderIndex = 0.0))
        )
        repository.setOwnerId("u1")

        repository.clearAll()

        assertTrue(db.folderDao().getAllFolders().first().isEmpty())
        assertNull(db.noteDao().getNoteWithBlocksById(10))
        assertNull(repository.ownerId())
        // Блоки ушли каскадом: заметка с тем же id после очистки создаётся без старых блоков.
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        db.noteDao().insertNote(NoteEntity(id = 10, folderId = 1, title = "N", createdAt = 0, updatedAt = 0))
        assertTrue(db.noteDao().getNoteWithBlocksById(10)!!.blocks.isEmpty())
    }

    @Test
    fun `nobody has signed in on a fresh device`() = runTest {
        assertFalse(repository.hasSignedInBefore())
    }

    @Test
    fun `clearAll keeps the signed-in marker`() = runTest {
        // После выхода из аккаунта нужно показать экран входа, а не онбординг,
        // поэтому отметка «здесь уже входили» переживает очистку кэша.
        repository.markSignedIn()
        repository.setOwnerId("u1")

        repository.clearAll()

        assertTrue(repository.hasSignedInBefore())
        assertNull(repository.ownerId())
    }

    @Test
    fun `setOwnerId overwrites previous owner`() = runTest {
        repository.setOwnerId("u1")
        repository.setOwnerId("u2")
        assertEquals("u2", repository.ownerId())
    }
}
