package dynoapps.exchange_rates.alarm

import androidx.activity.ComponentActivity
import dynoapps.exchange_rates.appContainer
import dynoapps.exchange_rates.interfaces.ValueType
import dynoapps.exchange_rates.ui.compose.showComposeDialog
import dynoapps.exchange_rates.util.launchLogging

/** The "add alarm" dialog. */
object AlarmManager {
    private const val TAG = "AlarmManager"

    /**
     * Shows the dialog, preselecting [sourceType], [rateType] and [defaultValue] when given.
     * The saved alarm reaches screens through [AlarmsRepository.alarms].
     */
    fun addAlarmDialog(
        activity: ComponentActivity,
        sourceType: Int = -1,
        rateType: Int = -1,
        valueType: Int = ValueType.NONE,
        defaultValue: Float? = null,
    ) {
        // The sources can't change while the dialog is open, so read them once.
        val container = activity.appContainer
        val sources = container.sourcesRepository.sources.value.filter { it.isEnabled }
        activity.showComposeDialog { dismiss ->
            AddAlarmDialog(
                sources = sources,
                initialSourceType = sourceType,
                initialRateType = rateType,
                initialValue = defaultValue?.let(::alarmInputText).orEmpty(),
                onAdd = { value, isAbove, selectedSourceType, selectedRateType ->
                    val alarm = Alarm().apply {
                        this.value = value
                        this.isAbove = isAbove
                        this.sourceType = selectedSourceType
                        this.rateType = selectedRateType
                        value_type = valueType
                    }
                    // In the app scope, so the write finishes even if the screen is closed.
                    container.applicationScope.launchLogging(TAG, "Saving alarm failed") {
                        container.alarmsRepository.add(alarm)
                    }
                    dismiss()
                },
                onDismiss = dismiss,
            )
        }
    }
}
