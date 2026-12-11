package com.belonozhko.notetakingapp.presentation.model

import com.belonozhko.notetakingapp.presentation.mapper.formatNoteCount
import com.belonozhko.notetakingapp.presentation.mapper.formatNoteDate
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Проверяет сами строки ресурсов (values и values-ru): формы множественного числа
 * и порядок дня и месяца. Язык выбирается через Locale по умолчанию, как на десктопе.
 * Locale — общее состояние JVM: тесты, читающие ресурсы, не должны идти параллельно.
 */
class LocalizedTextTest {

    private val originalLocale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(originalLocale)

    private val zone = TimeZone.of("Europe/Moscow")
    private val now = LocalDateTime(2026, 12, 10, 15, 0).toInstant(zone)

    private fun date(year: Int, month: Int, day: Int, hour: Int, minute: Int, use24HourClock: Boolean = true) =
        formatNoteDate(
            LocalDateTime(year, month, day, hour, minute).toInstant(zone).toEpochMilliseconds(),
            now,
            zone,
            use24HourClock
        )

    private suspend fun noteCounts() = listOf(0, 1, 2, 5, 11, 21, 22, 112).map { formatNoteCount(it).resolve() }

    @Test
    fun `english note counts`() = runTest {
        Locale.setDefault(Locale.ENGLISH)
        assertEquals(
            listOf("No notes", "1 note", "2 notes", "5 notes", "11 notes", "21 notes", "22 notes", "112 notes"),
            noteCounts()
        )
    }

    @Test
    fun `russian note counts`() = runTest {
        Locale.setDefault(Locale.forLanguageTag("ru"))
        assertEquals(
            listOf(
                "Нет заметок", "1 заметка", "2 заметки", "5 заметок",
                "11 заметок", "21 заметка", "22 заметки", "112 заметок"
            ),
            noteCounts()
        )
    }

    @Test
    fun `english dates`() = runTest {
        Locale.setDefault(Locale.ENGLISH)
        assertEquals("Today, 09:05", date(2026, 12, 10, 9, 5).resolve())
        assertEquals("Yesterday, 23:59", date(2026, 12, 9, 23, 59).resolve())
        assertEquals("May 3", date(2026, 5, 3, 12, 0).resolve())
        assertEquals("Dec 31, 2025", date(2025, 12, 31, 12, 0).resolve())
    }

    @Test
    fun `english dates in 12-hour clock`() = runTest {
        Locale.setDefault(Locale.ENGLISH)
        assertEquals("Today, 9:05 AM", date(2026, 12, 10, 9, 5, use24HourClock = false).resolve())
        assertEquals("Yesterday, 11:59 PM", date(2026, 12, 9, 23, 59, use24HourClock = false).resolve())
    }

    @Test
    fun `russian dates`() = runTest {
        Locale.setDefault(Locale.forLanguageTag("ru"))
        assertEquals("Сегодня, 09:05", date(2026, 12, 10, 9, 5).resolve())
        assertEquals("Вчера, 23:59", date(2026, 12, 9, 23, 59).resolve())
        assertEquals("3 мая", date(2026, 5, 3, 12, 0).resolve())
        assertEquals("31 дек 2025", date(2025, 12, 31, 12, 0).resolve())
    }
}
