package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.settings.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import timber.log.Timber

/**
 * [AlarmsRepository] backed by the Room database. [alarms] observes the table from creation, in
 * [scope], so its value is current whenever the app is running: going to the background relies on
 * it to decide whether to start the polling service. Room runs the queries on its own threads.
 */
@Singleton
class RoomAlarmsRepository @Inject constructor(
    private val dao: AlarmDao,
    private val sourcesRepository: SourcesRepository,
    private val settings: SettingsRepository,
    @ApplicationScope scope: CoroutineScope,
) : AlarmsRepository {

    override val alarms: StateFlow<List<Alarm>> = dao.observeAll()
        // Alarms of removed sources can never fire, so they are left out.
        .map { entities -> entities.mapNotNull { it.toAlarm() } }
        .catch { e ->
            Timber.tag(TAG).e(e, "Loading alarms failed")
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

    override fun hasAnyActive(): Boolean {
        if (!alarmsEnabled.value) return false
        val enabledSources = sourcesRepository.sources.value.filter { it.isEnabled }.map { it.type }.toSet()
        return alarms.value.any { it.isEnabled && it.source in enabledSources }
    }

    private companion object {
        const val TAG = "AlarmsRepository"
    }
}
