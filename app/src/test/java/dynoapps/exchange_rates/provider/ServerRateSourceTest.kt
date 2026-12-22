package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.RateType
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test

class ServerRateSourceTest {

    private val requests = mutableListOf<Request>()
    private val server = RatesServerClient(
        OkHttpClient.Builder().addInterceptor { chain ->
            requests += chain.request()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("")
                .body("""{"sources":[{"source":"BIGPARA","fetchedAt":1,"rates":[{"type":"USD","value":2.0}]}]}""".toResponseBody())
                .build()
        }.build(),
        reuseForMillis = 0,
    )
    private val source = ServerRateSource(SourceType.BIGPARA, "https://rates.example.com/", server)

    @Test
    fun fetchesItsRatesFromTheServer() = runTest {
        assertEquals(listOf(AvgRate(RateType.USD, 2f)), source.fetch())
        assertEquals("https://rates.example.com/v1/rates", requests.last().url.toString())
    }
}
