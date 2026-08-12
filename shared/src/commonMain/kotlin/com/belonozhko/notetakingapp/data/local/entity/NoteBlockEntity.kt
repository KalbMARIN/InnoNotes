package com.belonozhko.notetakingapp.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey


@Entity(
    tableName = "note_blocks",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["noteId"])]
)
data class NoteBlockEntity(
    @PrimaryKey val id: String,
    val noteId: Long,
    val type: BlockType,
    val content: String,
    val orderIndex: Double
)

enum class BlockType {
    TEXT, IMAGE
}

