package com.belonozhko.notetakingapp.presentation.mapper

import com.belonozhko.notetakingapp.presentation.model.UiText
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.month_short_1
import notetakingapp.shared.generated.resources.month_short_10
import notetakingapp.shared.generated.resources.month_short_11
import notetakingapp.shared.generated.resources.month_short_12
import notetakingapp.shared.generated.resources.month_short_2
import notetakingapp.shared.generated.resources.month_short_3
import notetakingapp.shared.generated.resources.month_short_4
import notetakingapp.shared.generated.resources.month_short_5
import notetakingapp.shared.generated.resources.month_short_6
import notetakingapp.shared.generated.resources.month_short_7
import notetakingapp.shared.generated.resources.month_short_8
import notetakingapp.shared.generated.resources.month_short_9
import notetakingapp.shared.generated.resources.note_date_day_month
import notetakingapp.shared.generated.resources.note_date_day_month_year
import notetakingapp.shared.generated.resources.note_date_today
import notetakingapp.shared.generated.resources.note_date_yesterday
import notetakingapp.shared.generated.resources.time_12h_am
import notetakingapp.shared.generated.resources.time_12h_pm

private val shortMonths = listOf(
    Res.string.month_short_1, Res.string.month_short_2, Res.string.month_short_3,
    Res.string.month_short_4, Res.string.month_short_5, Res.string.month_short_6,
    Res.string.month_short_7, Res.string.month_short_8, Res.string.month_short_9,
    Res.string.month_short_10, Res.string.month_short_11, Res.string.month_short_12
)

/**
 * Дата изменения заметки для карточки: «Today, 14:32», «Yesterday, 09:05», «Dec 10»,
 * а для прошлых лет — «Dec 10, 2025». Порядок дня и месяца задают шаблоны в ресурсах,
 * поэтому по-русски это «10 дек» и «10 дек 2025».
 * Время — в 24- или 12-часовом формате, как в настройках системы («14:32» или «2:32 PM»).
 */
fun formatNoteDate(
    epochMillis: Long,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    use24HourClock: Boolean = isSystem24HourClock()
): UiText {
    val date = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone)
    val today = now.toLocalDateTime(timeZone).date
    val time = formatTime(date.hour, date.minute, use24HourClock)
    val month = UiText.Resource(shortMonths[date.monthNumber - 1])

    return when {
        date.date == today -> UiText.Resource(Res.string.note_date_today, listOf(time))
        date.date == today.minus(1, DateTimeUnit.DAY) -> UiText.Resource(Res.string.note_date_yesterday, listOf(time))
        date.year == today.year -> UiText.Resource(Res.string.note_date_day_month, listOf(date.dayOfMonth, month))
        else -> UiText.Resource(Res.string.note_date_day_month_year, listOf(date.dayOfMonth, month, date.year))
    }
}

private fun formatTime(hour: Int, minute: Int, use24HourClock: Boolean): Any {
    if (use24HourClock) return "${hour.twoDigits()}:${minute.twoDigits()}"
    val hour12 = if (hour % 12 == 0) 12 else hour % 12
    val suffix = if (hour < 12) Res.string.time_12h_am else Res.string.time_12h_pm
    return UiText.Resource(suffix, listOf(hour12, minute.twoDigits()))
}

private fun Int.twoDigits(): String = toString().padStart(2, '0')
