package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.domain.model.Folder
import kotlin.test.Test
import kotlin.test.assertEquals

class FolderUiMapperTest {

    private fun label(noteCount: Int) =
        Folder(id = 1, name = "Trips", createdAt = 0, ownerId = "u1", memberCount = 0, noteCount = noteCount)
            .toUi(currentUserId = "u1")
            .noteCountLabel

    @Test
    fun `empty folder says there are no notes`() {
        assertEquals("Нет заметок", label(0))
    }

    @Test
    fun `note count uses russian plural forms`() {
        assertEquals("1 заметка", label(1))
        assertEquals("3 заметки", label(3))
        assertEquals("5 заметок", label(5))
        assertEquals("11 заметок", label(11))
        assertEquals("14 заметок", label(14))
        assertEquals("21 заметка", label(21))
        assertEquals("22 заметки", label(22))
        assertEquals("112 заметок", label(112))
    }
}
