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
 * - `POLL_INTERVAL_SECONDS`: how often market sources are fetched, 15 by default. TCMB publishes
 *   once a day, so it is fetched every 15 minutes.
 */
fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    val marketInterval = (System.getenv("POLL_INTERVAL_SECONDS")?.toLongOrNull() ?: 15).seconds

    val services = RateServiceFactory(RateServiceFactory.httpClient())
    val sources = listOf(
        YorumlarRateSource(services.yorumlar()),
        BigparaRateSource(services.bigpara()),
        YapiKrediRateSource(services.yapiKredi()),
        BloombergRateSource(services.bloomberg()),
        TruncgilRateSource(services.truncgil()),
        TcmbRateSource(services.tcmb()),
    )
    val poller = RatesPoller(sources, interval = { if (it == SourceType.TCMB) 15.minutes else marketInterval })
    poller.start(CoroutineScope(SupervisorJob() + Dispatchers.IO))

    embeddedServer(Netty, port = port) { ratesApi(poller) }.start(wait = true)
}
