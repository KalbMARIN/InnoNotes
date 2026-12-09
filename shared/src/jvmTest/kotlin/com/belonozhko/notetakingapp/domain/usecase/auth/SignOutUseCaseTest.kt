package com.belonozhko.notetakingapp.domain.usecase.auth

import com.belonozhko.notetakingapp.data.local.AppDatabase
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.data.repository.LocalCacheRepositoryImpl
import com.belonozhko.notetakingapp.testutil.FakeAuthRepository
import com.belonozhko.notetakingapp.testutil.FakeLocalCacheRepository
import com.belonozhko.notetakingapp.testutil.createInMemoryDatabase
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SignOutUseCaseTest {

    private lateinit var db: AppDatabase
    private lateinit var localCache: LocalCacheRepositoryImpl
    private val authRepository = FakeAuthRepository()

    @BeforeTest
    fun setUp() {
        db = createInMemoryDatabase()
        localCache = LocalCacheRepositoryImpl(db.cacheDao())
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    @Test
    fun `signOut clears cache even when server sign-out fails`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))
        localCache.setOwnerId("u1")
        val error = RuntimeException("offline")
        authRepository.signOutResult = Result.failure(error)

        val result = SignOutUseCase(authRepository, localCache)()

        assertTrue(db.folderDao().getAllFolders().first().isEmpty())
        assertNull(localCache.ownerId())
        assertEquals(error, result.exceptionOrNull())
    }

    @Test
    fun `signOut clears cache and returns success`() = runTest {
        db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0, ownerId = "u1", memberCount = 0))

        val result = SignOutUseCase(authRepository, localCache)()

        assertTrue(db.folderDao().getAllFolders().first().isEmpty())
        assertTrue(result.isSuccess)
    }

    @Test
    fun `signOut clears cache even when caller scope is cancelled during sign-out`() = runTest {
        val cache = FakeLocalCacheRepository(owner = "u1")
        // Supabase выставляет NotAuthenticated внутри signOut(), навигация закрывает экран
        // и отменяет viewModelScope, в котором идёт выход.
        authRepository.onSignOut = { currentCoroutineContext().cancel() }

        launch { SignOutUseCase(authRepository, cache)() }.join()

        assertEquals(1, cache.clearCount)
    }
}
