package com.belonozhko.notetakingapp.testutil

import com.belonozhko.notetakingapp.domain.repository.LocalCacheRepository

class FakeLocalCacheRepository(
    var owner: String? = null,
) : LocalCacheRepository {

    var clearCount = 0
        private set

    override suspend fun clearAll() {
        clearCount++
        owner = null
    }

    override suspend fun ownerId(): String? = owner

    override suspend fun setOwnerId(userId: String) {
        owner = userId
    }
}
