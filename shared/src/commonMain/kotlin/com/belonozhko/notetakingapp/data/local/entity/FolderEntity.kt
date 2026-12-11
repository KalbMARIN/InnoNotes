package com.belonozhko.notetakingapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val createdAt: Long,
    /** `folders.user_id` на сервере: владелец папки. */
    val ownerId: String,
    /** Сколько участников добавлено в папку (владелец не считается). */
    val memberCount: Int,
    /**
     * Сколько заметок в папке. Приходит с сервера вместе со списком папок: заметки папки скачиваются
     * только при её открытии, поэтому считать их локально для неоткрытых папок нельзя.
     */
    val noteCount: Int = 0
)