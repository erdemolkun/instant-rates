package dynoapps.exchange_rates

import dynoapps.exchange_rates.alarm.alarmInputText
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.TimeZoneContext

/** Java's own formatting, which the common code replaced, gives the same texts. */
class SameAsJavaTest {

    /** Also across the change to summer time. */
    @Test
    fun clockTimes() {
        for (zone in listOf("Europe/Istanbul", "Europe/London", "America/New_York", "Asia/Kolkata")) {
            val old = SimpleDateFormat("HH:mm:ss", Locale.ENGLISH).apply { timeZone = java.util.TimeZone.getTimeZone(zone) }
            // Every 17 minutes and 13 seconds of 2026.
            for (millis in 1_767_225_600_000 until 1_798_761_600_000 step 1_033_000) {
                assertEquals(old.format(Date(millis)), clockTime(millis, TimeZoneContext.System.get(zone)))
            }
        }
    }

    @Test
    fun alarmInput() {
        val random = Random(1)
        // The size of any rate the app knows, from a currency's to gold's.
        repeat(200_000) {
            val value = random.nextDouble(0.01, if (it % 2 == 0) 100.0 else 10_000.0).toFloat()
            val java = value.toBigDecimal().setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            assertEquals(java, alarmInputText(value))
        }
    }
}
