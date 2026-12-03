package dynoapps.exchange_rates

import android.content.Context
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.alarm.RoomAlarmsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Builds the app's long-lived objects once and hands them to whoever needs them, so classes get
 * their dependencies through constructors instead of reaching into singletons.
 */
class AppContainer(context: Context) {

    /**
     * Scope for work that must outlive a screen, such as writing an alarm. It lives as long as the
     * process. Main.immediate: started on the main thread, work runs right away until it first
     * suspends.
     */
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database: AppDatabase by lazy { AppDatabase.getInstance(context) }

    val alarmsRepository: AlarmsRepository by lazy {
        RoomAlarmsRepository(database.alarm(), applicationScope)
    }
}
