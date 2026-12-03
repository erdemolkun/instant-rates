package dynoapps.exchange_rates.alarm

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dynoapps.exchange_rates.SourcesManager
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.util.RateUtils
import dynoapps.exchange_rates.util.launchLogging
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
    @ColorInt val sourceColor: Int?,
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
 * [findSource] and [formatValue] are replaced in tests; part 2 of
 * docs/plans/repositories-and-stateflow.md replaces [findSource] with a sources repository.
 */
class AlarmsViewModel(
    private val repository: AlarmsRepository,
    private val applicationScope: CoroutineScope,
    private val findSource: (sourceType: Int) -> CurrencySource? = SourcesManager::getSource,
    private val formatValue: (value: Float?, rateType: Int) -> String = RateUtils::valueToUI,
) : ViewModel() {

    val uiState: StateFlow<AlarmsUiState> =
        combine(repository.alarms, repository.alarmsEnabled, ::toUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                toUiState(repository.alarms.value, repository.alarmsEnabled.value),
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

    private fun toUiState(alarms: List<Alarm>, alarmsEnabled: Boolean) = AlarmsUiState(
        items = alarms.sortedWith(Alarm.COMPARATOR).map(::toItemState),
        alarmsEnabled = alarmsEnabled,
    )

    private fun toItemState(alarm: Alarm): AlarmItemState {
        val source = findSource(alarm.sourceType)
        return AlarmItemState(
            id = alarm.id,
            isAbove = alarm.isAbove,
            value = formatValue(alarm.value, alarm.rateType),
            rateIcon = RateUtils.getRateIcon(alarm.rateType).takeIf { it != -1 },
            sourceName = source?.name,
            sourceColor = source?.color,
            isEnabled = alarm.isEnabled,
        )
    }

    private companion object {
        const val TAG = "AlarmsViewModel"

        /** Keeps the flows running across a configuration change. */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
