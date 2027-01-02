package com.dynoapps.currencies.server

import com.dynoapps.currencies.api.RatesServerClient
import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.AvgRate
import com.dynoapps.currencies.model.rates.BuySellRate
import com.dynoapps.currencies.model.rates.Rate
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.provider.RateSource
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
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
        val rates = RatesCache(
            listOf(
                StaticSource(Sources.YAPIKREDI, BuySellRate(RateType.EUR, buy = 48.1f, sell = 48.3f)),
                StaticSource(Sources.ALTININ, AvgRate(RateType.USD, 41.5f)),
            ),
            freshFor = { 60.seconds },
            scope = scope,
        )

        val server = embeddedServer(Netty, port = 0) { ratesApi(rates) }.start()
        try {
            val port = server.engine.resolvedConnectors().first().port
            val codes = mutableListOf<Int>()
            val http = HttpClient(OkHttp) {
                engine { addNetworkInterceptor { chain -> chain.proceed(chain.request()).also { codes += it.code } } }
            }
            val client = RatesServerClient({ http }, reuseForMillis = 0)
            val base = "http://localhost:$port/"

            assertEquals(listOf(AvgRate(RateType.USD, 41.5f)), client.rates(base, Sources.ALTININ))
            assertEquals(listOf(BuySellRate(RateType.EUR, 48.1f, 48.3f)), client.rates(base, Sources.YAPIKREDI))
            assertEquals(listOf(200, 304), codes)
        } finally {
            server.stop()
            scope.cancel()
        }
    }
}
