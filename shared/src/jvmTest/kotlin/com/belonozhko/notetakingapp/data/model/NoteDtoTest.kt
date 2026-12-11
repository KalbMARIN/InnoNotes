package com.belonozhko.notetakingapp.data.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

class NoteDtoTest {

    @Test
    fun `NoteDto decodes Supabase row with blocks`() {
        val dto = Json.decodeFromString<NoteDto>(
            """{"id":10,"created_at":"2026-12-09T10:00:00+00:00","updated_at":"2026-12-09T11:00:00+00:00",
               "title":"T","content":[{"id":"b1","type":"TEXT","content":"hi","orderIndex":1.0}],
               "folder_id":1,"user_id":"u1"}"""
        )
        assertEquals(10, dto.id)
        assertEquals("2026-12-09T11:00:00+00:00", dto.updatedAt)
        assertEquals(1, dto.content.size)
        assertEquals(1, dto.folderId)
    }

    @Test
    fun `NoteWriteDto encodes only title content and folder_id`() {
        val json = Json { encodeDefaults = true }.encodeToString(
            NoteWriteDto(
                title = "T",
                content = listOf(NoteBlockDto("b1", "TEXT", "hi", 1.0)),
                folderId = 1
            )
        )
        assertEquals(setOf("title", "content", "folder_id"), Json.parseToJsonElement(json).jsonObject.keys)
    }
}
