package dynoapps.exchange_rates.model.rates

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RateTypeIconsTest {

    @Test
    fun theRateTypesInTheMenuHaveIcons() {
        listOf(RateType.USD, RateType.EUR, RateType.EUR_USD, RateType.ONS).forEach { assertNotNull("icon of $it", it.icon) }
        assertNull(RateType.ONS_TRY.icon)
    }
}
