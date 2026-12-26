package dynoapps.exchange_rates.alarm

import co.touchlab.kermit.Logger
import dynoapps.exchange_rates.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * [AlarmsRepository] backed by the Room database. [alarms] observes the table from creation, in
 * [scope], so its value is current whenever the app is running: going to the background relies on
 * it to decide whether to start the polling service. Room runs the queries on its own threads.
 */
class RoomAlarmsRepository(
    private val dao: AlarmDao,
    private val settings: SettingsRepository,
    scope: CoroutineScope,
) : AlarmsRepository {

    override val alarms: StateFlow<List<Alarm>> = dao.observeAll()
        .map { entities -> entities.mapNotNull { it.toAlarm() } }
        .catch { e ->
            Logger.withTag(TAG).e(e) { "Loading alarms failed" }
            emit(emptyList())
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    override val alarmsEnabled: StateFlow<Boolean> = settings.alarmsEnabled

    override suspend fun add(alarm: Alarm): Alarm = alarm.copy(id = dao.insert(alarm.toEntity()))

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun setEnabled(id: Long, enabled: Boolean) {
        dao.setEnabled(id, enabled)
    }

    override fun setAlarmsEnabled(enabled: Boolean) {
        settings.setAlarmsEnabled(enabled)
    }

    private companion object {
        const val TAG = "AlarmsRepository"
    }
}
