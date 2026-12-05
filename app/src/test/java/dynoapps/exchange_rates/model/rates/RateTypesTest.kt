package dynoapps.exchange_rates.model.rates

import dynoapps.exchange_rates.TestData
import dynoapps.exchange_rates.data.SourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RateTypesTest {

    @Test
    fun rateOf_findsTheRateOfThatType() {
        val usd = TestData.avgUsd(41.85f)
        assertEquals(usd, listOf(usd).rateOf(RateType.USD))
        assertNull(listOf<Rate>(usd).rateOf(RateType.EUR))
        assertNull((null as List<Rate>?).rateOf(RateType.USD))
    }

    @Test
    fun onlyPickerRateTypesHaveCodesAndIcons() {
        listOf(RateType.USD, RateType.EUR, RateType.EUR_USD, RateType.ONS).forEach {
            assertNotNull("code of $it", it.code)
            assertNotNull("icon of $it", it.icon)
        }
        assertNull(RateType.ONS_TRY.code)
        assertNull(RateType.ONS_TRY.icon)
    }

    @Test
    fun storedIds_areStable() {
        // Alarms and preferences store these ids; changing one would break saved data.
        assertEquals(listOf(1, 2, 3, 4, 5), listOf(RateType.USD, RateType.EUR, RateType.ONS, RateType.ONS_TRY, RateType.EUR_USD).map { it.id })
        assertEquals(listOf(1, 2, 3), listOf(ValueType.BUY, ValueType.SELL, ValueType.AVG).map { it.id })
        assertEquals(listOf(1, 3, 5, 8, 9, 10), SourceType.entries.map { it.id })
        assertNull(RateType.fromId(0))
        assertNull(ValueType.fromId(-1))
        assertNull(SourceType.fromId(2))
    }

    @Test
    fun buySellRate_values() {
        val rate = BuySellRate(RateType.USD, buy = 40f, sell = 42f)
        assertEquals(40f, rate.value(ValueType.BUY))
        assertEquals(42f, rate.value(ValueType.SELL))
        assertEquals(41f, rate.value(ValueType.AVG))
        assertEquals(41.5f, AvgRate(RateType.USD, 41.5f).value(ValueType.SELL))
    }
}
