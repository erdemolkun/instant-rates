package com.dynoapps.currencies.di

import com.dynoapps.currencies.AppDatabase
import com.dynoapps.currencies.AppInfo
import com.dynoapps.currencies.ValueLabels
import com.dynoapps.currencies.alarm.AlarmChecker
import com.dynoapps.currencies.alarm.AlarmDao
import com.dynoapps.currencies.alarm.AlarmsRepository
import com.dynoapps.currencies.alarm.RoomAlarmsRepository
import com.dynoapps.currencies.api.RatesServerClient
import com.dynoapps.currencies.data.DefaultSourcesRepository
import com.dynoapps.currencies.data.PollingRatesRepository
import com.dynoapps.currencies.data.RatesRepository
import com.dynoapps.currencies.data.SourcesRepository
import com.dynoapps.currencies.provider.RateSourceFactory
import com.dynoapps.currencies.provider.ServerRateSource
import com.dynoapps.currencies.settings.DataStoreSettingsRepository
import com.dynoapps.currencies.settings.SettingsRepository
import com.dynoapps.currencies.time.PollingIntervalManager
import com.dynoapps.currencies.time.PollingIntervals
import com.dynoapps.currencies.ui.resources.*
import com.dynoapps.currencies.util.DefaultRateFormatter
import com.dynoapps.currencies.util.RateFormatter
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
