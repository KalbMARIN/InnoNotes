package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.dao.CacheDao
import com.belonozhko.notetakingapp.data.local.entity.CacheMetaEntity
import com.belonozhko.notetakingapp.domain.repository.LocalCacheRepository

class LocalCacheRepositoryImpl(
    private val cacheDao: CacheDao
) : LocalCacheRepository {

    override suspend fun clearAll() = cacheDao.clearAll()

    override suspend fun ownerId(): String? = cacheDao.getValue(OWNER_USER_ID_KEY)

    override suspend fun setOwnerId(userId: String) =
        cacheDao.upsert(CacheMetaEntity(key = OWNER_USER_ID_KEY, value = userId))

    private companion object {
        const val OWNER_USER_ID_KEY = "owner_user_id"
    }
}
