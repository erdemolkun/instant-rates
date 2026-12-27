package dynoapps.exchange_rates.alarm

import kotlinx.coroutines.flow.StateFlow

/** Whether a fired alarm can show its notification. */
interface AlarmNotificationAccess {

    /** As of the last [refresh]. */
    val canNotify: StateFlow<Boolean>

    /** Looks again: the user may have changed it in the system's settings. */
    fun refresh()
}
