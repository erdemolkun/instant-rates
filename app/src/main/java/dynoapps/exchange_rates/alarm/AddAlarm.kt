package dynoapps.exchange_rates.alarm

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import org.koin.compose.viewmodel.koinViewModel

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

/**
 * The add-alarm dialog for [request]. Saving the alarm closes it with [onClose] and then calls
 * [onAdded].
 */
@Composable
fun AddAlarmHost(
    request: AddAlarmRequest,
    onClose: () -> Unit,
    onAdded: () -> Unit,
    viewModel: AddAlarmViewModel = koinViewModel(),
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
