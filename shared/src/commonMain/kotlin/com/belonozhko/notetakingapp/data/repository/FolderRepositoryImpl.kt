package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.dao.FolderDao
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.data.mapper.toDomain
import com.belonozhko.notetakingapp.data.mapper.toEntity
import com.belonozhko.notetakingapp.data.remote.FolderRemoteDataSource
import com.belonozhko.notetakingapp.domain.exceptions.FolderDeleteException
import com.belonozhko.notetakingapp.domain.exceptions.FolderSaveException
import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.domain.repository.FolderRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Instant


class FolderRepositoryImpl(
    private val folderDao: FolderDao,
    private val remote: FolderRemoteDataSource
) : FolderRepository {

    // 1. UI читает только из локальной БД
    override fun getAllFolders(): Flow<List<Folder>> {
        return folderDao.getAllFolders().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getFolder(id: Long): Folder? = folderDao.getFolderById(id)?.toDomain()

    // 2. Скачиваем список из облака и делаем кэш его копией:
    // папки, которых на сервере больше нет (удалены или доступ забрали), уходят вместе с заметками.
    override suspend fun syncFolders(): Result<Unit> {
        val dtos = try {
            remote.fetchAll()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val entities = dtos.map { dto ->
            val id = dto.id
            val ownerId = dto.userId
            if (id == null || ownerId == null) {
                return Result.failure(IllegalStateException("Supabase вернул папку без id или user_id"))
            }
            FolderEntity(
                id = id,
                name = dto.name,
                createdAt = parseCreatedAt(dto.createdAt),
                ownerId = ownerId,
                memberCount = dto.members.firstOrNull()?.count?.toInt() ?: 0,
                noteCount = dto.notes.firstOrNull()?.count?.toInt() ?: 0
            )
        }
        folderDao.replaceAll(entities)
        return Result.success(Unit)
    }

    private fun parseCreatedAt(value: String?): Long =
        value?.let { runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull() }
            ?: System.currentTimeMillis()

    // 3. Создаем в облаке -> сохраняем локально с облачным ID.
    // Без сети папку не сохраняем: локальный id потом совпал бы с чужим id из облака.
    // Настоящий offline-first (UUID на клиенте + очередь отправки) — отдельной задачей.
    override suspend fun insertFolder(folder: Folder) {
        val savedDto = try {
            remote.create(folder.name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw FolderSaveException(e)
        }
        val serverId = savedDto.id
            ?: throw FolderSaveException(IllegalStateException("Supabase вернул папку без id"))
        val ownerId = savedDto.userId
            ?: throw FolderSaveException(IllegalStateException("Supabase вернул папку без user_id"))
        folderDao.upsertFolder(folder.toEntity().copy(id = serverId, ownerId = ownerId, memberCount = 0))
    }

    // 4. Удаляем в облаке -> удаляем локально.
    // Без сети ничего не трогаем: иначе каскадом пропадут заметки,
    // а при следующей синхронизации папка вернётся из облака пустой.
    override suspend fun deleteFolderById(id: Long) {
        try {
            remote.delete(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw FolderDeleteException(e)
        }
        folderDao.deleteFolderById(id)
    }
}