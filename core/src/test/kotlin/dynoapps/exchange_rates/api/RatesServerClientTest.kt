package dynoapps.exchange_rates.api

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.RateType
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatesServerClientTest {

    private val body = """{"sources":[
        {"source":"ALTININ","fetchedAt":1,"rates":[{"type":"USD","value":41.5}]},
        {"source":"TCMB","fetchedAt":2,"rates":[{"type":"EUR","buy":48.1,"sell":48.3}]}]}"""

    /** Answers like the server: 304 when the ETag matches, else [status] with [body]. */
    private inner class FakeServer {
        var status = 200
        var answer = body
        var etag = "\"7\""

        val engine = MockEngine { request ->
            val notModified = status == 200 && request.headers["If-None-Match"] == etag
            val code = if (notModified) 304 else status
            respond(if (code == 200) answer else "", HttpStatusCode.fromValue(code), headersOf(HttpHeaders.ETag, etag))
        }
        val requests get() = engine.requestHistory
    }

    private val server = FakeServer()
    private var now = 0L
    private val http = HttpClient(server.engine)
    private val client = RatesServerClient({ http }, reuseForMillis = 2_000) { now }

    @Test
    fun ratesOfEachSource_comeFromOneResponse() = runTest {
        assertEquals(listOf(AvgRate(RateType.USD, 41.5f)), client.rates("http://10.0.2.2:8080", SourceType(1, "ALTININ")))
        assertEquals(listOf(BuySellRate(RateType.EUR, 48.1f, 48.3f)), client.rates("http://10.0.2.2:8080", SourceType(10, "TCMB")))
        assertEquals(1, server.requests.size)
        assertEquals("http://10.0.2.2:8080/v1/rates", server.requests[0].url.toString())
    }

    @Test
    fun afterTheReuseTime_itAsksAgainWithTheETag_andKeepsTheRatesOn304() = runTest {
        client.latest("http://host/")
        now = 2_000
        val second = client.latest("http://host/")

        assertEquals(2, server.requests.size)
        assertNull(server.requests[0].headers["If-None-Match"])
        assertEquals("\"7\"", server.requests[1].headers["If-None-Match"])
        assertEquals(2, second.sources.size)
    }

    @Test
    fun aSourceTheServerDoesNotHave_orAnError_throws() = runTest {
        assertTrue(runCatching { client.rates("http://host", SourceType(3, "BIGPARA")) }.exceptionOrNull() is IOException)
        server.status = 503
        now = 5_000
        assertTrue(runCatching { client.latest("http://host") }.exceptionOrNull() is IOException)
    }

    @Test
    fun sources_areTheServersList() = runTest {
        server.answer = """{"sources":[{"id":7,"source":"BANK","name":"Bank","average":true,"enabledByDefault":true,
            "rates":["USD"],"color":{"light":"#112233","dark":"#AABBCC"}}]}"""
        assertEquals(listOf("Bank"), client.sources("http://host").sources.map { it.name })
        assertEquals("http://host/v1/sources", server.requests.single().url.toString())

        // An older server without the list, or an answer that isn't one.
        server.status = 404
        assertTrue(runCatching { client.sources("http://host") }.exceptionOrNull() is IOException)
        server.status = 200
        server.answer = "<html>"
        assertTrue(runCatching { client.sources("http://host") }.isFailure)
    }

    @Test
    fun baseUrls() {
        assertEquals("https://rates.example.com/v1/rates", RatesServerClient.ratesUrl(" https://rates.example.com "))
        assertEquals("https://example.com/api/v1/rates", RatesServerClient.ratesUrl("https://example.com/api"))
        assertTrue(RatesServerClient.isValidBaseUrl("http://10.0.2.2:8080/"))
        assertFalse(RatesServerClient.isValidBaseUrl("rates.example.com"))
        assertFalse(RatesServerClient.isValidBaseUrl(""))
        assertFalse(RatesServerClient.isValidBaseUrl("ftp://example.com"))
        assertFalse(RatesServerClient.isValidBaseUrl("http://"))
    }
}
