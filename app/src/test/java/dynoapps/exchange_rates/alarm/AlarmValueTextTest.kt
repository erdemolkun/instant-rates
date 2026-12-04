package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.model.rates.IRate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmValueTextTest {

    private val turkish = Locale.forLanguageTag("tr-TR")

    @Test
    fun currencies_showUpToFiveDecimals() {
        assertEquals("41,8", NotificationAlarmNotifier.alarmValueText(41.8f, IRate.USD, turkish))
        assertEquals("41,85237", NotificationAlarmNotifier.alarmValueText(41.852371f, IRate.USD, turkish))
    }

    @Test
    fun ounceGold_showsUpToThreeDecimals() {
        assertEquals("3.733", NotificationAlarmNotifier.alarmValueText(3733f, IRate.ONS, turkish))
        assertEquals("3.733,414", NotificationAlarmNotifier.alarmValueText(3733.4142f, IRate.ONS, turkish))
    }
}
