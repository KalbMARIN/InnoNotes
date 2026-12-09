package com.belonozhko.notetakingapp.data.repository

import com.belonozhko.notetakingapp.data.local.dao.FolderDao
import com.belonozhko.notetakingapp.data.local.entity.FolderEntity
import com.belonozhko.notetakingapp.data.mapper.toDomain
import com.belonozhko.notetakingapp.data.mapper.toEntity
import com.belonozhko.notetakingapp.data.remote.FolderRemoteDataSource
import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.domain.repository.FolderRepository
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

    // 3. Создаем в облаке -> сохраняем локально
    override suspend fun insertFolder(folder: Folder) {
        try {
            // Отправляем в Supabase и получаем созданный объект (с ID)
            val savedDto = remote.create(folder.name)

            // Сохраняем в локальную БД уже с правильным облачным ID
            val entityToSave = folder.toEntity().copy(id = savedDto.id ?: 0L)
            folderDao.upsertFolder(entityToSave)

        } catch (e: Exception) {
            // Если нет сети, можно сохранить локально с временным отрицательным ID
            // и отправить позже (продвинутый вариант)
            folderDao.upsertFolder(folder.toEntity())
        }
    }

    override suspend fun deleteFolderById(id: Long) {
        // Удаляем из облака
        try {
            remote.delete(id)
        } catch (e: Exception) {
            println("Ошибка удаления из облака: ${e.message}")
        }
        // Удаляем локально
        folderDao.deleteFolderById(id)
    }
}