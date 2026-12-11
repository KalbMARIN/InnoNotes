package com.belonozhko.notetakingapp.presentation.mapper

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SystemClockFormatTest {

    @Test
    fun `us english uses 12-hour clock`() {
        assertFalse(is24HourClock(Locale.US))
    }

    @Test
    fun `russian and british english use 24-hour clock`() {
        assertTrue(is24HourClock(Locale.forLanguageTag("ru")))
        assertTrue(is24HourClock(Locale.UK))
    }
}
