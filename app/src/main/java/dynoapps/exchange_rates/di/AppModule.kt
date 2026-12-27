package dynoapps.exchange_rates.di

import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import dynoapps.exchange_rates.AppDatabase
import dynoapps.exchange_rates.AppInfo
import dynoapps.exchange_rates.BuildConfig
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.ResumedPollingTracker
import dynoapps.exchange_rates.ValueLabels
import dynoapps.exchange_rates.alarm.AlarmNotificationAccess
import dynoapps.exchange_rates.alarm.AlarmNotifier
import dynoapps.exchange_rates.alarm.DefaultAlarmNotificationAccess
import dynoapps.exchange_rates.alarm.NotificationAlarmNotifier
import dynoapps.exchange_rates.time.intervalLabel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

/** The whole dependency graph, which `App` starts Koin with. `AppModulesTest` checks that it is complete. */
val appModules: List<Module>
    get() = commonModules + androidModule + networkModule

/** What [commonModules] need from Android, and what only Android has. */
private val androidModule = module {

    single<AppInfo> {
        AppInfo(
            name = androidContext().getString(R.string.app_name),
            version = BuildConfig.VERSION_NAME.substringBefore(' '),
            ratesServerUrl = BuildConfig.RATES_SERVER_URL,
        )
    }

    single<AppDatabase> { Room.databaseBuilder(androidContext(), AppDatabase::class.java, "alarms").build() }

    // The settings DataStore. On first use it takes over the values from the default
    // SharedPreferences file that older versions saved them in, and deletes that file.
    single<DataStore<Preferences>> {
        val context = androidContext()
        PreferenceDataStoreFactory.create(
            migrations = listOf(SharedPreferencesMigration(context, "${context.packageName}_preferences")),
            produceFile = { context.preferencesDataStoreFile("settings") },
        )
    }

    single<ElapsedTime> { ElapsedTime(SystemClock::elapsedRealtime) }

    // These texts come from Android's resources, not the screens' own: they are needed at app start,
    // on the main thread, before those are ready.
    single<IntervalLabels> {
        val resources = androidContext().resources
        IntervalLabels { it.intervalLabel(resources) }
    }

    // Made anew for each user of them, not a singleton: they follow the device's language.
    factory<ValueLabels> {
        val context = androidContext()
        ValueLabels(sell = context.getString(R.string.sell), buy = context.getString(R.string.buy))
    }

    factory<ResumedPollingTracker> { ResumedPollingTracker(get(), get()) }

    factory<AlarmNotifier> { NotificationAlarmNotifier(androidContext(), get()) }

    factory<AlarmNotificationAccess> { DefaultAlarmNotificationAccess(androidContext()) }
}
