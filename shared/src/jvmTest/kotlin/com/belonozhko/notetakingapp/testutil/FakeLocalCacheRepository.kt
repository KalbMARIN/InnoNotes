package com.belonozhko.notetakingapp.testutil

import com.belonozhko.notetakingapp.domain.repository.LocalCacheRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class FakeLocalCacheRepository(
    var owner: String? = null,
) : LocalCacheRepository {

    var clearCount = 0
        private set

    override suspend fun clearAll() {
        // Как настоящий suspend-вызов: в отменённой корутине бросает CancellationException.
        currentCoroutineContext().ensureActive()
        clearCount++
        owner = null
    }

    override suspend fun ownerId(): String? = owner

    override suspend fun setOwnerId(userId: String) {
        owner = userId
    }
}
