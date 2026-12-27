package dynoapps.exchange_rates.ui.compose

import androidx.compose.runtime.Composable
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.ui.resources.*
import org.jetbrains.compose.resources.stringResource

/** The dialogs a screen's toolbar can open. */
enum class PickerDialog { Sources, Interval }

/**
 * Lets the user pick the enabled sources. [onApply] gets the chosen source types; picking none
 * shows a message and keeps the dialog open.
 */
@Composable
fun SourcesDialog(
    sources: List<CurrencySource>,
    onApply: (enabledTypes: Set<SourceType>) -> Unit,
    onDismiss: () -> Unit,
) {
    MultiChoiceDialog(
        title = stringResource(Res.string.select_sources),
        items = sources.map { it.name },
        dots = sources.map { it.color },
        initialChecked = sources.map { it.isEnabled },
        confirmText = stringResource(Res.string.apply),
        dismissText = stringResource(Res.string.dismiss),
        noneCheckedError = stringResource(Res.string.select_at_least_one_source),
        emptyText = stringResource(Res.string.sources_loading),
        onConfirm = { checked ->
            onApply(sources.filterIndexed { index, _ -> checked[index] }.map { it.type }.toSet())
        },
        onDismiss = onDismiss,
    )
}

/** Lets the user pick the polling interval; [onApply] gets the index in [options]. */
@Composable
fun IntervalDialog(
    options: List<String>,
    selectedIndex: Int,
    onApply: (index: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    SingleChoiceDialog(
        title = stringResource(Res.string.select_time_interval),
        items = options,
        initialSelection = selectedIndex,
        confirmText = stringResource(Res.string.apply),
        dismissText = stringResource(Res.string.dismiss),
        onConfirm = onApply,
        onDismiss = onDismiss,
    )
}

/** Shows the picker in [open], if any, and closes it once the user applies or dismisses. */
@Composable
fun PickerDialogs(
    open: PickerDialog?,
    sources: List<CurrencySource>,
    intervalOptions: List<String>,
    selectedInterval: Int,
    onSourcesApply: (enabledTypes: Set<SourceType>) -> Unit,
    onIntervalApply: (index: Int) -> Unit,
    onClose: () -> Unit,
) {
    when (open) {
        PickerDialog.Sources -> SourcesDialog(
            sources = sources,
            onApply = {
                onSourcesApply(it)
                onClose()
            },
            onDismiss = onClose,
        )
        PickerDialog.Interval -> IntervalDialog(
            options = intervalOptions,
            selectedIndex = selectedInterval,
            onApply = {
                onIntervalApply(it)
                onClose()
            },
            onDismiss = onClose,
        )
        null -> Unit
    }
}
