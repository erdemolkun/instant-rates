package dynoapps.exchange_rates.model.rates

import dynoapps.exchange_rates.TestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RateTypesTest {

    @Test
    fun rateOf_findsTheRateOfThatType() {
        val usd = TestData.avgUsd(41.85f)
        assertEquals(usd, listOf(usd).rateOf(IRate.USD))
        assertNull(listOf(usd).rateOf(IRate.EUR))
        assertNull((null as List<BaseRate>?).rateOf(IRate.USD))
    }

    @Test
    fun onlyPickerRateTypesHaveNamesAndIcons() {
        listOf(IRate.USD, IRate.EUR, IRate.EUR_USD, IRate.ONS).forEach {
            assert(rateName(it).isNotEmpty()) { "name of $it" }
            assert(rateIcon(it) != null) { "icon of $it" }
        }
        assertEquals("", rateName(IRate.ONS_TRY))
        assertNull(rateIcon(IRate.UNKNOWN))
    }
}
