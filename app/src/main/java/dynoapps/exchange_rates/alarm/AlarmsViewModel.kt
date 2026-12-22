package dynoapps.exchange_rates.alarm

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourceColor
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.model.rates.icon
import dynoapps.exchange_rates.util.RateFormatter
import dynoapps.exchange_rates.util.launchLogging
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** One alarm as the alarms screen shows it. */
data class AlarmItemState(
    val id: Long,
    val isAbove: Boolean,
    val value: String,
    @DrawableRes val rateIcon: Int?,
    val sourceName: String?,
    val sourceColor: SourceColor?,
    val isEnabled: Boolean,
)

/** Everything the alarms screen shows. */
data class AlarmsUiState(
    /** The alarms, sorted by [Alarm.COMPARATOR]. */
    val items: List<AlarmItemState>,
    /** The master switch: when off, no alarm fires. */
    val alarmsEnabled: Boolean,
)

/**
 * State of the alarms screen, read from [repository]. Changes are written to the repository and
 * come back through its flows, so the screen always shows what is stored.
 *
 * Writes run in [applicationScope], so leaving the screen right away doesn't cancel them.
 */
@HiltViewModel
class AlarmsViewModel @Inject constructor(
    private val repository: AlarmsRepository,
    private val sourcesRepository: SourcesRepository,
    @ApplicationScope private val applicationScope: CoroutineScope,
    private val formatter: RateFormatter,
    private val notificationAccess: AlarmNotificationAccess,
) : ViewModel() {

    /** Whether a fired alarm can show its notification; check again when the screen resumes. */
    fun canNotify(): Boolean = notificationAccess.canNotify()

    val uiState: StateFlow<AlarmsUiState> =
        combine(repository.alarms, repository.alarmsEnabled, sourcesRepository.sources, ::toUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                toUiState(repository.alarms.value, repository.alarmsEnabled.value, sourcesRepository.sources.value),
            )

    fun setAlarmsEnabled(enabled: Boolean) {
        repository.setAlarmsEnabled(enabled)
    }

    fun setAlarmEnabled(id: Long, enabled: Boolean) {
        applicationScope.launchLogging(TAG, "Updating alarm failed") { repository.setEnabled(id, enabled) }
    }

    fun deleteAlarm(id: Long) {
        applicationScope.launchLogging(TAG, "Deleting alarm failed") { repository.delete(id) }
    }

    private fun toUiState(alarms: List<Alarm>, alarmsEnabled: Boolean, sources: List<CurrencySource>) = AlarmsUiState(
        // Alarms of removed sources can never fire, so they are left out once the list is known.
        items = alarms.filter { alarm -> sources.isEmpty() || sources.any { it.type == alarm.source } }
            .sortedWith(Alarm.COMPARATOR)
            .map { alarm -> toItemState(alarm, sources.firstOrNull { it.type == alarm.source }) },
        alarmsEnabled = alarmsEnabled,
    )

    private fun toItemState(alarm: Alarm, source: CurrencySource?) = AlarmItemState(
        id = alarm.id,
        isAbove = alarm.isAbove,
        value = formatter.format(alarm.value, alarm.rateType),
        rateIcon = alarm.rateType.icon,
        sourceName = source?.name,
        sourceColor = source?.color,
        isEnabled = alarm.isEnabled,
    )

    private companion object {
        const val TAG = "AlarmsViewModel"

        /** Keeps the flows running across a configuration change. */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
