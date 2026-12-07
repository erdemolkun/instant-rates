package dynoapps.exchange_rates.api

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.RateType
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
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
    private inner class FakeServer : Interceptor {
        val requests = mutableListOf<Request>()
        var status = 200
        var etag = "\"7\""

        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            requests += request
            val notModified = status == 200 && request.header("If-None-Match") == etag
            val code = if (notModified) 304 else status
            return Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("")
                .header("ETag", etag)
                .body((if (code == 200) body else "").toResponseBody())
                .build()
        }
    }

    private val server = FakeServer()
    private var now = 0L
    private val client = RatesServerClient(OkHttpClient.Builder().addInterceptor(server).build(), reuseForMillis = 2_000) { now }

    @Test
    fun ratesOfEachSource_comeFromOneResponse() = runTest {
        assertEquals(listOf(AvgRate(RateType.USD, 41.5f)), client.rates("http://10.0.2.2:8080", SourceType.ALTININ))
        assertEquals(listOf(BuySellRate(RateType.EUR, 48.1f, 48.3f)), client.rates("http://10.0.2.2:8080", SourceType.TCMB))
        assertEquals(1, server.requests.size)
        assertEquals("http://10.0.2.2:8080/v1/rates", server.requests[0].url.toString())
    }

    @Test
    fun afterTheReuseTime_itAsksAgainWithTheETag_andKeepsTheRatesOn304() = runTest {
        client.latest("http://host/")
        now = 2_000
        val second = client.latest("http://host/")

        assertEquals(2, server.requests.size)
        assertNull(server.requests[0].header("If-None-Match"))
        assertEquals("\"7\"", server.requests[1].header("If-None-Match"))
        assertEquals(2, second.sources.size)
    }

    @Test
    fun aSourceTheServerDoesNotHave_orAnError_throws() = runTest {
        assertTrue(runCatching { client.rates("http://host", SourceType.BIGPARA) }.exceptionOrNull() is IOException)
        server.status = 503
        now = 5_000
        assertTrue(runCatching { client.latest("http://host") }.exceptionOrNull() is IOException)
    }

    @Test
    fun baseUrls() {
        assertEquals("https://rates.example.com/v1/rates", RatesServerClient.ratesUrl(" https://rates.example.com "))
        assertEquals("https://example.com/api/v1/rates", RatesServerClient.ratesUrl("https://example.com/api"))
        assertTrue(RatesServerClient.isValidBaseUrl("http://10.0.2.2:8080/"))
        assertFalse(RatesServerClient.isValidBaseUrl("rates.example.com"))
        assertFalse(RatesServerClient.isValidBaseUrl(""))
    }
}
