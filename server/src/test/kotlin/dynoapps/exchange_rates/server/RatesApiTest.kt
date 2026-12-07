package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.api.RatesJson
import dynoapps.exchange_rates.api.RatesResponse
import dynoapps.exchange_rates.api.toEvent
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.provider.RateSource
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RatesApiTest {

    private class StaticSource(override val source: SourceType, private val rate: Rate) : RateSource {
        override suspend fun fetch(): List<Rate> = listOf(rate)
    }

    private val scope = CoroutineScope(Job() + Dispatchers.Default)

    @After
    fun tearDown() {
        scope.cancel()
    }

    /** A poller that has fetched both sources once. */
    private fun poller(): RatesPoller = RatesPoller(
        listOf(
            StaticSource(SourceType.TRUNCGIL, BuySellRate(RateType.EUR, buy = 48.1f, sell = 48.3f)),
            StaticSource(SourceType.ALTININ, AvgRate(RateType.USD, 41.5f)),
        ),
        interval = { 60.seconds },
    ).also { poller ->
        poller.start(scope)
        runBlocking { poller.latest.first { it.events.size == 2 } }
    }

    @Test
    fun rates_areTheLatestOfEverySource_inSourceOrder() = testApplication {
        application { ratesApi(poller()) }

        val response = client.get("/v1/rates")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("public, max-age=5", response.headers[HttpHeaders.CacheControl])
        val events = RatesJson.decodeFromString(RatesResponse.serializer(), response.bodyAsText()).sources.map { it.toEvent()!! }
        assertEquals(listOf(SourceType.ALTININ, SourceType.TRUNCGIL), events.map { it.source })
        assertEquals(listOf(BuySellRate(RateType.EUR, buy = 48.1f, sell = 48.3f)), events[1].rates)
    }

    @Test
    fun rates_withTheCurrentETag_answerNotModified() = testApplication {
        application { ratesApi(poller()) }

        val etag = client.get("/v1/rates").headers[HttpHeaders.ETag]!!
        val again = client.get("/v1/rates") { header(HttpHeaders.IfNoneMatch, etag) }

        assertEquals(HttpStatusCode.NotModified, again.status)
        assertEquals("", again.bodyAsText())
    }

    @Test
    fun health_isOk_withEachSourcesAge() = testApplication {
        val poller = poller()
        application { ratesApi(poller) }

        val response = client.get("/health")

        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body, body.contains("\"ok\":true") && body.contains("\"source\":\"ALTININ\""))
    }

    @Test
    fun health_isUnavailable_beforeAnyRates() = testApplication {
        application { ratesApi(RatesPoller(emptyList(), interval = { 60.seconds })) }
        assertEquals(HttpStatusCode.ServiceUnavailable, client.get("/health").status)
    }
}
