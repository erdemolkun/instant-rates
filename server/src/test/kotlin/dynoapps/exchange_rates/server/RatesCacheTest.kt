package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.provider.RateSource
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RatesCacheTest {

    /** Returns [value] (then 1 more each fetch, unless [frozen]) after [takes], or fails while [failing]. */
    private class FakeSource(override val source: SourceType, var value: Float = 41f) : RateSource {
        var fetches = 0
        var failing = false
        var frozen = false
        var takes = Duration.ZERO
        override suspend fun fetch(): List<Rate> {
            fetches++
            delay(takes)
            if (failing) throw IOException("offline")
            return listOf(AvgRate(RateType.USD, if (frozen) value else value++))
        }
    }

    private fun TestScope.cache(vararg sources: FakeSource, freshFor: (SourceType) -> Duration = { 10.seconds }) =
        RatesCache(sources.toList(), freshFor, scope = backgroundScope, waitAtMost = 4.seconds) { testScheduler.currentTime }

    private fun RatesCache.usd(source: SourceType) = (current.value.events[source]?.rates?.single() as AvgRate?)?.value

    @Test
    fun nothingIsFetched_untilAClientAsks() = runTest {
        val source = FakeSource(SourceType.ALTININ)
        cache(source)
        advanceTimeBy(1.minutes)
        assertEquals(0, source.fetches)
    }

    @Test
    fun aRequest_fetchesTheSourcesThatAreDue_eachOnItsOwnFreshness() = runTest {
        val altin = FakeSource(SourceType.ALTININ)
        val tcmb = FakeSource(SourceType.TCMB, value = 50f)
        val cache = cache(altin, tcmb, freshFor = { if (it == SourceType.TCMB) 15.minutes else 10.seconds })

        assertEquals(2, cache.latest().events.size)
        advanceTimeBy(5.seconds)
        cache.latest()
        assertEquals(1, altin.fetches)

        advanceTimeBy(5.seconds)
        cache.latest()
        assertEquals(2, altin.fetches)
        assertEquals(1, tcmb.fetches)
        assertEquals(42f, cache.usd(SourceType.ALTININ))
    }

    @Test
    fun requestsArrivingTogether_shareOneFetch() = runTest {
        val source = FakeSource(SourceType.ALTININ).apply { takes = 1.seconds }
        val cache = cache(source)

        val requests = List(5) { async { cache.latest() } }
        requests.forEach { assertEquals(1, it.await().events.size) }
        assertEquals(1, source.fetches)
    }

    @Test
    fun aSlowSource_answersWithItsPreviousRates_andCatchesUpForALaterRequest() = runTest {
        val slow = FakeSource(SourceType.BIGPARA)
        val cache = cache(slow)
        cache.latest()

        slow.takes = 6.seconds
        advanceTimeBy(10.seconds)
        val start = testScheduler.currentTime
        cache.latest()
        assertEquals(4_000L, testScheduler.currentTime - start)
        assertEquals(41f, cache.usd(SourceType.BIGPARA))

        advanceTimeBy(3.seconds)
        runCurrent()
        assertEquals(42f, cache.latest().let { cache.usd(SourceType.BIGPARA) })
        assertEquals(2, slow.fetches)
    }

    @Test
    fun aFailingSource_keepsItsRates_recordsTheError_andBacksOff() = runTest {
        val source = FakeSource(SourceType.ALTININ)
        val cache = cache(source)
        cache.latest()

        source.failing = true
        advanceTimeBy(10.seconds)
        cache.latest()
        assertEquals(41f, cache.usd(SourceType.ALTININ))
        assertTrue(cache.failures.value.getValue(SourceType.ALTININ).message.contains("offline"))

        // The next try is 20 s after the failure, not 10.
        advanceTimeBy(10.seconds)
        cache.latest()
        assertEquals(2, source.fetches)
        advanceTimeBy(10.seconds)
        source.failing = false
        cache.latest()
        assertEquals(3, source.fetches)
        assertNull(cache.failures.value[SourceType.ALTININ])
    }

    @Test
    fun unchangedRates_keepTheVersion_butCountAsASuccess() = runTest {
        val source = FakeSource(SourceType.ALTININ).apply { frozen = true }
        val cache = cache(source)
        val first = cache.latest()

        advanceTimeBy(30.seconds)
        assertEquals(first, cache.latest())
        assertEquals(2, source.fetches)
        assertEquals(30_000L, cache.lastSuccess.value[SourceType.ALTININ])

        source.value = 42f
        advanceTimeBy(10.seconds)
        assertEquals(first.version + 1, cache.latest().version)
    }

    @Test
    fun failingSources_neverFailTheOthers_evenWithAnError() = runTest {
        val working = FakeSource(SourceType.BIGPARA)
        val throwing = object : RateSource {
            override val source = SourceType.BLOOMBERGHT
            override suspend fun fetch(): List<Rate> = throw IOException("cut off")
        }
        val crashing = object : RateSource {
            override val source = SourceType.YAPIKREDI
            override suspend fun fetch(): List<Rate> = throw NoClassDefFoundError("org/json/JSONObject")
        }
        val cache = RatesCache(listOf(throwing, crashing, working), { 10.seconds }, scope = backgroundScope) {
            testScheduler.currentTime
        }

        val latest = cache.latest()

        assertEquals(setOf(SourceType.BIGPARA), latest.events.keys)
        assertEquals(setOf(SourceType.BLOOMBERGHT, SourceType.YAPIKREDI), cache.failures.value.keys)
        // A later request works too: the crashed source's fetch was cleared, and it is retried.
        advanceTimeBy(20.seconds)
        assertEquals(setOf(SourceType.BIGPARA), cache.latest().events.keys)
        assertEquals(2, working.fetches)
    }
}
