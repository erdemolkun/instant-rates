package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.model.rates.YorumlarRate
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** The polling loop of [BasePoolingProvider], run in virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class PollingLoopTest {

    private var interval = 10_000L
    private val reported = mutableListOf<Long>()

    /** A provider whose fetches fail while [failing] and that counts each fetch. */
    private inner class FakeProvider(private val scope: TestScope) :
        BasePoolingProvider<YorumlarRate>(scope.backgroundScope, { interval }, { _, _ -> reported += scope.testScheduler.currentTime }) {
        var fetches = 0
        var failing = false
        override val sourceType: Int = 1

        override suspend fun fetch(): List<YorumlarRate> {
            fetches++
            if (failing) throw IOException("offline")
            return emptyList()
        }
    }

    @Test
    fun start_fetchesAtOnce_thenEveryInterval() = runTest {
        val provider = FakeProvider(this)
        provider.start()
        runCurrent()
        advanceTimeBy(25_000)

        assertEquals(listOf(0L, 10_000L, 20_000L), reported)
    }

    @Test
    fun start_twice_runsOneLoop() = runTest {
        val provider = FakeProvider(this)
        provider.start()
        provider.start()
        runCurrent()

        assertEquals(1, provider.fetches)
    }

    @Test
    fun stop_endsPolling() = runTest {
        val provider = FakeProvider(this)
        provider.start()
        runCurrent()
        provider.stop()
        advanceTimeBy(60_000)

        assertEquals(1, provider.fetches)
    }

    @Test
    fun failedFetch_retriesAfterTheErrorDelay_andReportsNothing() = runTest {
        val provider = FakeProvider(this).apply { failing = true }
        provider.start()
        runCurrent()
        advanceTimeBy(BasePoolingProvider.errorRetryDelay(1, 0) + 1)

        assertEquals(2, provider.fetches)
        assertEquals(emptyList<Long>(), reported)
    }

    @Test
    fun refreshIntervals_immediate_fetchesNow_andUsesTheNewInterval() = runTest {
        val provider = FakeProvider(this)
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
        val provider = FakeProvider(this)
        provider.start()
        runCurrent()
        advanceTimeBy(3_000)

        provider.refreshIntervals(immediateShort = false)
        advanceTimeBy(10_001)

        assertEquals(listOf(0L, 13_000L), reported)
    }

    @Test
    fun stoppedProvider_staysStopped_onRefreshAndOneShot() = runTest {
        val provider = FakeProvider(this)
        provider.refreshIntervals(immediateShort = true)
        provider.oneShot()
        advanceTimeBy(60_000)

        assertEquals(0, provider.fetches)
    }

    @Test
    fun oneShot_fetchesOnce_withoutChangingTheSchedule() = runTest {
        val provider = FakeProvider(this)
        provider.start()
        runCurrent()
        advanceTimeBy(4_000)

        provider.oneShot()
        runCurrent()
        advanceTimeBy(6_001)

        assertEquals(listOf(0L, 4_000L, 10_000L), reported)
    }
}
