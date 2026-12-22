package dynoapps.exchange_rates.alarm

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.util.launchLogging
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

/** What the add-alarm dialog preselects; null leaves a field to the dialog's default. */
data class AddAlarmRequest(
    val source: SourceType? = null,
    val rateType: RateType? = null,
    val valueType: ValueType? = null,
    val defaultValue: Float? = null,
) {
    companion object {
        /** Saves an open dialog's request across configuration changes and process death. */
        val Saver: Saver<AddAlarmRequest?, Any> = listSaver(
            save = { request ->
                if (request == null) emptyList()
                else listOf(request.source?.id ?: -1, request.rateType?.id ?: -1, request.valueType?.id ?: -1, request.defaultValue ?: Float.NaN)
            },
            restore = { saved ->
                if (saved.isEmpty()) {
                    null
                } else {
                    AddAlarmRequest(
                        source = (saved[0] as Int).takeIf { it >= 0 }?.let { SourceType(it) },
                        rateType = RateType.fromId(saved[1] as Int),
                        valueType = ValueType.fromId(saved[2] as Int),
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
    fun add(value: Float, isAbove: Boolean, source: SourceType, rateType: RateType, valueType: ValueType?) {
        val alarm = Alarm(value = value, isAbove = isAbove, source = source, rateType = rateType, valueType = valueType)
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
    // Read once: a list arriving from the server shouldn't change the dialog under the user.
    val sources = remember(viewModel) { viewModel.enabledSources() }
    AddAlarmDialog(
        sources = sources,
        initialSource = request.source,
        initialRateType = request.rateType,
        initialValue = request.defaultValue?.let(::alarmInputText).orEmpty(),
        onAdd = { value, isAbove, source, rateType ->
            viewModel.add(value, isAbove, source, rateType, request.valueType)
            onClose()
            onAdded()
        },
        onDismiss = onClose,
    )
}
