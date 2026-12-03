package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.TestData
import dynoapps.exchange_rates.TestData.alarm
import dynoapps.exchange_rates.data.PollingRatesRepository.Companion.activeSourceTypes
import dynoapps.exchange_rates.model.rates.IRate
import org.junit.Assert.assertEquals
import org.junit.Test

class PollingRatesRepositoryTest {

    private val sources = listOf(TestData.altinIn, TestData.truncgil, TestData.truncgil.copy(type = CurrencyType.TCMB, isEnabled = false))

    @Test
    fun `nothing polls when stopped`() {
        assertEquals(emptySet<Int>(), activeSourceTypes(PollingMode.Stopped, sources, emptyList(), alarmsEnabled = true))
    }

    @Test
    fun `every enabled source polls in the foreground`() {
        assertEquals(
            setOf(CurrencyType.ALTININ, CurrencyType.TRUNCGIL),
            activeSourceTypes(PollingMode.Foreground, sources, emptyList(), alarmsEnabled = true),
        )
    }

    @Test
    fun `in the background only enabled sources with an enabled alarm poll`() {
        val alarms = listOf(
            alarm(1, CurrencyType.TRUNCGIL, IRate.USD, 40f, isAbove = true),
            // A disabled alarm and an alarm on a disabled source don't count.
            alarm(2, CurrencyType.ALTININ, IRate.USD, 40f, isAbove = true, isEnabled = false),
            alarm(3, CurrencyType.TCMB, IRate.USD, 40f, isAbove = true),
        )

        assertEquals(
            setOf(CurrencyType.TRUNCGIL),
            activeSourceTypes(PollingMode.AlarmsOnly, sources, alarms, alarmsEnabled = true),
        )
    }

    @Test
    fun `nothing polls in the background when alarms are switched off`() {
        val alarms = listOf(alarm(1, CurrencyType.TRUNCGIL, IRate.USD, 40f, isAbove = true))

        assertEquals(emptySet<Int>(), activeSourceTypes(PollingMode.AlarmsOnly, sources, alarms, alarmsEnabled = false))
    }
}
