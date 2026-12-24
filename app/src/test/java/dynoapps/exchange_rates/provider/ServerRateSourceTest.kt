package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.RateType
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ServerRateSourceTest {

    private val engine = MockEngine {
        respond("""{"sources":[{"source":"BIGPARA","fetchedAt":1,"rates":[{"type":"USD","value":2.0}]}]}""")
    }
    private val http = HttpClient(engine)
    private val server = RatesServerClient({ http }, reuseForMillis = 0)
    private val source = ServerRateSource(TestSources.BIGPARA, "https://rates.example.com/", server)

    @Test
    fun fetchesItsRatesFromTheServer() = runTest {
        assertEquals(listOf(AvgRate(RateType.USD, 2f)), source.fetch())
        assertEquals("https://rates.example.com/v1/rates", engine.requestHistory.last().url.toString())
    }
}
