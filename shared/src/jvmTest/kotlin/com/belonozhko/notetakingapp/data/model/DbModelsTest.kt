package com.belonozhko.notetakingapp.data.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class DbModelsTest {

    @Test
    fun `FolderDto decodes Supabase row`() {
        val dto = Json { ignoreUnknownKeys = true }.decodeFromString<FolderDto>(
            """{"id":7,"created_at":"2026-12-01T10:00:00+00:00","name":"Work","user_id":"u1"}"""
        )
        assertEquals(FolderDto(7, "2026-12-01T10:00:00+00:00", "Work", "u1"), dto)
    }

    @Test
    fun `FolderDto decodes owner and member count`() {
        val dto = Json { ignoreUnknownKeys = true }.decodeFromString<FolderDto>(
            """{"id":1,"name":"W","user_id":"u1","created_at":"2026-12-01T10:00:00+00:00","folder_members":[{"count":2}]}"""
        )
        assertEquals("u1", dto.userId)
        assertEquals(2L, dto.members.single().count)
    }

    @Test
    fun `FolderCreateDto encodes only name`() {
        assertEquals(
            """{"name":"Work"}""",
            Json { encodeDefaults = true }.encodeToString(FolderCreateDto("Work"))
        )
    }
}
