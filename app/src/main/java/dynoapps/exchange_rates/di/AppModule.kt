package dynoapps.exchange_rates.di

import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import dynoapps.exchange_rates.AppDatabase
import dynoapps.exchange_rates.BuildConfig
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.ResumedPollingTracker
import dynoapps.exchange_rates.ValueLabels
import dynoapps.exchange_rates.alarm.AlarmChecker
import dynoapps.exchange_rates.alarm.AlarmDao
import dynoapps.exchange_rates.alarm.AlarmNotificationAccess
import dynoapps.exchange_rates.alarm.AlarmNotifier
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.alarm.DefaultAlarmNotificationAccess
import dynoapps.exchange_rates.alarm.NotificationAlarmNotifier
import dynoapps.exchange_rates.alarm.RoomAlarmsRepository
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.DefaultSourcesRepository
import dynoapps.exchange_rates.data.PollingRatesRepository
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.settings.DataStoreSettingsRepository
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.time.PollingIntervalManager
import dynoapps.exchange_rates.time.PollingIntervals
import dynoapps.exchange_rates.time.intervalLabel
import dynoapps.exchange_rates.util.DefaultRateFormatter
import dynoapps.exchange_rates.util.RateFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

/** The whole dependency graph, which `App` starts Koin with. `AppModulesTest` checks that it is complete. */
val appModules: List<Module>
    get() = listOf(appModule, networkModule, rateSourcesModule, viewModelsModule)

/** The app's singletons and the implementations behind its interfaces. */
val appModule = module {

    // Main.immediate: started on the main thread, work runs right away until it first suspends.
    single<CoroutineScope>(ApplicationScope) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }

    single<AppDatabase> { Room.databaseBuilder(androidContext(), AppDatabase::class.java, "alarms").build() }

    factory<AlarmDao> { get<AppDatabase>().alarm() }

    // The settings DataStore. On first use it takes over the values from the default
    // SharedPreferences file that older versions saved them in, and deletes that file.
    single<DataStore<Preferences>> {
        val context = androidContext()
        PreferenceDataStoreFactory.create(
            migrations = listOf(SharedPreferencesMigration(context, "${context.packageName}_preferences")),
            produceFile = { context.preferencesDataStoreFile("settings") },
        )
    }

    single<SettingsRepository> { DataStoreSettingsRepository(get(), get(ApplicationScope)) }

    single<AlarmsRepository> { RoomAlarmsRepository(get(), get(), get(ApplicationScope)) }

    single<SourcesRepository> {
        val server = get<RatesServerClient>()
        DefaultSourcesRepository(
            settings = get(),
            scope = get(ApplicationScope),
            fetch = { server.sources(BuildConfig.RATES_SERVER_URL) },
            clock = SystemClock::elapsedRealtime,
        )
    }

    single<RatesRepository> { PollingRatesRepository(get(), get(), get(), get(), get(ApplicationScope)) }

    single<PollingIntervals> {
        val resources = androidContext().resources
        PollingIntervalManager(get(), get(ApplicationScope), label = { it.intervalLabel(resources) })
    }

    single<AlarmChecker> { AlarmChecker(get(), get(ApplicationScope), get()) }

    factory<ResumedPollingTracker> { ResumedPollingTracker(get(), get()) }

    factory<AlarmNotifier> { NotificationAlarmNotifier(androidContext(), get()) }

    factory<AlarmNotificationAccess> { DefaultAlarmNotificationAccess(androidContext()) }

    // Made anew for each user of them, not singletons: both follow the device's language.
    factory<RateFormatter> { DefaultRateFormatter() }

    factory<ValueLabels> {
        val context = androidContext()
        ValueLabels(sell = context.getString(R.string.sell), buy = context.getString(R.string.buy))
    }
}
