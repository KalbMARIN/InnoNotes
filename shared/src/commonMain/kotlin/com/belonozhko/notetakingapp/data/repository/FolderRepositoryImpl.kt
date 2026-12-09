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

    // 2. Новая функция: скачиваем из облака и кладем в локальную БД
    override suspend fun syncFolders() {
        try {
            // Запрашиваем данные из таблицы folders в Supabase
            val dtos = remote.fetchAll()

            // Преобразуем сетевые модели (DTO) в локальные сущности (Entity)
            val entities = dtos.map { dto ->
                // Безопасно парсим ISO-строку даты в Long (миллисекунды)
                val createdAtMs = try {
                    dto.createdAt?.let { kotlinx.datetime.Instant.parse(it).toEpochMilliseconds() }
                        ?: System.currentTimeMillis()
                } catch (e: Exception) {
                    System.currentTimeMillis()
                }

                // Создаем объект со всеми обязательными полями
                FolderEntity(
                    id = dto.id ?: 0L,
                    name = dto.name,
                    createdAt = createdAtMs
                )
            }

            // Сохраняем обновленный список в Room
            folderDao.upsertAll(entities)
        } catch (e: Exception) {
            println("Ошибка синхронизации: ${e.message}")
        }
    }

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
        folderDao.upsertFolder(folder.toEntity().copy(id = serverId))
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