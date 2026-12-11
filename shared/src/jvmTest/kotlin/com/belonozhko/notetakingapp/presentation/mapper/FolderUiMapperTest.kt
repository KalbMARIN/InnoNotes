package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.domain.model.Folder
import com.belonozhko.notetakingapp.presentation.model.UiText
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.folder_no_notes
import notetakingapp.shared.generated.resources.folder_note_count
import kotlin.test.Test
import kotlin.test.assertEquals

class FolderUiMapperTest {

    private fun label(noteCount: Int) =
        Folder(id = 1, name = "Trips", createdAt = 0, ownerId = "u1", memberCount = 0, noteCount = noteCount)
            .toUi(currentUserId = "u1")
            .noteCountLabel

    @Test
    fun `empty folder uses the no-notes string`() {
        assertEquals(UiText.Resource(Res.string.folder_no_notes), label(0))
    }

    @Test
    fun `non-empty folder uses the plural with the count`() {
        for (count in listOf(1, 2, 5, 11, 21)) {
            assertEquals(UiText.Plural(Res.plurals.folder_note_count, count, listOf(count)), label(count))
        }
    }
}
