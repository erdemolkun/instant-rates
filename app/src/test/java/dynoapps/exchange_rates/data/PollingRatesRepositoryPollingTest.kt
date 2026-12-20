package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.TestData
import dynoapps.exchange_rates.TestData.FakeAlarmsRepository
import dynoapps.exchange_rates.TestData.FakeIntervals
import dynoapps.exchange_rates.TestData.FakeSettingsRepository
import dynoapps.exchange_rates.TestData.FakeSourcesRepository
import dynoapps.exchange_rates.TestData.alarm
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.provider.RateSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** The repository starts and stops the sources' polling, and publishes what they fetch. */
@OptIn(ExperimentalCoroutinesApi::class)
class PollingRatesRepositoryPollingTest {

    private class FakeSource(override val source: SourceType, private val rate: Rate) : RateSource {
        var fetches = 0
        override suspend fun fetch(): List<Rate> {
            fetches++
            return listOf(rate)
        }
    }

    private val altinIn = FakeSource(SourceType.ALTININ, TestData.avgUsd(41f))
    private val yapiKredi = FakeSource(SourceType.YAPIKREDI, TestData.buySellUsd(buy = 40.5f, sell = 40.7f))
    private val alarms = FakeAlarmsRepository(emptyList())

    private fun TestScope.repository() = PollingRatesRepository(
        FakeSourcesRepository(listOf(TestData.altinIn, TestData.yapiKredi)),
        alarms,
        FakeIntervals(),
        setOf(altinIn, yapiKredi),
        FakeSettingsRepository(),
        backgroundScope,
    )

    @Test
    fun nothingPolls_untilAModeIsSet() = runTest {
        repository()
        advanceTimeBy(60_000)
        assertEquals(0, altinIn.fetches + yapiKredi.fetches)
    }

    @Test
    fun inTheForeground_everyEnabledSourcePolls_andItsRatesArePublished() = runTest {
        val repository = repository()
        val events = mutableListOf<RatesEvent>()
        repository.rateEvents.onEach { events += it }.launchIn(backgroundScope)

        repository.setPollingMode(PollingMode.Foreground)
        runCurrent()

        assertEquals(1, altinIn.fetches)
        assertEquals(1, yapiKredi.fetches)
        assertEquals(setOf(SourceType.ALTININ, SourceType.YAPIKREDI), repository.latestRates.value.keys)
        assertEquals(41f, repository.latestRates.value.getValue(SourceType.ALTININ).rates.single().value(ValueType.AVG))
        assertEquals(2, events.size)

        // Then again every polling interval (10 seconds).
        advanceTimeBy(10_001)
        assertEquals(2, altinIn.fetches)
    }

    @Test
    fun inTheBackground_onlySourcesWithAnAlarmPoll() = runTest {
        alarms.alarms.value = listOf(alarm(1, SourceType.YAPIKREDI, RateType.USD, 41f, isAbove = true))
        val repository = repository()

        repository.setPollingMode(PollingMode.AlarmsOnly)
        runCurrent()

        assertEquals(0, altinIn.fetches)
        assertEquals(1, yapiKredi.fetches)
    }

    @Test
    fun stopping_endsAllPolling() = runTest {
        val repository = repository()
        repository.setPollingMode(PollingMode.Foreground)
        runCurrent()

        repository.setPollingMode(PollingMode.Stopped)
        runCurrent()
        advanceTimeBy(60_000)

        assertEquals(1, altinIn.fetches)
        assertEquals(1, yapiKredi.fetches)
    }

    @Test
    fun refresh_fetchesThePollingSourcesNow() = runTest {
        val repository = repository()
        repository.setPollingMode(PollingMode.Foreground)
        runCurrent()

        repository.refresh()
        runCurrent()

        assertEquals(2, altinIn.fetches)
        assertEquals(2, yapiKredi.fetches)
    }
}
