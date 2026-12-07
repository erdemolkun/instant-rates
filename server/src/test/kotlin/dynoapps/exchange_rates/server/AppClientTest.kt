package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.provider.RateSource
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

/** The app's [RatesServerClient] against this server over real HTTP, as the app would use it. */
class AppClientTest {

    private class StaticSource(override val source: SourceType, private val rate: Rate) : RateSource {
        override suspend fun fetch(): List<Rate> = listOf(rate)
    }

    @Test
    fun theAppClient_readsEverySourceFromTheServer_andGets304sAfterwards() = runBlocking {
        val scope = CoroutineScope(Job() + Dispatchers.Default)
        val poller = RatesPoller(
            listOf(
                StaticSource(SourceType.TRUNCGIL, BuySellRate(RateType.EUR, buy = 48.1f, sell = 48.3f)),
                StaticSource(SourceType.ALTININ, AvgRate(RateType.USD, 41.5f)),
            ),
            interval = { 60.seconds },
        )
        poller.start(scope)
        poller.latest.first { it.events.size == 2 }

        val server = embeddedServer(Netty, port = 0) { ratesApi(poller) }.start()
        try {
            val port = server.engine.resolvedConnectors().first().port
            val codes = mutableListOf<Int>()
            val http = OkHttpClient.Builder()
                .addNetworkInterceptor { chain -> chain.proceed(chain.request()).also { codes += it.code } }
                .build()
            val client = RatesServerClient(http, reuseForMillis = 0)
            val base = "http://localhost:$port/"

            assertEquals(listOf(AvgRate(RateType.USD, 41.5f)), client.rates(base, SourceType.ALTININ))
            assertEquals(listOf(BuySellRate(RateType.EUR, 48.1f, 48.3f)), client.rates(base, SourceType.TRUNCGIL))
            assertEquals(listOf(200, 304), codes)
        } finally {
            server.stop()
            scope.cancel()
        }
    }
}
