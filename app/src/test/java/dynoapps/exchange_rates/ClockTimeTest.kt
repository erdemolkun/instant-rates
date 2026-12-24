package dynoapps.exchange_rates

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import org.junit.Assert.assertEquals
import org.junit.Test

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

    /** What the chart used before, also across the change to summer time. */
    @Test
    fun matchesSimpleDateFormat() {
        for (zone in listOf("Europe/Istanbul", "Europe/London", "America/New_York", "Asia/Kolkata")) {
            val old = SimpleDateFormat("HH:mm:ss", Locale.ENGLISH).apply { timeZone = java.util.TimeZone.getTimeZone(zone) }
            // Every 17 minutes and 13 seconds of 2026.
            for (millis in 1_767_225_600_000 until 1_798_761_600_000 step 1_033_000) {
                assertEquals(old.format(Date(millis)), clockTime(millis, TimeZoneContext.System.get(zone)))
            }
        }
    }
}
