package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.api.RatesJson
import dynoapps.exchange_rates.api.RatesResponse
import dynoapps.exchange_rates.api.toRates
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RatesApiTest {

    private class StaticSource(
        override val source: SourceType,
        private val rate: Rate,
        private val takes: Duration = Duration.ZERO,
    ) : RateSource {
        override suspend fun fetch(): List<Rate> {
            delay(takes)
            return listOf(rate)
        }
    }

    private val scope = CoroutineScope(Job() + Dispatchers.Default)

    @After
    fun tearDown() {
        scope.cancel()
    }

    /** A cache of two sources, which fetches them on the first request. */
    private fun rates(euroRate: Float = 48.1f): RatesCache = RatesCache(
        listOf(
            StaticSource(Sources.YAPIKREDI, BuySellRate(RateType.EUR, buy = euroRate, sell = euroRate + 0.2f)),
            StaticSource(Sources.ALTININ, AvgRate(RateType.USD, 41.5f)),
        ),
        freshFor = { 60.seconds },
        scope = scope,
    )

    @Test
    fun rates_areTheLatestOfEverySource_inSourceOrder() = testApplication {
        application { ratesApi(rates()) }

        val response = client.get("/v1/rates")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("public, max-age=5", response.headers[HttpHeaders.CacheControl])
        val sources = RatesJson.decodeFromString(RatesResponse.serializer(), response.bodyAsText()).sources
        assertEquals(listOf("ALTININ", "YAPIKREDI"), sources.map { it.source })
        assertEquals(listOf(BuySellRate(RateType.EUR, buy = 48.1f, sell = 48.3f)), sources[1].toRates())
    }

    @Test
    fun sources_areTheOnesServed_inDisplayOrder_withWhatClientsNeed() = testApplication {
        application { ratesApi(rates()) }

        val response = client.get("/v1/sources")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("public, max-age=300", response.headers[HttpHeaders.CacheControl])
        assertEquals(
            """{"sources":[""" +
                """{"id":1,"source":"ALTININ","name":"Altın.in","average":true,"enabledByDefault":true,""" +
                """"rates":["USD","EUR","EUR_USD","ONS"],"color":{"light":"#D4AF37","dark":"#D4AF37"},""" +
                """"website":"https://altin.in/"},""" +
                """{"id":5,"source":"YAPIKREDI","name":"Yapı Kredi","average":false,"enabledByDefault":false,""" +
                """"rates":["USD","EUR","ONS_TRY"],"color":{"light":"#3F51B5","dark":"#A2AEF2"},""" +
                """"website":"https://www.yapikredi.com.tr/"}]}""",
            response.bodyAsText(),
        )
        val again = client.get("/v1/sources") { header(HttpHeaders.IfNoneMatch, response.headers[HttpHeaders.ETag]!!) }
        assertEquals(HttpStatusCode.NotModified, again.status)
    }

    @Test
    fun theCatalog_describesEverySourceTheServerFetches() {
        assertEquals(rateSources().map { it.source.id to it.source.name }.toSet(), SOURCE_CATALOG.map { it.id to it.source }.toSet())
        assertEquals(SOURCE_CATALOG.size, SOURCE_CATALOG.map { it.id }.distinct().size)
        val color = Regex("#[0-9A-F]{6}")
        assertTrue(SOURCE_CATALOG.all { it.rates.isNotEmpty() && color.matches(it.color.light) && color.matches(it.color.dark) })
        assertTrue(SOURCE_CATALOG.all { it.website.orEmpty().startsWith("https://") })
    }

    @Test
    fun rates_withTheCurrentETag_answerNotModified() = testApplication {
        application { ratesApi(rates()) }

        val etag = client.get("/v1/rates").headers[HttpHeaders.ETag]!!
        val again = client.get("/v1/rates") { header(HttpHeaders.IfNoneMatch, etag) }

        assertEquals(HttpStatusCode.NotModified, again.status)
        assertEquals("", again.bodyAsText())
    }

    @Test
    fun rates_etagChangesWhenANewServerInstanceServesDifferentRates() {
        // Each instance's cache starts at the same version, as after Cloud Run restarts the server.
        var oldEtag = ""
        testApplication {
            application { ratesApi(rates(euroRate = 48.1f)) }
            oldEtag = client.get("/v1/rates").headers[HttpHeaders.ETag]!!
        }

        testApplication {
            application { ratesApi(rates(euroRate = 49.1f)) }
            val changed = client.get("/v1/rates") { header(HttpHeaders.IfNoneMatch, oldEtag) }

            assertEquals(HttpStatusCode.OK, changed.status)
            assertNotEquals(oldEtag, changed.headers[HttpHeaders.ETag])
        }
    }

    @Test
    fun health_fetchesTheSources_andShowsEachSourcesAge() = testApplication {
        // Over a second, as on Cloud Run: an age read before the fetch would be -1.
        val slow = StaticSource(Sources.ALTININ, AvgRate(RateType.USD, 41.5f), takes = 1_500.milliseconds)
        application { ratesApi(RatesCache(listOf(slow), freshFor = { 60.seconds }, scope = scope)) }

        val response = client.get("/health")

        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body, body.contains("\"ok\":true") && body.contains("{\"source\":\"ALTININ\",\"ageSeconds\":0}"))
    }

    @Test
    fun health_isUnavailable_beforeAnyRates() = testApplication {
        application { ratesApi(RatesCache(emptyList(), freshFor = { 60.seconds }, scope = scope)) }
        assertEquals(HttpStatusCode.ServiceUnavailable, client.get("/health").status)
    }

    @Test
    fun eachAddress_isLimitedToItsRequestsPerMinute() = testApplication {
        application { ratesApi(rates(), requestsPerMinute = 3) }
        suspend fun from(forwardedFor: String) = client.get("/v1/rates") { header(HttpHeaders.XForwardedFor, forwardedFor) }

        repeat(3) { assertEquals(HttpStatusCode.OK, from("203.0.113.7").status) }
        val limited = from("203.0.113.7")
        assertEquals(HttpStatusCode.TooManyRequests, limited.status)
        assertTrue(limited.headers.names().toString(), limited.headers[HttpHeaders.RetryAfter] != null)

        // Another address has its own allowance.
        assertEquals(HttpStatusCode.OK, from("198.51.100.2").status)
        // Cloud Run's front end appends the real address last, so a made-up first entry doesn't help.
        assertEquals(HttpStatusCode.TooManyRequests, from("10.9.9.9, 203.0.113.7").status)
    }
}
