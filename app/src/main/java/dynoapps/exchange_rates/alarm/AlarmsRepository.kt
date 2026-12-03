package dynoapps.exchange_rates.alarm

import kotlinx.coroutines.flow.StateFlow

/** The user's price alarms. The source of truth is the database; [alarms] always mirrors it. */
interface AlarmsRepository {

    /** Every stored alarm, updated whenever the database changes. Empty until the first load. */
    val alarms: StateFlow<List<Alarm>>

    /** The master switch: when off, no alarm fires. */
    val alarmsEnabled: StateFlow<Boolean>

    /** Stores [alarm] and returns it with its new ID. */
    suspend fun add(alarm: Alarm): Alarm

    suspend fun delete(id: Long)

    suspend fun setEnabled(id: Long, enabled: Boolean)

    fun setAlarmsEnabled(enabled: Boolean)

    /** True if alarms are on and any enabled alarm belongs to an enabled source. */
    fun hasAnyActive(): Boolean
}
