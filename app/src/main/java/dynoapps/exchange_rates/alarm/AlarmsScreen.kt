package dynoapps.exchange_rates.alarm

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.data.SourceColor
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.compose.RatesTopAppBar
import dynoapps.exchange_rates.ui.compose.SourceDot
import dynoapps.exchange_rates.ui.compose.tabularNumbers

/** Test tags for [AlarmsScreen]. */
object AlarmsScreenTags {
    const val NOTIFICATIONS_OFF = "alarms_notifications_off"
    const val MASTER_SWITCH = "alarms_master_switch"
    const val LIST = "alarms_list"
    const val EMPTY = "alarms_empty"
    fun item(id: Long) = "alarm_$id"
    fun itemSwitch(id: Long) = "alarm_switch_$id"
    fun itemDelete(id: Long) = "alarm_delete_$id"
}

/**
 * The alarms under a switch for all of them. While it's off the alarms look inactive, but can still
 * be changed.
 */
@Composable
fun AlarmsScreen(
    items: List<AlarmItemState>,
    alarmsEnabled: Boolean,
    onAlarmsEnabledChange: (Boolean) -> Unit,
    onAlarmEnabledChange: (id: Long, enabled: Boolean) -> Unit,
    onDelete: (id: Long) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
    notificationsOff: Boolean = false,
    onTurnOnNotifications: () -> Unit = {},
) {
    val listState = rememberLazyListState()
    val atTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 } }
    Scaffold(
        topBar = { RatesTopAppBar(title = stringResource(R.string.alarms), onBack = onBack) },
        floatingActionButton = { AddAlarmButton(expanded = atTop || items.isEmpty(), onClick = onAdd) },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding = PaddingValues(
            start = padding.calculateStartPadding(layoutDirection) + 16.dp,
            top = padding.calculateTopPadding() + 16.dp,
            end = padding.calculateEndPadding(layoutDirection) + 16.dp,
            // Room for the add button below the last alarm.
            bottom = padding.calculateBottomPadding() + 88.dp,
        )
        if (items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MasterSwitch(alarmsEnabled, onAlarmsEnabledChange)
                NoAlarms(Modifier.padding(vertical = 32.dp))
            }
        } else {
            val motion = MaterialTheme.motionScheme
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(AlarmsScreenTags.LIST),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                if (notificationsOff) {
                    item(key = "notifications_off", contentType = "notice") {
                        NotificationsOffNotice(onTurnOnNotifications, Modifier.padding(bottom = 14.dp))
                    }
                }
                item(key = "master_switch", contentType = "master_switch") {
                    MasterSwitch(alarmsEnabled, onAlarmsEnabledChange, Modifier.padding(bottom = 14.dp))
                }
                itemsIndexed(items, key = { _, item -> item.id }, contentType = { _, _ -> "alarm" }) { index, item ->
                    val shapes = ListItemDefaults.segmentedShapes(index, items.size)
                    SwipeToDelete(
                        shape = shapes.shape,
                        onDelete = { onDelete(item.id) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = motion.defaultEffectsSpec(),
                            placementSpec = motion.defaultSpatialSpec(),
                            fadeOutSpec = motion.defaultEffectsSpec(),
                        ),
                    ) {
                        AlarmItem(
                            item = item,
                            isActive = alarmsEnabled && item.isEnabled,
                            shapes = shapes,
                            onEnabledChange = { onAlarmEnabledChange(item.id, it) },
                            onDelete = { onDelete(item.id) },
                        )
                    }
                }
            }
        }
    }
}

/** Lets the user delete [content] by swiping it towards the start, over a delete icon in [shape]. */
@Composable
private fun SwipeToDelete(shape: Shape, onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(positionalThreshold = { width -> width * 0.4f })
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { onDelete() },
        backgroundContent = {
            // Nothing while at rest, or its colour would show around the corners.
            if (state.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.errorContainer, shape)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        },
    ) {
        content()
    }
}

/** Adds an alarm. Shrinks to its icon when not [expanded], to cover less of the list. */
@Composable
private fun AddAlarmButton(expanded: Boolean, onClick: () -> Unit) {
    val label = stringResource(R.string.add_alarm)
    ExtendedFloatingActionButton(
        text = { Text(label) },
        // Needed next to the text too: Material hides the text from screen readers.
        icon = { Icon(painterResource(R.drawable.ic_alarm_add), contentDescription = label) },
        onClick = onClick,
        expanded = expanded,
    )
}

/** Turns all alarms on or off, and says what off means. */
@Composable
private fun MasterSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        modifier = modifier
            .testTag(AlarmsScreenTags.MASTER_SWITCH)
            .semantics { role = Role.Switch },
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        supportingContent = if (checked) null else {
            { Text(stringResource(R.string.alarms_off_hint)) }
        },
        verticalAlignment = Alignment.CenterVertically,
        // The whole row is the switch.
        trailingContent = { AlarmSwitch(checked = checked, onCheckedChange = null) },
    ) {
        Text(stringResource(R.string.use_alarms), style = MaterialTheme.typography.titleMediumEmphasized)
    }
}

/** A switch with a check mark while it's on, so the colour isn't the only sign. Muted when not [isActive]. */
@Composable
private fun AlarmSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = if (isActive) {
            // The default check mark hardly shows on the thumb in the dark theme.
            SwitchDefaults.colors(checkedIconColor = scheme.primary)
        } else {
            SwitchDefaults.colors(
                checkedTrackColor = scheme.outline,
                checkedThumbColor = scheme.surface,
                checkedIconColor = scheme.onSurface,
            )
        },
        thumbContent = if (!checked) null else {
            { Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(SwitchDefaults.IconSize)) }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NoAlarms(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, MaterialShapes.Cookie9Sided.toShape()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_alarm),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(40.dp),
            )
        }
        Text(
            text = stringResource(R.string.have_no_alarms),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(AlarmsScreenTags.EMPTY),
        )
    }
}

/**
 * One alarm: the rate and value it watches, its source and direction, and whether it's on. An alarm
 * that can't alert, not being [isActive], has muted colours that can still be read.
 */
@Composable
private fun AlarmItem(
    item: AlarmItemState,
    isActive: Boolean,
    shapes: ListItemShapes,
    onEnabledChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val muted = scheme.onSurfaceVariant
    SegmentedListItem(
        shapes = shapes,
        modifier = modifier.testTag(AlarmsScreenTags.item(item.id)),
        colors = ListItemDefaults.segmentedColors(containerColor = scheme.surfaceContainerHigh),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = item.rateIcon?.let {
            {
                Icon(
                    painterResource(it),
                    contentDescription = null,
                    tint = if (isActive) scheme.secondary else muted,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        supportingContent = {
            // Side by side, or below each other when a long name or a large font needs the room.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    item.sourceColor?.let {
                        SourceDot(it)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(item.sourceName ?: "-")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(if (item.isAbove) R.drawable.ic_arrow_upward else R.drawable.ic_arrow_downward),
                        contentDescription = null,
                        tint = if (!isActive) muted else if (item.isAbove) scheme.tertiary else scheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(if (item.isAbove) R.string.above else R.string.below))
                }
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val label = listOfNotNull(item.value, item.sourceName).joinToString()
                AlarmSwitch(
                    checked = item.isEnabled,
                    onCheckedChange = onEnabledChange,
                    isActive = isActive,
                    modifier = Modifier
                        .testTag(AlarmsScreenTags.itemSwitch(item.id))
                        .semantics { contentDescription = label },
                )
                IconButton(onClick = onDelete, modifier = Modifier.testTag(AlarmsScreenTags.itemDelete(item.id))) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.remove))
                }
            }
        },
    ) {
        Text(
            text = item.value,
            color = if (isActive) scheme.onSurface else muted,
            style = MaterialTheme.typography.titleMediumEmphasized.tabularNumbers,
        )
    }
}

private val previewItems = listOf(
    AlarmItemState(1, isAbove = true, value = "50.30 TL", rateIcon = R.drawable.ic_dollar, sourceName = "Source A", sourceColor = SourceColor(0xFFD4AF37.toInt(), 0xFFD4AF37.toInt()), isEnabled = true),
    AlarmItemState(2, isAbove = false, value = "55.10 TL", rateIcon = R.drawable.ic_euro, sourceName = "Source B", sourceColor = SourceColor(0xFFBD1B2D.toInt(), 0xFFF19AA4.toInt()), isEnabled = false),
)

/** Tells the user why alarms can't alert them, with a way to turn notifications on. */
@Composable
private fun NotificationsOffNotice(onTurnOn: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag(AlarmsScreenTags.NOTIFICATIONS_OFF),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 4.dp)) {
            Text(stringResource(R.string.alarm_notifications_off), style = MaterialTheme.typography.bodyMedium)
            TextButton(
                onClick = onTurnOn,
                modifier = Modifier.align(Alignment.End),
                // The primary colour is hard to read on the error container.
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
            ) {
                Text(stringResource(R.string.turn_on))
            }
        }
    }
}

@Preview
@Composable
private fun AlarmsScreenPreview() = RatesTheme {
    AlarmsScreen(previewItems, alarmsEnabled = true, onAlarmsEnabledChange = {}, onAlarmEnabledChange = { _, _ -> }, onDelete = {}, onAdd = {}, onBack = {})
}

@Preview(uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AlarmsScreenDisabledDarkPreview() = RatesTheme {
    AlarmsScreen(previewItems, alarmsEnabled = false, onAlarmsEnabledChange = {}, onAlarmEnabledChange = { _, _ -> }, onDelete = {}, onAdd = {}, onBack = {})
}

@Preview
@Composable
private fun AlarmsScreenEmptyPreview() = RatesTheme {
    AlarmsScreen(emptyList(), alarmsEnabled = true, onAlarmsEnabledChange = {}, onAlarmEnabledChange = { _, _ -> }, onDelete = {}, onAdd = {}, onBack = {})
}
