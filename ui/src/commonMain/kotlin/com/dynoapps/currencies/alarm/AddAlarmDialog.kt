package com.dynoapps.currencies.alarm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.dynoapps.currencies.data.CurrencySource
import com.dynoapps.currencies.data.SourceColor
import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.ui.compose.RatesTheme
import com.dynoapps.currencies.ui.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val MAX_DECIMAL_DIGITS = 4
private const val MIN_ALARM_VALUE = 1.0
private const val MAX_ALARM_VALUE = 10_000.0
private val ALARM_INPUT_PATTERN = Regex("""\d*([.,]\d{0,$MAX_DECIMAL_DIGITS})?""")

/**
 * Whether [text] may be typed into the alarm value field: digits with at most one "." or ","
 * separator followed by up to 4 digits, and a value between 1 and 10000. Empty text is allowed
 * so the field can be cleared.
 */
internal fun isAcceptableAlarmInput(text: String): Boolean {
    if (text.isEmpty()) return true
    if (!ALARM_INPUT_PATTERN.matches(text)) return false
    val value = parseAlarmInput(text) ?: return false
    return value.toDouble() in MIN_ALARM_VALUE..MAX_ALARM_VALUE
}

/** The value typed into the field. Its only separator is the decimal one, whether "." or ",". */
internal fun parseAlarmInput(text: String): Float? = text.replace(',', '.').toFloatOrNull()

/** [value] as plain text the value field accepts: no grouping, "." separator, at most 4 decimals. */
internal fun alarmInputText(value: Float): String {
    val text = value.toString()
    val decimals = text.substringAfter('.', missingDelimiterValue = "")
    if (decimals.length <= MAX_DECIMAL_DIGITS || !decimals.all { it.isDigit() }) return text.removeSuffix(".0")
    // Rounded as a whole number, so that a digit such as the last one of 38.12345 is exact.
    val digits = (text.substringBefore('.') + decimals.take(MAX_DECIMAL_DIGITS + 1)).toLong()
    val rounded = ((digits + 5) / 10).toString().padStart(MAX_DECIMAL_DIGITS + 1, '0')
    return (rounded.dropLast(MAX_DECIMAL_DIGITS) + "." + rounded.takeLast(MAX_DECIMAL_DIGITS)).trimEnd('0').removeSuffix(".")
}

/**
 * The "add alarm" form: a value, whether to fire above or below it, and the source and rate type
 * to watch. [onAdd] is only called with valid input; otherwise the dialog stays open and shows an
 * error.
 */
@Composable
fun AddAlarmDialog(
    sources: List<CurrencySource>,
    initialSource: SourceType?,
    initialRateType: RateType?,
    initialValue: String,
    onAdd: (value: Float, isAbove: Boolean, source: SourceType, rateType: RateType) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf(TextFieldValue(initialValue, TextRange(initialValue.length))) }
    var showError by remember { mutableStateOf(false) }
    var isAbove by remember { mutableStateOf(true) }
    var source by remember {
        mutableStateOf(sources.firstOrNull { it.type == initialSource } ?: sources.firstOrNull())
    }
    val rateTypes = remember(source) {
        source?.supportedRates.orEmpty().filter { it.code != null }
    }
    // Reset to the requested rate type, or the first one, whenever the source changes.
    var rateType by remember(source) {
        mutableStateOf(rateTypes.firstOrNull { it == initialRateType } ?: rateTypes.firstOrNull())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        icon = {
            Icon(
                painter = painterResource(Res.drawable.ic_logo),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(stringResource(Res.string.add_alarm)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = {
                        if (isAcceptableAlarmInput(it.text)) {
                            value = it
                            showError = false
                        }
                    },
                    label = { Text(stringResource(Res.string.enter_value)) },
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(stringResource(Res.string.check_value)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    DirectionOption(
                        text = stringResource(Res.string.above),
                        selected = isAbove,
                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    ) { isAbove = true }
                    DirectionOption(
                        text = stringResource(Res.string.below),
                        selected = !isAbove,
                        shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    ) { isAbove = false }
                }
                DropdownField(
                    label = stringResource(Res.string.sources),
                    items = sources,
                    selected = source,
                    itemText = { it.name },
                    onSelected = { source = it },
                )
                if (rateTypes.isNotEmpty()) {
                    DropdownField(
                        label = stringResource(Res.string.rate_types),
                        items = rateTypes,
                        selected = rateType,
                        itemText = { it.code.orEmpty() },
                        onSelected = { rateType = it },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val alarmValue = parseAlarmInput(value.text)
                    val alarmSource = source
                    val alarmRateType = rateType
                    if (alarmValue == null || alarmSource == null || alarmRateType == null) {
                        showError = true
                    } else {
                        onAdd(alarmValue, isAbove, alarmSource.type, alarmRateType)
                    }
                },
            ) { Text(stringResource(Res.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.dismiss)) } },
    )
}

/** One of two joined buttons, of which one is always selected. */
@Composable
private fun RowScope.DirectionOption(
    text: String,
    selected: Boolean,
    shapes: ToggleButtonShapes,
    onClick: () -> Unit,
) {
    ToggleButton(
        checked = selected,
        onCheckedChange = { onClick() },
        shapes = shapes,
        // The default hardly shows on a dialog; this is what its lists use.
        colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .weight(1f)
            .semantics { role = Role.RadioButton },
    ) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> DropdownField(
    label: String,
    items: List<T>,
    selected: T?,
    itemText: (T) -> String,
    onSelected: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.let(itemText).orEmpty(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MenuDefaults.standaloneGroupShape,
            containerColor = MenuDefaults.groupStandardContainerColor,
        ) {
            items.forEachIndexed { index, item ->
                SelectableDropdownMenuItem(
                    selected = item == selected,
                    shapes = MenuDefaults.itemShape(index, items.size),
                    // As in the app's other lists; the default is the green that stands for "above".
                    colors = MenuDefaults.selectableItemColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    text = { Text(itemText(item)) },
                    onClick = {
                        onSelected(item)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Preview
@Composable
private fun AddAlarmDialogPreview() = RatesTheme {
    AddAlarmDialog(
        sources = listOf(
            CurrencySource("Source A", SourceType(1), SourceColor(0, 0), true, listOf(RateType.USD, RateType.EUR), isAverage = true),
            CurrencySource("Source B", SourceType(2), SourceColor(0, 0), true, listOf(RateType.USD), isAverage = true),
        ),
        initialSource = SourceType(1),
        initialRateType = RateType.EUR,
        initialValue = "38.1234",
        onAdd = { _, _, _, _ -> },
        onDismiss = {},
    )
}
