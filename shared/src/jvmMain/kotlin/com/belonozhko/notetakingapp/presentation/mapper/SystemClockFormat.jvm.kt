package com.belonozhko.notetakingapp.presentation.mapper

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

/** На desktop отдельной настройки нет: берём формат времени локали для форматов (H/k — 24 часа). */
actual fun isSystem24HourClock(): Boolean = is24HourClock(Locale.getDefault(Locale.Category.FORMAT))

internal fun is24HourClock(locale: Locale): Boolean {
    val pattern = (DateFormat.getTimeInstance(DateFormat.SHORT, locale) as? SimpleDateFormat)
        ?.toPattern() ?: return true
    return pattern.contains('H') || pattern.contains('k')
}
