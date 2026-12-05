package dynoapps.exchange_rates.alarm

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.interfaces.ValueType
import dynoapps.exchange_rates.util.launchLogging
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

/** What the add-alarm dialog preselects; -1 or null leaves a field to the dialog's default. */
data class AddAlarmRequest(
    val sourceType: Int = -1,
    val rateType: Int = -1,
    val valueType: Int = ValueType.NONE,
    val defaultValue: Float? = null,
) {
    companion object {
        /** Saves an open dialog's request across configuration changes and process death. */
        val Saver: Saver<AddAlarmRequest?, Any> = listSaver(
            save = { request ->
                if (request == null) emptyList()
                else listOf(request.sourceType, request.rateType, request.valueType, request.defaultValue ?: Float.NaN)
            },
            restore = { saved ->
                if (saved.isEmpty()) {
                    null
                } else {
                    AddAlarmRequest(
                        sourceType = saved[0] as Int,
                        rateType = saved[1] as Int,
                        valueType = saved[2] as Int,
                        defaultValue = (saved[3] as Float).takeUnless { it.isNaN() },
                    )
                }
            },
        )
    }
}

/** The enabled sources for the add-alarm dialog, and saving the alarm the user enters. */
@HiltViewModel
class AddAlarmViewModel @Inject constructor(
    private val sourcesRepository: SourcesRepository,
    private val alarmsRepository: AlarmsRepository,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    fun enabledSources(): List<CurrencySource> = sourcesRepository.sources.value.filter { it.isEnabled }

    /** Saves the alarm. The saved alarm reaches screens through [AlarmsRepository.alarms]. */
    fun add(value: Float, isAbove: Boolean, sourceType: Int, rateType: Int, valueType: Int) {
        val alarm = Alarm().apply {
            this.value = value
            this.isAbove = isAbove
            this.sourceType = sourceType
            this.rateType = rateType
            value_type = valueType
        }
        // In the app scope, so the write finishes even if the screen closes.
        applicationScope.launchLogging(TAG, "Saving alarm failed") { alarmsRepository.add(alarm) }
    }

    private companion object {
        const val TAG = "AddAlarm"
    }
}

/**
 * The add-alarm dialog for [request]. Saving the alarm closes it with [onClose] and then calls
 * [onAdded].
 */
@Composable
fun AddAlarmHost(
    request: AddAlarmRequest,
    onClose: () -> Unit,
    onAdded: () -> Unit,
    viewModel: AddAlarmViewModel = hiltViewModel(),
) {
    // The sources can't change while the dialog is open, so read them once.
    val sources = remember(viewModel) { viewModel.enabledSources() }
    AddAlarmDialog(
        sources = sources,
        initialSourceType = request.sourceType,
        initialRateType = request.rateType,
        initialValue = request.defaultValue?.let(::alarmInputText).orEmpty(),
        onAdd = { value, isAbove, sourceType, rateType ->
            viewModel.add(value, isAbove, sourceType, rateType, request.valueType)
            onClose()
            onAdded()
        },
        onDismiss = onClose,
    )
}
