package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.network.RateServiceFactory
import dynoapps.exchange_rates.provider.BigparaRateSource
import dynoapps.exchange_rates.provider.BloombergRateSource
import dynoapps.exchange_rates.provider.TcmbRateSource
import dynoapps.exchange_rates.provider.TruncgilRateSource
import dynoapps.exchange_rates.provider.YapiKrediRateSource
import dynoapps.exchange_rates.provider.YorumlarRateSource
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Starts the rates server. Settings come from the environment:
 * - `PORT`: the HTTP port, 8080 by default;
 * - `FRESH_FOR_SECONDS`: how old market rates may get before a request refetches them, 10 by
 *   default. TCMB publishes once a day, so its rates are kept for 15 minutes.
 * - `REQUESTS_PER_MINUTE`: how many requests a minute each client address may make, 120 by default.
 *
 * Sources are fetched only when a client asks, so the server can sleep while nobody does.
 */
fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    val marketFreshFor = (System.getenv("FRESH_FOR_SECONDS")?.toLongOrNull() ?: 10).seconds
    val requestsPerMinute = System.getenv("REQUESTS_PER_MINUTE")?.toIntOrNull() ?: DEFAULT_REQUESTS_PER_MINUTE

    val services = RateServiceFactory(RateServiceFactory.httpClient())
    val sources = listOf(
        YorumlarRateSource(services.yorumlar()),
        BigparaRateSource(services.bigpara()),
        YapiKrediRateSource(services.yapiKredi()),
        BloombergRateSource(services.bloomberg()),
        TruncgilRateSource(services.truncgil()),
        TcmbRateSource(services.tcmb()),
    )
    val rates = RatesCache(
        sources,
        freshFor = { if (it == SourceType.TCMB) 15.minutes else marketFreshFor },
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    )

    embeddedServer(Netty, port = port) { ratesApi(rates, requestsPerMinute = requestsPerMinute) }.start(wait = true)
}
