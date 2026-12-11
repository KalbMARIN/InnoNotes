package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.presentation.model.UiText
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.month_short_12
import notetakingapp.shared.generated.resources.month_short_5
import notetakingapp.shared.generated.resources.note_date_day_month
import notetakingapp.shared.generated.resources.note_date_day_month_year
import notetakingapp.shared.generated.resources.note_date_today
import notetakingapp.shared.generated.resources.note_date_yesterday
import kotlin.test.Test
import kotlin.test.assertEquals

class NoteDateFormatterTest {

    private val zone = TimeZone.of("Europe/Moscow")
    private val now = LocalDateTime(2026, 12, 10, 15, 0).toInstant(zone)

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime(year, month, day, hour, minute).toInstant(zone).toEpochMilliseconds()

    private fun today(time: String) = UiText.Resource(Res.string.note_date_today, listOf(time))
    private fun yesterday(time: String) = UiText.Resource(Res.string.note_date_yesterday, listOf(time))

    @Test
    fun `same day shows today and time`() {
        assertEquals(today("09:05"), formatNoteDate(millis(2026, 12, 10, 9, 5), now, zone))
    }

    @Test
    fun `previous day shows yesterday and time`() {
        assertEquals(yesterday("23:59"), formatNoteDate(millis(2026, 12, 9, 23, 59), now, zone))
    }

    @Test
    fun `earlier in same year shows day and short month`() {
        assertEquals(
            UiText.Resource(Res.string.note_date_day_month, listOf(3, UiText.Resource(Res.string.month_short_5))),
            formatNoteDate(millis(2026, 5, 3, 12, 0), now, zone)
        )
    }

    @Test
    fun `previous year adds the year`() {
        assertEquals(
            UiText.Resource(
                Res.string.note_date_day_month_year,
                listOf(31, UiText.Resource(Res.string.month_short_12), 2025)
            ),
            formatNoteDate(millis(2025, 12, 31, 12, 0), now, zone)
        )
    }

    @Test
    fun `day boundary follows the given time zone`() {
        // 22:30 UTC 9 декабря — это уже 01:30 10 декабря по Москве.
        val lateUtc = LocalDateTime(2026, 12, 9, 22, 30).toInstant(TimeZone.UTC).toEpochMilliseconds()
        assertEquals(today("01:30"), formatNoteDate(lateUtc, now, zone))
    }

    @Test
    fun `date in the future is shown as a plain date`() {
        // Часы на другом устройстве могут спешить: не пишем «Сегодня» для завтрашней даты.
        assertEquals(
            UiText.Resource(Res.string.note_date_day_month, listOf(11, UiText.Resource(Res.string.month_short_12))),
            formatNoteDate(millis(2026, 12, 11, 8, 0), now, zone)
        )
    }

    @Test
    fun `last day of previous year is yesterday on new year day`() {
        val newYear = LocalDateTime(2027, 1, 1, 10, 0).toInstant(zone)
        assertEquals(yesterday("22:15"), formatNoteDate(millis(2026, 12, 31, 22, 15), newYear, zone))
    }

    @Test
    fun `zone behind UTC moves the date back`() {
        // 02:00 UTC 10 декабря — это ещё 21:00 9 декабря в Нью-Йорке.
        val ny = TimeZone.of("America/New_York")
        val nowNy = LocalDateTime(2026, 12, 10, 12, 0).toInstant(ny)
        val earlyUtc = LocalDateTime(2026, 12, 10, 2, 0).toInstant(TimeZone.UTC).toEpochMilliseconds()
        assertEquals(yesterday("21:00"), formatNoteDate(earlyUtc, nowNy, ny))
    }
}
