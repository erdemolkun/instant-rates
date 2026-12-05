package dynoapps.exchange_rates.util

import dynoapps.exchange_rates.model.rates.RateType
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class RateValueFormatTest {

    private val turkish = RateValueFormat(Locale.forLanguageTag("tr-TR"))
    private val english = RateValueFormat(Locale.US)

    @Test
    fun currencies_haveTwoToFiveDecimals_andTl() {
        assertEquals("41,85 TL", turkish.format(41.85f, RateType.USD))
        assertEquals("41,85237 TL", turkish.format(41.852371f, RateType.EUR))
        assertEquals("41.85 TL", english.format(41.85f, RateType.USD))
    }

    @Test
    fun ounceGold_hasUpToTwoDecimals_andDollars() {
        assertEquals("3.733,41 $", turkish.format(3733.414f, RateType.ONS))
        assertEquals("3,733 $", english.format(3733f, RateType.ONS))
    }

    @Test
    fun gramGoldInTl_usesTheGoldPrecision() {
        assertEquals("4.512,5 TL", turkish.format(4512.5f, RateType.ONS_TRY))
    }

    @Test
    fun euroDollarParity_hasNoUnit() {
        assertEquals("1,1625", turkish.format(1.1625f, RateType.EUR_USD))
        assertEquals("1,1625", turkish.number(1.1625f, RateType.EUR_USD))
    }
}
