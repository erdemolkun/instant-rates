package com.dynoapps.currencies.di

import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.dynoapps.currencies.AppDatabase
import com.dynoapps.currencies.AppInfo
import com.dynoapps.currencies.BuildConfig
import com.dynoapps.currencies.R
import com.dynoapps.currencies.ResumedPollingTracker
import com.dynoapps.currencies.alarm.AlarmNotificationAccess
import com.dynoapps.currencies.alarm.AlarmNotifier
import com.dynoapps.currencies.alarm.DefaultAlarmNotificationAccess
import com.dynoapps.currencies.alarm.NotificationAlarmNotifier
import com.dynoapps.currencies.time.intervalLabel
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

    // From Android's resources, not the screens' own: they are needed at app start, on the main
    // thread, before those are ready.
    single<IntervalLabels> {
        val resources = androidContext().resources
        IntervalLabels { it.intervalLabel(resources) }
    }

    factory<ResumedPollingTracker> { ResumedPollingTracker(get(), get()) }

    factory<AlarmNotifier> { NotificationAlarmNotifier(androidContext(), get()) }

    factory<AlarmNotificationAccess> { DefaultAlarmNotificationAccess(androidContext()) }
}
