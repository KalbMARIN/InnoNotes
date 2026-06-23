package com.belonozhko.notetakingapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Сущность Room — описание таблицы в БД.
 * Все @Entity, @Dao и @Database живут в commonMain модуля shared,
 * чтобы один и тот же код работал на Android и Desktop.
 */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val updatedAt: Long,
)
