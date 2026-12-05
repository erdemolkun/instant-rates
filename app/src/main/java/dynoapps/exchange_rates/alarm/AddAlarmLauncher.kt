package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.BaseActivity
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.interfaces.ValueType
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.ui.compose.showComposeDialog
import dynoapps.exchange_rates.util.launchLogging
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

/** Shows the "add alarm" dialog and saves the alarm the user enters. */
class AddAlarmLauncher @Inject constructor(
    private val sourcesRepository: SourcesRepository,
    private val alarmsRepository: AlarmsRepository,
    private val settings: SettingsRepository,
    @ApplicationScope private val applicationScope: CoroutineScope,
) {

    /**
     * Shows the dialog over [activity], preselecting [sourceType], [rateType] and [defaultValue]
     * when given. The saved alarm reaches screens through [AlarmsRepository.alarms].
     */
    fun show(
        activity: BaseActivity,
        sourceType: Int = -1,
        rateType: Int = -1,
        valueType: Int = ValueType.NONE,
        defaultValue: Float? = null,
    ) {
        // The sources can't change while the dialog is open, so read them once.
        val sources = sourcesRepository.sources.value.filter { it.isEnabled }
        activity.showComposeDialog(settings.themeMode) { dismiss ->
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
                    applicationScope.launchLogging(TAG, "Saving alarm failed") { alarmsRepository.add(alarm) }
                    dismiss()
                    // An alarm can only alert the user with the notification permission.
                    activity.notificationPermission.request()
                },
                onDismiss = dismiss,
            )
        }
    }

    private companion object {
        const val TAG = "AddAlarmLauncher"
    }
}
