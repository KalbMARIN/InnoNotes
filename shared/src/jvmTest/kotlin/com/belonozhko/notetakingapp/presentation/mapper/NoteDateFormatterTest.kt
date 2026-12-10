package com.belonozhko.notetakingapp.presentation.mapper

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

class NoteDateFormatterTest {

    private val zone = TimeZone.of("Europe/Moscow")
    private val now = LocalDateTime(2026, 12, 10, 15, 0).toInstant(zone)

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime(year, month, day, hour, minute).toInstant(zone).toEpochMilliseconds()

    @Test
    fun `same day shows today and time`() {
        assertEquals("Сегодня, 09:05", formatNoteDate(millis(2026, 12, 10, 9, 5), now, zone))
    }

    @Test
    fun `previous day shows yesterday and time`() {
        assertEquals("Вчера, 23:59", formatNoteDate(millis(2026, 12, 9, 23, 59), now, zone))
    }

    @Test
    fun `earlier in same year shows day and short month`() {
        assertEquals("3 мая", formatNoteDate(millis(2026, 5, 3, 12, 0), now, zone))
    }

    @Test
    fun `previous year adds the year`() {
        assertEquals("31 дек 2025", formatNoteDate(millis(2025, 12, 31, 12, 0), now, zone))
    }

    @Test
    fun `day boundary follows the given time zone`() {
        // 22:30 UTC 9 декабря — это уже 01:30 10 декабря по Москве.
        val lateUtc = LocalDateTime(2026, 12, 9, 22, 30).toInstant(TimeZone.UTC).toEpochMilliseconds()
        assertEquals("Сегодня, 01:30", formatNoteDate(lateUtc, now, zone))
    }

    @Test
    fun `date in the future is shown as a plain date`() {
        // Часы на другом устройстве могут спешить: не пишем «Сегодня» для завтрашней даты.
        assertEquals("11 дек", formatNoteDate(millis(2026, 12, 11, 8, 0), now, zone))
    }
}
