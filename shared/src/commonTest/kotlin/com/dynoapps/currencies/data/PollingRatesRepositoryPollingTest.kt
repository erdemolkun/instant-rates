package com.dynoapps.currencies.data

import com.dynoapps.currencies.TestData
import com.dynoapps.currencies.TestData.FakeIntervals
import com.dynoapps.currencies.TestData.FakeSettingsRepository
import com.dynoapps.currencies.TestData.FakeSourcesRepository
import com.dynoapps.currencies.TestSources
import com.dynoapps.currencies.event.RatesEvent
import com.dynoapps.currencies.model.rates.Rate
import com.dynoapps.currencies.model.rates.ValueType
import com.dynoapps.currencies.provider.RateSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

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

    private val altinIn = FakeSource(TestSources.ALTININ, TestData.avgUsd(41f))
    private val yapiKredi = FakeSource(TestSources.YAPIKREDI, TestData.buySellUsd(buy = 40.5f, sell = 40.7f))

    private val sources = FakeSourcesRepository(listOf(TestData.altinIn, TestData.yapiKredi))

    private val settings = FakeSettingsRepository()

    private fun TestScope.repository() = PollingRatesRepository(
        sources,
        FakeIntervals(),
        { type -> listOf(altinIn, yapiKredi).single { it.source == type } },
        settings,
        backgroundScope,
    )

    @Test
    fun nothingPolls_untilPollingIsOn() = runTest {
        repository()
        advanceTimeBy(60_000)
        assertEquals(0, altinIn.fetches + yapiKredi.fetches)
    }

    @Test
    fun whilePolling_everyEnabledSourcePolls_andItsRatesArePublished() = runTest {
        val repository = repository()
        val events = mutableListOf<RatesEvent>()
        repository.rateEvents.onEach { events += it }.launchIn(backgroundScope)

        repository.setPolling(true)
        runCurrent()

        assertEquals(1, altinIn.fetches)
        assertEquals(1, yapiKredi.fetches)
        assertEquals(setOf(TestSources.ALTININ, TestSources.YAPIKREDI), repository.latestRates.value.keys)
        assertEquals(41f, repository.latestRates.value.getValue(TestSources.ALTININ).rates.single().value(ValueType.AVG))
        assertEquals(2, events.size)

        // Then again every polling interval (10 seconds).
        advanceTimeBy(10_001)
        assertEquals(2, altinIn.fetches)
    }


    @Test
    fun turningPollingOff_endsAllPolling() = runTest {
        val repository = repository()
        repository.setPolling(true)
        runCurrent()

        repository.setPolling(false)
        runCurrent()
        advanceTimeBy(60_000)

        assertEquals(1, altinIn.fetches)
        assertEquals(1, yapiKredi.fetches)
    }

    @Test
    fun refresh_fetchesThePollingSourcesNow() = runTest {
        val repository = repository()
        repository.setPolling(true)
        runCurrent()

        repository.refresh()
        runCurrent()

        assertEquals(2, altinIn.fetches)
        assertEquals(2, yapiKredi.fetches)
    }

    @Test
    fun sourcesTheServerListsLater_startPollingThen() = runTest {
        sources.sources.value = emptyList()
        val repository = repository()
        repository.setPolling(true)
        advanceTimeBy(60_000)
        assertEquals(0, altinIn.fetches + yapiKredi.fetches)

        sources.sources.value = listOf(TestData.altinIn)
        runCurrent()
        assertEquals(1, altinIn.fetches)
        assertEquals(0, yapiKredi.fetches)
    }

    @Test
    fun whenPollingEnds_theRatesAreSavedForTheNextStart() = runTest {
        val repository = repository()
        repository.setPolling(true)
        runCurrent()
        repository.setPolling(false)

        val restarted = repository()
        assertEquals(listOf(TestData.avgUsd(41f)), restarted.savedRates.value[TestSources.ALTININ.name])
        // Alarms and charts use these, so old rates must not be there.
        assertEquals(emptyMap(), restarted.latestRates.value)
    }

    @Test
    fun aSourceThatHasNotAnswered_keepsItsSavedRates() = runTest {
        repository().run {
            setPolling(true)
            runCurrent()
            setPolling(false)
        }
        sources.sources.value = listOf(TestData.altinIn)
        val restarted = repository()
        restarted.setPolling(true)
        runCurrent()
        restarted.setPolling(false)

        assertEquals(setOf(TestSources.ALTININ.name, TestSources.YAPIKREDI.name), repository().savedRates.value.keys)
    }

    @Test
    fun withoutNewRates_theSavedOnesStay_andUnreadableOnesAreIgnored() = runTest {
        settings.setLastRates("{")
        val repository = repository()
        repository.setPolling(false)

        assertEquals(emptyMap(), repository.savedRates.value)
        assertEquals("{", settings.lastRates.value)
    }
}
