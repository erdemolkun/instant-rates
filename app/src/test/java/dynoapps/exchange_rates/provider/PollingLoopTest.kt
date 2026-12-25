package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Test

/** The polling loop of [PollingProvider], run in virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class PollingLoopTest {

    private var interval = 10_000L
    private val reported = mutableListOf<Long>()

    /** A source whose fetches fail while [failing] and that counts each fetch. */
    private class FakeSource : RateSource {
        var fetches = 0
        var failing = false
        override val source: SourceType = TestSources.ALTININ

        override suspend fun fetch(): List<Rate> {
            fetches++
            if (failing) throw IOException("offline")
            return emptyList()
        }
    }

    private val source = FakeSource()

    private fun TestScope.provider() =
        PollingProvider(source, backgroundScope, { interval }) { _, _ -> reported += testScheduler.currentTime }

    @Test
    fun start_fetchesAtOnce_thenEveryInterval() = runTest {
        val provider = provider()
        provider.start()
        runCurrent()
        advanceTimeBy(25_000)

        assertEquals(listOf(0L, 10_000L, 20_000L), reported)
    }

    @Test
    fun start_twice_runsOneLoop() = runTest {
        val provider = provider()
        provider.start()
        provider.start()
        runCurrent()

        assertEquals(1, source.fetches)
    }

    @Test
    fun stop_endsPolling() = runTest {
        val provider = provider()
        provider.start()
        runCurrent()
        provider.stop()
        advanceTimeBy(60_000)

        assertEquals(1, source.fetches)
    }

    @Test
    fun failedFetch_retriesAfterTheErrorDelay_andReportsNothing() = runTest {
        source.failing = true
        val provider = provider()
        provider.start()
        runCurrent()
        advanceTimeBy(PollingProvider.errorRetryDelay(1, 0) + 1)

        assertEquals(2, source.fetches)
        assertEquals(emptyList<Long>(), reported)
    }

    @Test
    fun refreshIntervals_immediate_fetchesNow_andUsesTheNewInterval() = runTest {
        val provider = provider()
        provider.start()
        runCurrent()
        advanceTimeBy(3_000)

        interval = 5_000
        provider.refreshIntervals(immediateShort = true)
        runCurrent()
        advanceTimeBy(5_001)

        assertEquals(listOf(0L, 3_000L, 8_000L), reported)
    }

    @Test
    fun refreshIntervals_notImmediate_waitsAFullInterval() = runTest {
        val provider = provider()
        provider.start()
        runCurrent()
        advanceTimeBy(3_000)

        provider.refreshIntervals(immediateShort = false)
        advanceTimeBy(10_001)

        assertEquals(listOf(0L, 13_000L), reported)
    }

    @Test
    fun stoppedProvider_staysStopped_onRefreshAndOneShot() = runTest {
        val provider = provider()
        provider.refreshIntervals(immediateShort = true)
        provider.oneShot()
        advanceTimeBy(60_000)

        assertEquals(0, source.fetches)
    }

    @Test
    fun oneShot_fetchesOnce_withoutChangingTheSchedule() = runTest {
        val provider = provider()
        provider.start()
        runCurrent()
        advanceTimeBy(4_000)

        provider.oneShot()
        runCurrent()
        advanceTimeBy(6_001)

        assertEquals(listOf(0L, 4_000L, 10_000L), reported)
    }
}
