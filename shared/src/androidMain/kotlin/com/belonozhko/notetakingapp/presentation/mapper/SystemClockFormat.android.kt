package com.belonozhko.notetakingapp.presentation.mapper

import android.text.format.DateFormat
import com.belonozhko.notetakingapp.data.local.DatabaseContextHolder

actual fun isSystem24HourClock(): Boolean =
    DateFormat.is24HourFormat(DatabaseContextHolder.applicationContext)
