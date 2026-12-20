package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The alarm rule the app's checker uses, and the server will. */
class AlarmCrossingTest {

    private fun alarm(isAbove: Boolean, valueType: ValueType? = null) =
        Alarm(value = 41f, isAbove = isAbove, source = SourceType.ALTININ, rateType = RateType.USD, valueType = valueType)

    private fun avg(value: Float) = AvgRate(RateType.USD, value)

    @Test
    fun above_firesWhenTheRateGoesFromAtOrBelowToAbove() {
        assertTrue(alarm(isAbove = true).isCrossedBy(avg(40.9f), avg(41.1f)))
        assertTrue(alarm(isAbove = true).isCrossedBy(avg(41f), avg(41.1f)))
        assertFalse(alarm(isAbove = true).isCrossedBy(avg(41.1f), avg(41.2f)))
        assertFalse(alarm(isAbove = true).isCrossedBy(avg(41.2f), avg(40f)))
    }

    @Test
    fun below_firesWhenTheRateGoesFromAtOrAboveToBelow() {
        assertTrue(alarm(isAbove = false).isCrossedBy(avg(41f), avg(40.9f)))
        assertFalse(alarm(isAbove = false).isCrossedBy(avg(40.9f), avg(40.8f)))
    }

    @Test
    fun buySellAlarms_compareTheSellingPrice_unlessTheyChoseBuy() {
        val before = BuySellRate(RateType.USD, buy = 40.5f, sell = 40.9f)
        val now = BuySellRate(RateType.USD, buy = 40.8f, sell = 41.2f)
        assertTrue(alarm(isAbove = true).isCrossedBy(before, now))
        assertFalse(alarm(isAbove = true, valueType = ValueType.BUY).isCrossedBy(before, now))
    }
}
