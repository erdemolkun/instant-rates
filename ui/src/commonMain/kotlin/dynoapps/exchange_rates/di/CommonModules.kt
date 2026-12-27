package dynoapps.exchange_rates.di

import dynoapps.exchange_rates.AppDatabase
import dynoapps.exchange_rates.AppInfo
import dynoapps.exchange_rates.ValueLabels
import dynoapps.exchange_rates.alarm.AlarmChecker
import dynoapps.exchange_rates.alarm.AlarmDao
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.alarm.RoomAlarmsRepository
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.DefaultSourcesRepository
import dynoapps.exchange_rates.data.PollingRatesRepository
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.provider.RateSourceFactory
import dynoapps.exchange_rates.provider.ServerRateSource
import dynoapps.exchange_rates.settings.DataStoreSettingsRepository
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.time.PollingIntervalManager
import dynoapps.exchange_rates.time.PollingIntervals
import dynoapps.exchange_rates.ui.resources.*
import dynoapps.exchange_rates.util.DefaultRateFormatter
import dynoapps.exchange_rates.util.RateFormatter
import io.ktor.client.HttpClient
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * What is the same on every platform. The platform's own modules add what these need from it: an
 * [AppInfo], the [AppDatabase], the settings' `DataStore`, the [HttpClient], an [ElapsedTime],
 * [IntervalLabels], and the `AlarmNotifier` and `AlarmNotificationAccess`.
 */
val commonModules: List<Module>
    get() = listOf(dataModule, viewModelsModule)

/** The milliseconds since some fixed time, also counting while the phone sleeps. */
fun interface ElapsedTime {
    fun millis(): Long
}

/** A short label for a polling interval, such as "10 secs". */
fun interface IntervalLabels {
    fun label(interval: Duration): String
}

/** The settings, sources, rates and alarms. */
private val dataModule = module {

    // Main.immediate: started on the main thread, work runs right away until it first suspends.
    single<CoroutineScope>(ApplicationScope) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }

    single<SettingsRepository> { DataStoreSettingsRepository(get(), get(ApplicationScope)) }

    factory<AlarmDao> { get<AppDatabase>().alarm() }

    single<AlarmsRepository> { RoomAlarmsRepository(get(), get(), get(ApplicationScope)) }

    single<AlarmChecker> { AlarmChecker(get(), get(ApplicationScope), get()) }

    single<RatesServerClient> {
        // The client is made on the first request rather than at app start, off the main thread: on
        // Android, making it loads the TLS trust store.
        val client by inject<HttpClient>()
        RatesServerClient({ client })
    }

    // The sources are polled from the rates server. Only the server fetches their sites, and it also
    // says which sources there are.
    factory<RateSourceFactory> {
        val server = get<RatesServerClient>()
        val url = get<AppInfo>().ratesServerUrl
        RateSourceFactory { ServerRateSource(it, url, server) }
    }

    single<SourcesRepository> {
        val server = get<RatesServerClient>()
        val url = get<AppInfo>().ratesServerUrl
        DefaultSourcesRepository(
            settings = get(),
            scope = get(ApplicationScope),
            fetch = { server.sources(url) },
            clock = get<ElapsedTime>()::millis,
        )
    }

    single<PollingIntervals> { PollingIntervalManager(get(), get(ApplicationScope), get<IntervalLabels>()::label) }

    single<RatesRepository> { PollingRatesRepository(get(), get(), get(), get(), get(ApplicationScope)) }

    // Made anew for each user of them, not singletons: both follow the device's language.
    factory<RateFormatter> { DefaultRateFormatter() }

    factory<ValueLabels> { runBlocking { ValueLabels(sell = getString(Res.string.sell), buy = getString(Res.string.buy)) } }
}
