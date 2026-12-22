package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.TestData
import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.data.PollingRatesRepository.Companion.activeSourceTypes
import org.junit.Assert.assertEquals
import org.junit.Test

class PollingRatesRepositoryTest {

    private val sources = listOf(TestData.altinIn, TestData.yapiKredi, TestData.yapiKredi.copy(type = TestSources.TCMB, isEnabled = false))

    @Test
    fun `nothing polls while polling is off`() {
        assertEquals(emptySet<SourceType>(), activeSourceTypes(polling = false, sources))
    }

    @Test
    fun `every enabled source polls while polling is on`() {
        assertEquals(setOf(TestSources.ALTININ, TestSources.YAPIKREDI), activeSourceTypes(polling = true, sources))
    }
}
