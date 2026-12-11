package com.belonozhko.notetakingapp.domain.usecase.auth

import com.belonozhko.notetakingapp.data.local.AppDatabase
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.data.repository.LocalCacheRepositoryImpl
import com.belonozhko.notetakingapp.testutil.FakeAuthRepository
import com.belonozhko.notetakingapp.testutil.createInMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EnsureCacheOwnerUseCaseTest {

    private lateinit var db: AppDatabase
    private lateinit var localCache: LocalCacheRepositoryImpl
    private val authRepository = FakeAuthRepository()
    private lateinit var ensureCacheOwner: EnsureCacheOwnerUseCase

    @BeforeTest
    fun setUp() {
        db = createInMemoryDatabase()
        localCache = LocalCacheRepositoryImpl(db.cacheDao())
        ensureCacheOwner = EnsureCacheOwnerUseCase(authRepository, localCache)
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    private suspend fun insertFolder() {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
    }

    private suspend fun folders() = db.folderDao().getAllFolders().first()

    @Test
    fun `different user clears cache`() = runTest {
        insertFolder()
        localCache.setOwnerId("u1")
        authRepository.currentUserId = "u2"

        ensureCacheOwner()

        assertTrue(folders().isEmpty())
        assertEquals("u2", localCache.ownerId())
    }

    @Test
    fun `user switch wipes data but remembers that someone signed in`() = runTest {
        insertFolder()
        localCache.setOwnerId("u1")
        authRepository.currentUserId = "u2"

        ensureCacheOwner()

        assertTrue(folders().isEmpty())
        assertTrue(localCache.hasSignedInBefore())
    }

    @Test
    fun `same user keeps cache`() = runTest {
        insertFolder()
        localCache.setOwnerId("u1")
        authRepository.currentUserId = "u1"

        ensureCacheOwner()

        assertEquals(1, folders().size)
        assertEquals("u1", localCache.ownerId())
    }

    @Test
    fun `unknown owner clears cache`() = runTest {
        insertFolder()
        authRepository.currentUserId = "u1"

        ensureCacheOwner()

        assertTrue(folders().isEmpty())
        assertEquals("u1", localCache.ownerId())
    }

    @Test
    fun `no signed-in user leaves cache untouched`() = runTest {
        insertFolder()
        localCache.setOwnerId("u1")
        authRepository.currentUserId = null

        ensureCacheOwner()

        assertEquals(1, folders().size)
        assertEquals("u1", localCache.ownerId())
    }
}
