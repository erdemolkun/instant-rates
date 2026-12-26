package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.TestData
import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.data.PollingRatesRepository.Companion.activeSourceTypes
import kotlin.test.Test
import kotlin.test.assertEquals

class PollingRatesRepositoryTest {

    private val sources = listOf(TestData.altinIn, TestData.yapiKredi, TestData.yapiKredi.copy(type = TestSources.TCMB, isEnabled = false))

    @Test
    fun nothingPolls_whilePollingIsOff() {
        assertEquals(emptySet<SourceType>(), activeSourceTypes(polling = false, sources))
    }

    @Test
    fun everyEnabledSourcePolls_whilePollingIsOn() {
        assertEquals(setOf(TestSources.ALTININ, TestSources.YAPIKREDI), activeSourceTypes(polling = true, sources))
    }
}
