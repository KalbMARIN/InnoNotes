package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.domain.model.Folder
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

class FolderUiMapperTest {

    private val zone = TimeZone.of("Europe/Moscow")
    private val now = LocalDateTime(2026, 12, 11, 12, 0).toInstant(zone)

    @Test
    fun `folder card shows a readable creation date`() {
        val createdAt = LocalDateTime(2026, 5, 3, 9, 0).toInstant(zone).toEpochMilliseconds()
        val folder = Folder(id = 1, name = "Trips", createdAt = createdAt, ownerId = "u1", memberCount = 0)

        val ui = folder.toUi(currentUserId = "u1", now = now, timeZone = zone)

        assertEquals("3 мая", ui.displayDate)
    }

    @Test
    fun `folder created today shows time`() {
        val createdAt = LocalDateTime(2026, 12, 11, 9, 30).toInstant(zone).toEpochMilliseconds()
        val folder = Folder(id = 1, name = "Trips", createdAt = createdAt, ownerId = "u1", memberCount = 0)

        val ui = folder.toUi(currentUserId = "u1", now = now, timeZone = zone)

        assertEquals("Сегодня, 09:30", ui.displayDate)
    }
}
