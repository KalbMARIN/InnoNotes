package com.belonozhko.notetakingapp.data.mapper

import com.belonozhko.notetakingapp.data.local.entity.BlockType
import com.belonozhko.notetakingapp.data.local.entity.NoteBlockEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteEntity
import com.belonozhko.notetakingapp.data.local.entity.NoteWithBlocks
import com.belonozhko.notetakingapp.domain.model.Note
import com.belonozhko.notetakingapp.domain.model.NoteBlock
import com.belonozhko.notetakingapp.data.model.NoteBlockDto
import com.belonozhko.notetakingapp.data.model.NoteDto
import com.belonozhko.notetakingapp.data.model.NoteWriteDto
import kotlinx.datetime.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement



fun NoteWithBlocks.toDomain(): Note {
    return Note(
        id = note.id,
        folderId = note.folderId,
        title = note.title,
        createdAt = note.createdAt,
        updatedAt = note.updatedAt,
        blocks = blocks.map { it.toDomain() }.sortedBy { it.orderIndex }
    )
}

fun NoteBlockEntity.toDomain(): NoteBlock {
    return when (type) {
        BlockType.TEXT -> NoteBlock.Text(
            id = id,
            noteId = noteId,
            orderIndex = orderIndex,
            text = content
        )
        BlockType.IMAGE -> NoteBlock.Image(
            id = id,
            noteId = noteId,
            orderIndex = orderIndex,
            imageUrl = content
        )
    }
}

fun NoteBlock.toEntity(noteId: Long): NoteBlockEntity {
    return when (this) {
        is NoteBlock.Text -> NoteBlockEntity(
            id = id,
            noteId = noteId,
            type = BlockType.TEXT,
            content = text,
            orderIndex = orderIndex
        )
        is NoteBlock.Image -> NoteBlockEntity(
            id = id,
            noteId = noteId,
            type = BlockType.IMAGE,
            content = imageUrl,
            orderIndex = orderIndex
        )
    }
}


fun Note.toEntity(): NoteEntity {
    return NoteEntity(
        id = id,
        folderId = folderId,
        title = title,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

private val blockJson = Json { ignoreUnknownKeys = true }

/**
 * Серверная заметка → локальная запись с блоками.
 * Блоки разбираются по одному: битый блок или блок незнакомого типа пропускается,
 * а сама заметка сохраняется.
 */
fun NoteDto.toNoteWithBlocks(): NoteWithBlocks {
    return NoteWithBlocks(
        note = NoteEntity(
            id = id,
            folderId = folderId,
            title = title,
            createdAt = parseTimestamp(createdAt),
            updatedAt = parseTimestamp(updatedAt)
        ),
        blocks = content.mapNotNull { it.toBlockEntityOrNull(noteId = id) }
    )
}

private fun JsonElement.toBlockEntityOrNull(noteId: Long): NoteBlockEntity? {
    val dto = try {
        blockJson.decodeFromJsonElement<NoteBlockDto>(this)
    } catch (e: IllegalArgumentException) { // SerializationException — его наследник
        return null
    }
    val type = BlockType.entries.firstOrNull { it.name == dto.type } ?: return null
    return NoteBlockEntity(
        id = dto.id,
        noteId = noteId,
        type = type,
        content = dto.content,
        orderIndex = dto.orderIndex
    )
}

private fun parseTimestamp(value: String): Long =
    try {
        Instant.parse(value).toEpochMilliseconds()
    } catch (e: IllegalArgumentException) {
        System.currentTimeMillis()
    }

fun Note.toWriteDto(): NoteWriteDto {
    return NoteWriteDto(
        title = title,
        content = blocks.map { it.toDto() },
        folderId = folderId
    )
}

private fun NoteBlock.toDto(): NoteBlockDto {
    return when (this) {
        is NoteBlock.Text -> NoteBlockDto(id = id, type = BlockType.TEXT.name, content = text, orderIndex = orderIndex)
        is NoteBlock.Image -> NoteBlockDto(id = id, type = BlockType.IMAGE.name, content = imageUrl, orderIndex = orderIndex)
    }
}
