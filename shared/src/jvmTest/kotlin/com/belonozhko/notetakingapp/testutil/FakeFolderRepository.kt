package com.belonozhko.notetakingapp.testutil

import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.domain.repository.FolderRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeFolderRepository(
    var insertFailWith: Throwable? = null,
    var deleteFailWith: Throwable? = null,
    var syncResult: Result<Unit> = Result.success(Unit),
) : FolderRepository {

    val folders = MutableStateFlow<List<Folder>>(emptyList())
    private var nextId = 1L

    override fun getAllFolders(): Flow<List<Folder>> = folders

    override suspend fun insertFolder(folder: Folder) {
        insertFailWith?.let { throw it }
        folders.value = folders.value + folder.copy(id = nextId++)
    }

    override suspend fun deleteFolderById(id: Long) {
        deleteFailWith?.let { throw it }
        folders.value = folders.value.filterNot { it.id == id }
    }

    override suspend fun getFolder(id: Long): Folder? = folders.value.firstOrNull { it.id == id }

    var syncCalls = 0
        private set

    /** Если задан, синхронизация ждёт его завершения — так проверяется состояние «обновление идёт». */
    var syncGate: CompletableDeferred<Unit>? = null

    override suspend fun syncFolders(): Result<Unit> {
        syncCalls++
        syncGate?.await()
        return syncResult
    }
}
