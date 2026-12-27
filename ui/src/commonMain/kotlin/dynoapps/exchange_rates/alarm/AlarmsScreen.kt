package dynoapps.exchange_rates.alarm

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dynoapps.exchange_rates.data.SourceColor
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.icon
import dynoapps.exchange_rates.ui.compose.MaxContentWidth
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.compose.RatesTopAppBar
import dynoapps.exchange_rates.ui.compose.SourceDot
import dynoapps.exchange_rates.ui.compose.tabularNumbers
import dynoapps.exchange_rates.ui.resources.*
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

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
 * be changed. Swiping or long-pressing an alarm uncovers its delete button; [initialOpenItem] starts with that done,
 * for screenshots.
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
    initialOpenItem: Long? = null,
) {
    // The alarm whose delete button shows: one at a time.
    var openItem by rememberSaveable { mutableStateOf(initialOpenItem) }
    val touches = remember { OpenItemTouches() }
    val listState = rememberLazyListState()
    val atTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 } }
    Scaffold(
        modifier = Modifier.pointerInput(touches) {
            awaitEachGesture {
                // After the open alarm has seen the touch: one anywhere else covers its button again.
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                if (!touches.onOpenItem) openItem = null
                touches.onOpenItem = false
            }
        },
        topBar = { RatesTopAppBar(title = stringResource(Res.string.alarms), onBack = onBack) },
        floatingActionButton = { AddAlarmButton(expanded = atTop || items.isEmpty(), onClick = onAdd) },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val layoutDirection = LocalLayoutDirection.current
            val startInset = padding.calculateStartPadding(layoutDirection)
            val endInset = padding.calculateEndPadding(layoutDirection)
            // Centres the alarms on a wide window. As padding, so that a drag beside them scrolls too.
            val side = ((maxWidth - startInset - endInset - MaxContentWidth) / 2).coerceAtLeast(16.dp)
            val contentPadding = PaddingValues(
                start = startInset + side,
                top = padding.calculateTopPadding() + 16.dp,
                end = endInset + side,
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
                        val delete = {
                            if (openItem == item.id) openItem = null
                            onDelete(item.id)
                        }
                        SwipeToReveal(
                            isOpen = openItem == item.id,
                            onOpenChange = { open ->
                                if (open) openItem = item.id else if (openItem == item.id) openItem = null
                            },
                            onTouchWhileOpen = { touches.onOpenItem = true },
                            modifier = Modifier.animateItem(
                                fadeInSpec = motion.defaultEffectsSpec(),
                                placementSpec = motion.defaultSpatialSpec(),
                                fadeOutSpec = motion.defaultEffectsSpec(),
                            ),
                            action = { DeleteButton(shapes.shape, delete, Modifier.testTag(AlarmsScreenTags.itemDelete(item.id))) },
                        ) {
                            AlarmItem(
                                item = item,
                                isActive = alarmsEnabled && item.isEnabled,
                                shapes = shapes,
                                onEnabledChange = { onAlarmEnabledChange(item.id, it) },
                                onDelete = delete,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Whether the touch being handled is on the alarm that shows its delete button. */
private class OpenItemTouches {
    var onOpenItem = false
}

private val RevealedWidth = 72.dp
private val RevealedGap = 4.dp

/**
 * [content] that slides towards the start when swiped or long-pressed, just far enough to uncover
 * [action] at its end. It stays there until it's swiped back or tapped, or [isOpen] turns false.
 */
@Composable
private fun SwipeToReveal(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onTouchWhileOpen: () -> Unit,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    // The value is whether it's open. There is nothing beyond open, so a longer swipe does no more.
    val state = remember(density) {
        val distance = with(density) { (RevealedWidth + RevealedGap).toPx() }
        AnchoredDraggableState(
            initialValue = isOpen,
            anchors = DraggableAnchors {
                false at 0f
                true at -distance
            },
        )
    }
    val currentOnOpenChange by rememberUpdatedState(onOpenChange)
    val currentOnTouchWhileOpen by rememberUpdatedState(onTouchWhileOpen)
    LaunchedEffect(state) {
        // Only at rest: while it moves, where it was and where it's going differ.
        snapshotFlow { state.settledValue.takeIf { it == state.targetValue } }.filterNotNull().collect { currentOnOpenChange(it) }
    }
    val motionSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(state, isOpen) { if (state.settledValue != isOpen) state.animateTo(isOpen, motionSpec) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val isRevealed by remember(state) { derivedStateOf { state.offset < 0f } }

    Box(
        modifier = modifier.pointerInput(state) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (state.settledValue) currentOnTouchWhileOpen()
            }
        },
    ) {
        // Not there while covered, or screen readers would find it and its colour show at the corners.
        if (isRevealed) {
            Box(
                Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        // As wide as the space uncovered so far, less the gap.
                        val share = RevealedWidth / (RevealedWidth + RevealedGap)
                        val width = (-state.offset * share).roundToInt().coerceIn(0, constraints.maxWidth)
                        val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.placeRelative(constraints.maxWidth - width, 0)
                        }
                    },
                propagateMinConstraints = true,
            ) { action() }
        }
        Box(
            Modifier
                .offset { IntOffset(state.offset.roundToInt(), 0) }
                .anchoredDraggable(
                    state = state,
                    orientation = Orientation.Horizontal,
                    flingBehavior = AnchoredDraggableDefaults.flingBehavior(state, animationSpec = motionSpec),
                )
                .pointerInput(state) {
                    detectTapGestures(
                        onLongPress = {
                            if (!state.settledValue) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch { state.animateTo(true, motionSpec) }
                            }
                        },
                        onTap = { if (state.settledValue) currentOnOpenChange(false) },
                    )
                },
        ) { content() }
    }
}

/** Deletes the alarm it's next to. */
@Composable
private fun DeleteButton(shape: Shape, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.errorContainer)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(Res.drawable.ic_delete),
            contentDescription = stringResource(Res.string.remove),
            tint = MaterialTheme.colorScheme.onErrorContainer,
            // Keeps its size while the button is still narrower.
            modifier = Modifier.requiredSize(24.dp),
        )
    }
}

/** Adds an alarm. Shrinks to its icon when not [expanded], to cover less of the list. */
@Composable
private fun AddAlarmButton(expanded: Boolean, onClick: () -> Unit) {
    val label = stringResource(Res.string.add_alarm)
    ExtendedFloatingActionButton(
        text = { Text(label) },
        // Needed next to the text too: Material hides the text from screen readers.
        icon = { Icon(painterResource(Res.drawable.ic_alarm_add), contentDescription = label) },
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
            { Text(stringResource(Res.string.alarms_off_hint)) }
        },
        verticalAlignment = Alignment.CenterVertically,
        // The whole row is the switch.
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    ) {
        Text(stringResource(Res.string.use_alarms), style = MaterialTheme.typography.titleMediumEmphasized)
    }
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
                painterResource(Res.drawable.ic_alarm),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(40.dp),
            )
        }
        Text(
            text = stringResource(Res.string.have_no_alarms),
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
        leadingContent = {
            Icon(
                painterResource(item.rateType.icon),
                contentDescription = null,
                tint = if (isActive) scheme.secondary else muted,
                modifier = Modifier.size(24.dp),
            )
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
                        painterResource(if (item.isAbove) Res.drawable.ic_arrow_upward else Res.drawable.ic_arrow_downward),
                        contentDescription = null,
                        tint = if (!isActive) muted else if (item.isAbove) scheme.tertiary else scheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(if (item.isAbove) Res.string.above else Res.string.below))
                }
            }
        },
        trailingContent = {
            val label = listOfNotNull(item.value, item.sourceName).joinToString()
            val remove = CustomAccessibilityAction(stringResource(Res.string.remove)) {
                onDelete()
                true
            }
            Switch(
                checked = item.isEnabled,
                onCheckedChange = onEnabledChange,
                modifier = Modifier
                    .testTag(AlarmsScreenTags.itemSwitch(item.id))
                    .semantics {
                        contentDescription = label
                        // For screen readers, which can't swipe to the delete button.
                        customActions = listOf(remove)
                    },
            )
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
    AlarmItemState(1, isAbove = true, value = "50.30 TL", rateType = RateType.USD, sourceName = "Source A", sourceColor = SourceColor(0xFFD4AF37.toInt(), 0xFFD4AF37.toInt()), isEnabled = true),
    AlarmItemState(2, isAbove = false, value = "55.10 TL", rateType = RateType.EUR, sourceName = "Source B", sourceColor = SourceColor(0xFFBD1B2D.toInt(), 0xFFF19AA4.toInt()), isEnabled = false),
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
            Text(stringResource(Res.string.alarm_notifications_off), style = MaterialTheme.typography.bodyMedium)
            TextButton(
                onClick = onTurnOn,
                modifier = Modifier.align(Alignment.End),
                // The primary colour is hard to read on the error container.
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
            ) {
                Text(stringResource(Res.string.turn_on))
            }
        }
    }
}

@Preview
@Composable
private fun AlarmsScreenPreview() = RatesTheme {
    AlarmsScreen(previewItems, alarmsEnabled = true, onAlarmsEnabledChange = {}, onAlarmEnabledChange = { _, _ -> }, onDelete = {}, onAdd = {}, onBack = {})
}

@Preview(uiMode = AndroidUiModes.UI_MODE_NIGHT_YES)
@Composable
private fun AlarmsScreenDisabledDarkPreview() = RatesTheme {
    AlarmsScreen(previewItems, alarmsEnabled = false, onAlarmsEnabledChange = {}, onAlarmEnabledChange = { _, _ -> }, onDelete = {}, onAdd = {}, onBack = {})
}

@Preview
@Composable
private fun AlarmsScreenEmptyPreview() = RatesTheme {
    AlarmsScreen(emptyList(), alarmsEnabled = true, onAlarmsEnabledChange = {}, onAlarmEnabledChange = { _, _ -> }, onDelete = {}, onAdd = {}, onBack = {})
}
