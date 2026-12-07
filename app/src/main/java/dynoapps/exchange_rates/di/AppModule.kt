package dynoapps.exchange_rates.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dynoapps.exchange_rates.AppDatabase
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.ValueLabels
import dynoapps.exchange_rates.alarm.AlarmDao
import dynoapps.exchange_rates.alarm.AlarmNotificationAccess
import dynoapps.exchange_rates.alarm.AlarmNotifier
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.alarm.DefaultAlarmNotificationAccess
import dynoapps.exchange_rates.alarm.NotificationAlarmNotifier
import dynoapps.exchange_rates.alarm.RoomAlarmsRepository
import dynoapps.exchange_rates.data.DefaultSourcesRepository
import dynoapps.exchange_rates.data.PollingRatesRepository
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.settings.DataStoreSettingsRepository
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.time.PollingIntervalManager
import dynoapps.exchange_rates.time.PollingIntervals
import dynoapps.exchange_rates.util.DefaultRateFormatter
import dynoapps.exchange_rates.util.RateFormatter
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The app's singletons and the implementations behind its interfaces. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    abstract fun alarmsRepository(impl: RoomAlarmsRepository): AlarmsRepository

    @Binds
    abstract fun sourcesRepository(impl: DefaultSourcesRepository): SourcesRepository

    @Binds
    abstract fun ratesRepository(impl: PollingRatesRepository): RatesRepository

    @Binds
    abstract fun alarmNotifier(impl: NotificationAlarmNotifier): AlarmNotifier

    @Binds
    abstract fun alarmNotificationAccess(impl: DefaultAlarmNotificationAccess): AlarmNotificationAccess

    @Binds
    abstract fun settingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun pollingIntervals(impl: PollingIntervalManager): PollingIntervals

    @Binds
    abstract fun rateFormatter(impl: DefaultRateFormatter): RateFormatter

    companion object {

        // Main.immediate: started on the main thread, work runs right away until it first suspends.
        @Provides
        @Singleton
        @ApplicationScope
        fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        @Provides
        @Singleton
        fun database(@ApplicationContext context: Context): AppDatabase = AppDatabase.getInstance(context)

        @Provides
        fun alarmDao(database: AppDatabase): AlarmDao = database.alarm()

        /**
         * The settings DataStore. On first use it takes over the values from the default
         * SharedPreferences file that older versions saved them in, and deletes that file.
         */
        @Provides
        @Singleton
        fun settingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(
                migrations = listOf(SharedPreferencesMigration(context, "${context.packageName}_preferences")),
                produceFile = { context.preferencesDataStoreFile("settings") },
            )

        @Provides
        fun valueLabels(@ApplicationContext context: Context): ValueLabels =
            ValueLabels(sell = context.getString(R.string.sell), buy = context.getString(R.string.buy))
    }
}
