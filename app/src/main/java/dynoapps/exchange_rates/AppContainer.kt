package dynoapps.exchange_rates

import android.content.Context
import dynoapps.exchange_rates.alarm.AlarmChecker
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.alarm.RoomAlarmsRepository
import dynoapps.exchange_rates.data.DefaultSourcesRepository
import dynoapps.exchange_rates.data.PollingRatesRepository
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.notification.NotificationHelper
import dynoapps.exchange_rates.time.PollingIntervals
import dynoapps.exchange_rates.time.TimeIntervalManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Builds the app's long-lived objects once and hands them to whoever needs them, so classes get
 * their dependencies through constructors instead of reaching into singletons.
 */
class AppContainer(private val context: Context) {

    /**
     * Scope for work that must outlive a screen, such as writing an alarm. It lives as long as the
     * process. Main.immediate: started on the main thread, work runs right away until it first
     * suspends.
     */
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database: AppDatabase by lazy { AppDatabase.getInstance(context) }

    val sourcesRepository: SourcesRepository by lazy { DefaultSourcesRepository(context) }

    val alarmsRepository: AlarmsRepository by lazy {
        RoomAlarmsRepository(database.alarm(), sourcesRepository, applicationScope)
    }

    val pollingIntervals: PollingIntervals get() = TimeIntervalManager

    val ratesRepository: RatesRepository by lazy {
        PollingRatesRepository(sourcesRepository, alarmsRepository, pollingIntervals, applicationScope)
    }

    /** Fires alarms on every fetch. Started on first access, which [App] does at launch. */
    val alarmChecker: AlarmChecker by lazy {
        AlarmChecker(alarmsRepository, applicationScope) { triggered ->
            val sourceName = sourcesRepository.source(triggered.alarm.sourceType)?.name.orEmpty()
            NotificationHelper.showTriggeredAlarm(context, triggered, sourceName)
        }.also { it.start(ratesRepository.rateEvents) }
    }
}
