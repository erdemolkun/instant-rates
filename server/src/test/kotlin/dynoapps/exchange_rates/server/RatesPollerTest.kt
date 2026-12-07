package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.provider.RateSource
import java.io.IOException
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RatesPollerTest {

    /** Returns [value] (then 1 more each fetch, unless [frozen]), or fails while [failing]. */
    private class FakeSource(override val source: SourceType, var value: Float = 41f) : RateSource {
        var fetches = 0
        var failing = false
        var frozen = false
        override suspend fun fetch(): List<Rate> {
            fetches++
            if (failing) throw IOException("offline")
            return listOf(AvgRate(RateType.USD, if (frozen) value else value++))
        }
    }

    @Test
    fun pollsEachSourceOnItsInterval_andKeepsTheLatestRates() = runTest {
        val altin = FakeSource(SourceType.ALTININ)
        val tcmb = FakeSource(SourceType.TCMB, value = 50f)
        val poller = RatesPoller(listOf(altin, tcmb), interval = { if (it == SourceType.TCMB) 15.minutes else 15.seconds }) { testScheduler.currentTime }
        poller.start(backgroundScope)
        runCurrent()

        assertEquals(1, altin.fetches)
        assertEquals(1, tcmb.fetches)
        assertEquals(2L, poller.latest.value.version)

        advanceTimeBy(60.seconds)
        runCurrent()
        assertEquals(5, altin.fetches)
        assertEquals(1, tcmb.fetches)
        assertEquals(listOf(AvgRate(RateType.USD, 45f)), poller.latest.value.events.getValue(SourceType.ALTININ).rates)
    }

    @Test
    fun aFailingSource_keepsItsLastRates_recordsTheError_andBacksOff() = runTest {
        val source = FakeSource(SourceType.ALTININ)
        val poller = RatesPoller(listOf(source), interval = { 10.seconds }, maxBackoff = 80.seconds) { testScheduler.currentTime }
        poller.start(backgroundScope)
        runCurrent()

        source.failing = true
        advanceTimeBy(10.seconds)
        runCurrent()
        assertEquals(2, source.fetches)
        assertTrue(poller.failures.value.getValue(SourceType.ALTININ).message.contains("offline"))
        assertEquals(listOf(AvgRate(RateType.USD, 41f)), poller.latest.value.events.getValue(SourceType.ALTININ).rates)

        // Waits 20 s, then 40 s, then at most 80 s: 3 more fetches in the next 140 s, not 14.
        advanceTimeBy(140.seconds)
        runCurrent()
        assertEquals(5, source.fetches)

        source.failing = false
        advanceTimeBy(80.seconds)
        runCurrent()
        assertTrue(poller.failures.value.isEmpty())
    }

    @Test
    fun unchangedRates_keepTheVersion_butCountAsASuccess() = runTest {
        val source = FakeSource(SourceType.ALTININ).apply { frozen = true }
        val poller = RatesPoller(listOf(source), interval = { 10.seconds }) { testScheduler.currentTime }
        poller.start(backgroundScope)
        runCurrent()
        val first = poller.latest.value

        advanceTimeBy(30.seconds)
        runCurrent()

        assertEquals(4, source.fetches)
        assertEquals(first, poller.latest.value)
        assertEquals(30_000L, poller.lastSuccess.value[SourceType.ALTININ])

        source.value = 42f
        advanceTimeBy(10.seconds)
        runCurrent()
        assertEquals(first.version + 1, poller.latest.value.version)
    }
}
