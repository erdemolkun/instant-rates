package dynoapps.exchange_rates.ui.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dynoapps.exchange_rates.data.SourceColor

/**
 * A dialog with a checkbox per item, or [emptyText] when there are none. [onConfirm] gets the
 * checked state of every item; with none checked, the dialog shows [noneCheckedError] instead.
 * [dots] has a colour to show for each item.
 */
@Composable
fun MultiChoiceDialog(
    title: String,
    items: List<String>,
    dots: List<SourceColor>,
    initialChecked: List<Boolean>,
    confirmText: String,
    dismissText: String,
    noneCheckedError: String,
    emptyText: String,
    onConfirm: (checked: List<Boolean>) -> Unit,
    onDismiss: () -> Unit,
) {
    // Starts over if the items change while the dialog is open.
    val checked = remember(items) { initialChecked.toMutableStateList() }
    var showError by remember(items) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                if (items.isEmpty()) Text(emptyText)
                ChoiceList(Modifier.weight(1f, fill = false)) {
                    items.forEachIndexed { index, item ->
                        SegmentedListItem(
                            checked = checked[index],
                            onCheckedChange = {
                                checked[index] = it
                                showError = false
                            },
                            shapes = ListItemDefaults.segmentedShapes(index, items.size),
                            leadingContent = { Checkbox(checked = checked[index], onCheckedChange = null) },
                            trailingContent = { SourceDot(dots[index]) },
                        ) {
                            Text(item)
                        }
                    }
                }
                // Below the list rather than in it, so it shows however far the list is scrolled.
                if (showError) {
                    Text(
                        text = noneCheckedError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (checked.any { it }) onConfirm(checked.toList()) else showError = items.isNotEmpty() }) {
                Text(confirmText)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText) } },
    )
}

/** A dialog with a radio button per item. [onConfirm] gets the selected index. */
@Composable
fun SingleChoiceDialog(
    title: String,
    items: List<String>,
    initialSelection: Int,
    confirmText: String,
    dismissText: String,
    onConfirm: (selected: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableIntStateOf(initialSelection) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { SingleChoiceList(items, selected, onSelect = { selected = it }) },
        confirmButton = { Button(onClick = { onConfirm(selected) }) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText) } },
    )
}

/**
 * A dialog with a radio button per item whose choice takes effect at once: tapping an item calls
 * [onSelect], and the caller passes the new [selected] index back. The single [confirmText] button,
 * like tapping outside the dialog, just closes it.
 */
@Composable
fun InstantChoiceDialog(
    title: String,
    items: List<String>,
    selected: Int,
    confirmText: String,
    onSelect: (index: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { SingleChoiceList(items, selected, onSelect) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(confirmText) } },
    )
}

@Composable
private fun SingleChoiceList(items: List<String>, selected: Int, onSelect: (index: Int) -> Unit) {
    ChoiceList(Modifier.selectableGroup()) {
        items.forEachIndexed { index, item ->
            SegmentedListItem(
                selected = index == selected,
                onClick = { onSelect(index) },
                shapes = ListItemDefaults.segmentedShapes(index, items.size),
                leadingContent = { RadioButton(selected = index == selected, onClick = null) },
            ) {
                Text(item)
            }
        }
    }
}

/** The items of a choice dialog, which scroll when they don't fit. */
@Composable
private fun ChoiceList(modifier: Modifier = Modifier, items: @Composable () -> Unit) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        items()
    }
}

@Preview
@Composable
private fun MultiChoiceDialogPreview() = RatesTheme {
    MultiChoiceDialog(
        title = "Select sources",
        items = listOf("Source A", "Source B", "Source C", "Source D"),
        dots = List(4) { SourceColor(0xFFBD1B2D.toInt(), 0xFFF19AA4.toInt()) },
        initialChecked = listOf(true, false, false, true),
        confirmText = "Apply",
        dismissText = "Dismiss",
        noneCheckedError = "Select at least one source.",
        emptyText = "",
        onConfirm = {},
        onDismiss = {},
    )
}

@Preview
@Composable
private fun SingleChoiceDialogPreview() = RatesTheme {
    SingleChoiceDialog(
        title = "Select time interval",
        items = listOf("3 sec", "5 sec", "10 sec", "1 min"),
        initialSelection = 2,
        confirmText = "Apply",
        dismissText = "Dismiss",
        onConfirm = {},
        onDismiss = {},
    )
}
