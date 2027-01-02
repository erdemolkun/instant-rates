package com.dynoapps.currencies

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext

/** The times under the chart. */
class ClockTimeTest {

    @Test
    fun showsTheTimeInTheTimeZone() {
        // 2026-12-24T11:05:03.999Z
        val millis = 1_798_110_303_999
        assertEquals("11:05:03", clockTime(millis, TimeZone.UTC))
        assertEquals("14:05:03", clockTime(millis, TimeZoneContext.System.get("Europe/Istanbul")))
    }

    @Test
    fun midnight_isZero() {
        // 2026-12-24T21:00:00Z
        assertEquals("00:00:00", clockTime(1_798_146_000_000, TimeZoneContext.System.get("Europe/Istanbul")))
    }
}
