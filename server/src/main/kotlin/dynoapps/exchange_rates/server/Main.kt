package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.network.RateServiceFactory
import dynoapps.exchange_rates.provider.BigparaRateSource
import dynoapps.exchange_rates.provider.BloombergRateSource
import dynoapps.exchange_rates.provider.RateSource
import dynoapps.exchange_rates.provider.TcmbRateSource
import dynoapps.exchange_rates.provider.YapiKrediRateSource
import dynoapps.exchange_rates.provider.YorumlarRateSource
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.slf4j.LoggerFactory

/**
 * Starts the rates server. Settings come from the environment:
 * - `PORT`: the HTTP port, 8080 by default;
 * - `FRESH_FOR_SECONDS`: how old market rates may get before a request refetches them, 10 by
 *   default. TCMB publishes once a day, so its rates are kept for 15 minutes.
 * - `REQUESTS_PER_MINUTE`: how many requests a minute each client address may make, 120 by default.
 * - `APP_CHECK`: `off`, `monitor` (check and count Firebase App Check tokens, answer everyone) or
 *   `enforce` (answer only requests with a valid token); `off` by default.
 * - `FIREBASE_PROJECT_NUMBER`: the Firebase project the tokens must be issued for, needed unless
 *   `APP_CHECK` is `off`.
 *
 * Sources are fetched only when a client asks, so the server can sleep while nobody does.
 */
fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    val marketFreshFor = (System.getenv("FRESH_FOR_SECONDS")?.toLongOrNull() ?: 10).seconds
    val requestsPerMinute = System.getenv("REQUESTS_PER_MINUTE")?.toIntOrNull() ?: DEFAULT_REQUESTS_PER_MINUTE
    val appCheck = appCheckFromEnvironment()

    val rates = RatesCache(
        rateSources(),
        freshFor = { if (it == Sources.TCMB) 15.minutes else marketFreshFor },
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    )

    embeddedServer(Netty, port = port) { ratesApi(rates, requestsPerMinute = requestsPerMinute, appCheck = appCheck) }.start(wait = true)
}

/** Every source, each fetching its site when asked. Clients see the ones [SOURCE_CATALOG] describes. */
internal fun rateSources(): List<RateSource> {
    val services = RateServiceFactory(RateServiceFactory.httpClient())
    return listOf(
        YorumlarRateSource(services.yorumlar()),
        BigparaRateSource(services.bigpara()),
        YapiKrediRateSource(services.yapiKredi()),
        BloombergRateSource(services.bloomberg()),
        TcmbRateSource(services.tcmb()),
    )
}

/** The App Check policy from `APP_CHECK` and `FIREBASE_PROJECT_NUMBER`; off if either is missing. */
private fun appCheckFromEnvironment(): AppCheck {
    val log = LoggerFactory.getLogger("dynoapps.exchange_rates.server.Main")
    val mode = System.getenv("APP_CHECK")?.trim()?.uppercase()?.let { name ->
        AppCheckMode.entries.firstOrNull { it.name == name } ?: error("Unknown APP_CHECK: $name")
    } ?: AppCheckMode.OFF
    val projectNumber = System.getenv("FIREBASE_PROJECT_NUMBER")?.trim()?.takeIf { it.isNotEmpty() }
    if (mode != AppCheckMode.OFF && projectNumber == null) {
        log.warn("APP_CHECK is {} but FIREBASE_PROJECT_NUMBER is not set: App Check is off", mode)
        return AppCheck.OFF
    }
    log.info("App Check: {}", mode)
    return AppCheck(mode, projectNumber?.let { AppCheckVerifier(it) })
}
