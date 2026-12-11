package com.belonozhko.notetakingapp.presentation.mapper

import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

/** На desktop отдельной настройки нет: берём формат времени текущей локали (H/k — 24 часа). */
actual fun isSystem24HourClock(): Boolean {
    val pattern = (DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()) as? SimpleDateFormat)
        ?.toPattern() ?: return true
    return pattern.contains('H') || pattern.contains('k')
}
