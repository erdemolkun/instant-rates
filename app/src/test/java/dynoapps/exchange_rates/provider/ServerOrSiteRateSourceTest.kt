package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.TestData.FakeSettingsRepository
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.settings.RatesServerSetting
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test

class ServerOrSiteRateSourceTest {

    private val site = object : RateSource {
        override val source = SourceType.BIGPARA
        override suspend fun fetch(): List<Rate> = listOf(AvgRate(RateType.USD, 1f))
    }

    private val serverRequests = mutableListOf<Request>()
    private val server = RatesServerClient(
        OkHttpClient.Builder().addInterceptor { chain ->
            serverRequests += chain.request()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("")
                .body("""{"sources":[{"source":"BIGPARA","fetchedAt":1,"rates":[{"type":"USD","value":2.0}]}]}""".toResponseBody())
                .build()
        }.build(),
    )
    private val settings = FakeSettingsRepository()
    private val source = ServerOrSiteRateSource(site, settings, server)

    @Test
    fun fetchesFromTheSite_whileTheServerIsOff_andFromTheServer_onceItIsOn() = runTest {
        assertEquals(SourceType.BIGPARA, source.source)
        assertEquals(listOf(AvgRate(RateType.USD, 1f)), source.fetch())
        assertEquals(0, serverRequests.size)

        settings.setRatesServer(RatesServerSetting(enabled = true, url = "http://10.0.2.2:8080/"))
        assertEquals(listOf(AvgRate(RateType.USD, 2f)), source.fetch())
        assertEquals("http://10.0.2.2:8080/v1/rates", serverRequests.single().url.toString())
    }
}
