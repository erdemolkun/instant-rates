package com.dynoapps.currencies.provider

import com.dynoapps.currencies.TestSources
import com.dynoapps.currencies.api.RatesServerClient
import com.dynoapps.currencies.model.rates.AvgRate
import com.dynoapps.currencies.model.rates.RateType
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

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
