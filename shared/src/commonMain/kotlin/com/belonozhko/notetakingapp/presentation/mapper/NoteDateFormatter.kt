package com.belonozhko.notetakingapp.presentation.mapper

import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

private val shortMonths = listOf(
    "янв", "фев", "мар", "апр", "мая", "июн",
    "июл", "авг", "сен", "окт", "ноя", "дек"
)

/**
 * Дата изменения заметки для карточки: «Сегодня, 14:32», «Вчера, 09:05», «10 дек»,
 * а для прошлых лет — «10 дек 2025». Интерфейс пока только на русском.
 */
fun formatNoteDate(
    epochMillis: Long,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault()
): String {
    val date = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone)
    val today = now.toLocalDateTime(timeZone).date
    val time = "${date.hour.twoDigits()}:${date.minute.twoDigits()}"
    val dayAndMonth = "${date.dayOfMonth} ${shortMonths[date.monthNumber - 1]}"

    return when {
        date.date == today -> "Сегодня, $time"
        date.date == today.minus(1, DateTimeUnit.DAY) -> "Вчера, $time"
        date.year == today.year -> dayAndMonth
        else -> "$dayAndMonth ${date.year}"
    }
}

private fun Int.twoDigits(): String = toString().padStart(2, '0')
