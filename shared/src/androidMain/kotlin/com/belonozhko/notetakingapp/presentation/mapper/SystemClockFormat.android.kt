package com.belonozhko.notetakingapp.presentation.mapper

import android.text.format.DateFormat
import com.belonozhko.notetakingapp.data.local.DatabaseContextHolder

/** Без контекста (превью, точка входа не через Activity) — 24 часа, чтобы не упасть. */
actual fun isSystem24HourClock(): Boolean =
    if (DatabaseContextHolder.isInitialized) {
        DateFormat.is24HourFormat(DatabaseContextHolder.applicationContext)
    } else {
        true
    }
