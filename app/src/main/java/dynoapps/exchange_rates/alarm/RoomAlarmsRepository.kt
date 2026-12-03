package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.Prefs
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.di.ApplicationScope
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn

/**
 * [AlarmsRepository] backed by the Room database. [alarms] observes the table from creation, in
 * [scope], so its value is current whenever the app is running: going to the background relies on
 * it to decide whether to start the polling service. Room runs the queries on its own threads.
 */
@Singleton
class RoomAlarmsRepository @Inject constructor(
    private val dao: AlarmDao,
    private val sourcesRepository: SourcesRepository,
    @ApplicationScope scope: CoroutineScope,
) : AlarmsRepository {

    override val alarms: StateFlow<List<Alarm>> = dao.observeAll()
        .catch { e ->
            Timber.tag(TAG).e(e, "Loading alarms failed")
            emit(emptyList())
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _alarmsEnabled = MutableStateFlow(Prefs.isAlarmEnabled())
    override val alarmsEnabled: StateFlow<Boolean> = _alarmsEnabled.asStateFlow()

    override suspend fun add(alarm: Alarm): Alarm {
        alarm.id = dao.insert(alarm)
        return alarm
    }

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun setEnabled(id: Long, enabled: Boolean) {
        dao.setEnabled(id, enabled)
    }

    override fun setAlarmsEnabled(enabled: Boolean) {
        Prefs.saveAlarmEnabled(enabled)
        _alarmsEnabled.value = enabled
    }

    override fun hasAnyActive(): Boolean {
        if (!alarmsEnabled.value) return false
        val enabledSources = sourcesRepository.sources.value.filter { it.isEnabled }.map { it.type }.toSet()
        return alarms.value.any { it.isEnabled && it.sourceType in enabledSources }
    }

    private companion object {
        const val TAG = "AlarmsRepository"
    }
}
