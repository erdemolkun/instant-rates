package com.dynoapps.currencies

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarDefaults.floatingToolbarVerticalNestedScroll
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.model.rates.ValueType
import com.dynoapps.currencies.model.rates.icon
import com.dynoapps.currencies.ui.compose.BarAction
import com.dynoapps.currencies.ui.compose.RatesTheme
import com.dynoapps.currencies.ui.compose.tabularNumbers
import com.dynoapps.currencies.ui.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Test tags for [LandingScreen]. */
object LandingScreenTags {
    const val SOURCES_NOTICE = "sources_notice"
    const val NO_PROVIDER_SOURCES = "no_provider_sources"
    const val CHART_PANE = "chart_pane"
    fun row(rateType: RateType) = "rate_row_${rateType.id}"
    fun icon(rateType: RateType) = "rate_icon_${rateType.id}"
    fun noProvider(rateType: RateType) = "no_provider_${rateType.id}"
    fun card(rateType: RateType, source: SourceType, valueType: ValueType) = "rate_card_${rateType.id}_${source.id}_${valueType.id}"
}

private const val SOURCES_ICON_ID = "sources"
private const val PLACEHOLDER = "%1\$s"

/** From this width there is room to show all of a rate's cards; narrower windows scroll them. */
private val WIDE_WINDOW = 600.dp

/** From this size the chart of the selected rate is next to the rates. A phone on its side is too low for it. */
private val TWO_PANE_WIDTH = 840.dp
private val TWO_PANE_HEIGHT = 480.dp

/** Left and right of a card's texts. */
private val CARD_PADDING = 16.dp

/** More texts than the cards have, so that only the ones that change are measured again. */
private const val MEASURED_TEXTS = 64

/**
 * The main screen: the polling interval and a row of rate cards per rate type, under a toolbar.
 *
 * On a large window [chart], which draws a rate type's chart in the given modifier's bounds, is next to
 * them. Tapping a card or its icon then shows its rate there, instead of calling [onCardClick].
 */
@Composable
fun LandingScreen(
    sourcesStatus: SourcesStatus,
    rows: List<RateRowState>,
    intervalSelection: String,
    onCardClick: (rateType: RateType) -> Unit,
    onCardLongClick: (rateType: RateType, card: RateCardState) -> Unit,
    onMenuClick: () -> Unit,
    onIntervalClick: () -> Unit,
    onSourcesClick: () -> Unit,
    onAddAlarmClick: () -> Unit,
    chart: (@Composable (rateType: RateType, modifier: Modifier) -> Unit)? = null,
) {
    var chartRate by rememberSaveable { mutableStateOf(RateType.USD) }
    // Collapses to the add button while the user scrolls down. It stays open for screen readers.
    var toolbarExpanded by rememberSaveable { mutableStateOf(true) }
    Scaffold { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .floatingToolbarVerticalNestedScroll(
                    expanded = toolbarExpanded,
                    onExpand = { toolbarExpanded = true },
                    onCollapse = { toolbarExpanded = false },
                ),
        ) {
            val isLarge = maxWidth >= TWO_PANE_WIDTH && maxHeight >= TWO_PANE_HEIGHT
            val paneChart = chart.takeIf { isLarge && sourcesStatus == SourcesStatus.READY }
            val wrapCards = paneChart != null || maxWidth >= WIDE_WINDOW
            val layoutDirection = LocalLayoutDirection.current
            val startInset = padding.calculateStartPadding(layoutDirection)
            val endInset = padding.calculateEndPadding(layoutDirection)
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = startInset,
                                top = padding.calculateTopPadding(),
                                end = if (paneChart == null) endInset else 0.dp,
                                bottom = padding.calculateBottomPadding(),
                            )
                            // Room to scroll the last cards clear of the toolbar.
                            .padding(bottom = FloatingToolbarDefaults.ContainerSize + FloatingToolbarDefaults.ScreenOffset * 2),
                    ) {
                        AssistChip(
                            onClick = onIntervalClick,
                            label = {
                                // In the interval's place, so that nothing moves when the new rates arrive.
                                Text(
                                    if (rows.areSaved()) stringResource(Res.string.saved_rates_hint)
                                    else stringResource(Res.string.interval_hint, intervalSelection),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painterResource(Res.drawable.ic_interval),
                                    contentDescription = null,
                                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                                )
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        when (sourcesStatus) {
                            SourcesStatus.LOADING -> SourcesLoading()
                            SourcesStatus.FAILED -> SourcesFailed()
                            SourcesStatus.READY -> {
                                val cardWidth = rememberCardWidth(rows)
                                rows.forEach { row ->
                                    // Capture the rate type, not the row: a new row object arrives with every poll,
                                    // and capturing it would give every card new lambdas, so none could skip.
                                    val rateType = row.rateType
                                    RateRow(
                                        row = row,
                                        cardWidth = cardWidth,
                                        wrapCards = wrapCards,
                                        isSelected = paneChart != null && rateType == chartRate,
                                        onCardClick = { if (paneChart != null) chartRate = rateType else onCardClick(rateType) },
                                        onCardLongClick = { card -> onCardLongClick(rateType, card) },
                                        onSourcesClick = onSourcesClick,
                                    )
                                }
                            }
                        }
                    }
                    LandingToolbar(
                        expanded = toolbarExpanded,
                        onMenuClick = onMenuClick,
                        onIntervalClick = onIntervalClick,
                        onSourcesClick = onSourcesClick,
                        onAddAlarmClick = onAddAlarmClick,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = padding.calculateBottomPadding() + FloatingToolbarDefaults.ScreenOffset),
                    )
                }
                if (paneChart != null) {
                    ChartPane(
                        rateType = chartRate,
                        chart = paneChart,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = padding.calculateTopPadding(), end = endInset, bottom = padding.calculateBottomPadding()),
                    )
                }
            }
            // This screen has no top bar, so cards scroll under the status bar: keep its icons legible.
            StatusBarProtection()
        }
    }
}

/** Whether every rate shown is from the last time the app was open. */
private fun List<RateRowState>.areSaved(): Boolean {
    val shown = flatMap { it.cards }.filter { it.value.isNotEmpty() }
    return shown.isNotEmpty() && shown.all { it.isSaved }
}

/**
 * One width for every card, which fits the widest of them. It never gets smaller while the same sources are
 * shown, or all cards would move whenever a rate has a digit less.
 */
@Composable
private fun rememberCardWidth(rows: List<RateRowState>): Dp {
    val cards = rows.flatMap { it.cards }
    val measurer = rememberTextMeasurer(cacheSize = MEASURED_TEXTS)
    val density = LocalDensity.current
    val titleStyle = cardTitleStyle
    val valueStyle = cardValueStyle
    // Not a state: it only changes here, while the new rows are shown anyway.
    val widest = remember(density, titleStyle, valueStyle, cards.map { it.title }) { intArrayOf(0) }
    for (card in cards) {
        widest[0] = maxOf(
            widest[0],
            measurer.measure(card.title, titleStyle, maxLines = 1).size.width,
            measurer.measure(card.value, valueStyle, maxLines = 1).size.width,
        )
    }
    return with(density) { widest[0].toDp() } + CARD_PADDING * 2
}

private val cardTitleStyle: TextStyle
    @Composable get() = MaterialTheme.typography.labelMedium

/** Between Material's large title, which leaves room for fewer cards, and its medium one, which is small for a rate. */
private val cardValueStyle: TextStyle
    @Composable get() = MaterialTheme.typography.titleLargeEmphasized.tabularNumbers.copy(fontSize = 18.sp, lineHeight = 24.sp)

/** The chart of [rateType] under its title, as tall as the window. */
@Composable
private fun ChartPane(rateType: RateType, chart: @Composable (RateType, Modifier) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 8.dp, top = 8.dp, end = 16.dp, bottom = 16.dp)
            .testTag(LandingScreenTags.CHART_PANE),
    ) {
        Text(
            text = chartTitle(rateType),
            style = MaterialTheme.typography.titleLargeEmphasized,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 16.dp),
        )
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
            // A chart of its own for each rate: nothing of the last one is left in it.
            key(rateType) { chart(rateType, Modifier.fillMaxSize().padding(16.dp)) }
        }
    }
}

/** The screen's actions, floating over the rates. Only the add button is left when not [expanded]. */
@Composable
private fun LandingToolbar(
    expanded: Boolean,
    onMenuClick: () -> Unit,
    onIntervalClick: () -> Unit,
    onSourcesClick: () -> Unit,
    onAddAlarmClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HorizontalFloatingToolbar(
        expanded = expanded,
        floatingActionButton = {
            FloatingToolbarDefaults.StandardFloatingActionButton(
                onClick = onAddAlarmClick,
                // The same as the alarms screen's.
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(painterResource(Res.drawable.ic_alarm_add), stringResource(Res.string.add_alarm))
            }
        },
        modifier = modifier,
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            toolbarContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        BarAction(Res.drawable.ic_menu, stringResource(Res.string.menu), onMenuClick)
        BarAction(Res.drawable.ic_interval, stringResource(Res.string.time_interval), onIntervalClick)
        BarAction(Res.drawable.ic_sources, stringResource(Res.string.sources), onSourcesClick)
    }
}

/** Shown before the app has its first list of sources. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SourcesLoading() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Still in previews and screenshots, which can't wait for an endless animation to end.
        if (LocalInspectionMode.current) LoadingIndicator(progress = { 0.5f }) else LoadingIndicator()
        Text(
            text = stringResource(Res.string.sources_loading),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag(LandingScreenTags.SOURCES_NOTICE),
        )
    }
}

/** Shown instead when the first list of sources can't be loaded (yet). */
@Composable
private fun SourcesFailed() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(Res.drawable.ic_cloud_off), contentDescription = null)
            Text(
                text = stringResource(Res.string.sources_failed),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.testTag(LandingScreenTags.SOURCES_NOTICE),
            )
        }
    }
}

/** A fade from the background colour under the status bar, drawn over scrolling content. */
@Composable
private fun StatusBarProtection(color: Color = MaterialTheme.colorScheme.background) {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(with(LocalDensity.current) { (WindowInsets.statusBars.getTop(this) * 1.2f).toDp() })
            .drawWithCache {
                val brush = Brush.verticalGradient(listOf(color, color.copy(alpha = 0.8f), Color.Transparent))
                onDrawBehind { drawRect(brush) }
            },
    )
}

/**
 * The rate type's icon followed by its cards, or by a message when no enabled source provides the
 * rate. All cards are [cardWidth] wide. They continue on the next line with [wrapCards]; otherwise the row
 * scrolls sideways. [isSelected] marks the rate whose chart is next to the rates.
 */
@Composable
fun RateRow(
    row: RateRowState,
    cardWidth: Dp,
    wrapCards: Boolean,
    onCardClick: () -> Unit,
    onCardLongClick: (RateCardState) -> Unit,
    onSourcesClick: () -> Unit,
    isSelected: Boolean = false,
) {
    val cards = @Composable {
        row.cards.forEach { card ->
            RateCard(
                card = card,
                onClick = onCardClick,
                onLongClick = { onCardLongClick(card) },
                modifier = Modifier.width(cardWidth).testTag(LandingScreenTags.card(row.rateType, card.source, card.valueType)),
            )
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(LandingScreenTags.row(row.rateType))
            .then(if (isSelected) Modifier.semantics { selected = true } else Modifier)
            .then(if (row.cards.isEmpty() || wrapCards) Modifier else Modifier.horizontalScroll(rememberScrollState()))
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Without a card there is no source whose rates a chart could show.
        RateIcon(row.rateType, isSelected, onClick = onCardClick.takeIf { row.cards.isNotEmpty() })
        when {
            row.cards.isEmpty() -> NoProviderLabel(
                onSourcesClick = onSourcesClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag(LandingScreenTags.noProvider(row.rateType)),
            )
            wrapCards -> FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { cards() }
            else -> cards()
        }
    }
}

/** The rate type's icon, on a shape of its own that makes it easier to find. Tapping it opens the chart, as on a card. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RateIcon(rateType: RateType, isSelected: Boolean, onClick: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(Res.string.show_graph, chartTitle(rateType))
    val polygon = when (rateType) {
        RateType.USD -> MaterialShapes.Cookie9Sided
        RateType.EUR -> MaterialShapes.Cookie4Sided
        RateType.EUR_USD -> MaterialShapes.Clover4Leaf
        RateType.ONS -> MaterialShapes.Sunny
        RateType.ONS_TRY -> MaterialShapes.Gem
    }
    val shape = polygon.toShape()
    Box(
        modifier = Modifier
            .size(52.dp)
            .background(if (isSelected) colors.primaryContainer else colors.secondaryContainer, shape)
            .clip(shape)
            .then(
                if (onClick == null) Modifier
                else Modifier
                    .testTag(LandingScreenTags.icon(rateType))
                    .semantics { contentDescription = description }
                    .clickable(role = Role.Button, onClick = onClick),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(rateType.icon),
            contentDescription = null,
            tint = if (isSelected) colors.onPrimaryContainer else colors.onSecondaryContainer,
            modifier = Modifier.size(28.dp),
        )
    }
}

/**
 * A source's value for a rate type. Tapping opens the chart, a long press offers an alarm. The value
 * dims for a moment when it changes, and the corners tighten while the card is pressed.
 */
@Composable
fun RateCard(card: RateCardState, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    val motion = MaterialTheme.motionScheme
    val valueAlpha = remember { Animatable(1f) }
    var shownValue by remember { mutableStateOf(card.value) }
    LaunchedEffect(card.value) {
        // Only animate changes, not the first value.
        if (card.value == shownValue) return@LaunchedEffect
        shownValue = card.value
        valueAlpha.animateTo(0.3f, motion.fastEffectsSpec())
        valueAlpha.animateTo(1f, motion.slowEffectsSpec())
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner = animateDpAsState(if (pressed) 8.dp else 20.dp, motion.fastSpatialSpec(), label = "corner")
    Column(
        modifier = modifier
            // Read here, so the animation only redraws the card.
            .graphicsLayer {
                shape = RoundedCornerShape(corner.value.coerceAtLeast(0.dp))
                clip = true
            }
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onLongClickLabel = stringResource(Res.string.add_alarm),
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .defaultMinSize(minWidth = 100.dp, minHeight = 72.dp)
            .padding(horizontal = CARD_PADDING, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Text(card.title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = cardTitleStyle, maxLines = 1)
        Text(
            text = card.value,
            // Without the colour of live rates until there is one.
            color = if (card.isSaved) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            style = cardValueStyle,
            maxLines = 1,
            modifier = Modifier.graphicsLayer { alpha = valueAlpha.value },
        )
    }
}

/**
 * "No supported provider found, click 🏛 to change", with the bottom bar's sources icon in the
 * text. Clicking the icon opens the source selection. Screen readers hear the word "Sources", and
 * activating the label opens the source selection too.
 */
@Composable
fun NoProviderLabel(onSourcesClick: () -> Unit, modifier: Modifier = Modifier) {
    val template = stringResource(Res.string.no_provider_found)
    val sourcesWord = stringResource(Res.string.sources)
    val selectSources = stringResource(Res.string.select_sources)
    val color = MaterialTheme.colorScheme.secondary
    val text = buildAnnotatedString {
        val parts = template.split(PLACEHOLDER, limit = 2)
        append(parts[0])
        if (parts.size == 2) {
            appendInlineContent(SOURCES_ICON_ID, sourcesWord)
            append(parts[1])
        }
    }
    val inlineContent = mapOf(
        SOURCES_ICON_ID to InlineTextContent(Placeholder(1.4.em, 1.4.em, PlaceholderVerticalAlign.TextCenter)) {
            Icon(
                painter = painterResource(Res.drawable.ic_sources),
                contentDescription = null,
                tint = color,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onSourcesClick)
                    .testTag(LandingScreenTags.NO_PROVIDER_SOURCES),
            )
        },
    )
    Text(
        text = text,
        inlineContent = inlineContent,
        color = color,
        style = MaterialTheme.typography.bodyLarge,
        modifier = modifier
            .heightIn(min = 72.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .semantics {
                contentDescription = template.replaceFirst(PLACEHOLDER, sourcesWord)
                onClick(label = selectSources) {
                    onSourcesClick()
                    true
                }
            },
    )
}

private val previewRows = listOf(
    RateRowState(
        RateType.USD,
        cards = listOf(
            RateCardState(SourceType(1), ValueType.AVG, "Source A", "50.2553 TL"),
            RateCardState(SourceType(2), ValueType.BUY, "Source B Buy", "50.2494 TL"),
            RateCardState(SourceType(2), ValueType.SELL, "Source B Sell", ""),
        ),
    ),
    RateRowState(RateType.EUR, cards = listOf(RateCardState(SourceType(1), ValueType.AVG, "Source A", "55.7324 TL"))),
    RateRowState(RateType.ONS_TRY, cards = emptyList()),
    RateRowState(RateType.EUR_USD, cards = listOf(RateCardState(SourceType(1), ValueType.AVG, "Source A", "1.1093"))),
    RateRowState(RateType.ONS, cards = listOf(RateCardState(SourceType(1), ValueType.AVG, "Source A", "3,947.89 $"))),
)

@Preview
@Composable
private fun LandingScreenPreview() = RatesTheme {
    LandingScreen(SourcesStatus.READY, previewRows, "10 secs", {}, { _, _ -> }, {}, {}, {}, {})
}

@Preview(uiMode = AndroidUiModes.UI_MODE_NIGHT_YES)
@Composable
private fun LandingScreenDarkPreview() = RatesTheme {
    LandingScreen(SourcesStatus.READY, previewRows, "10 secs", {}, { _, _ -> }, {}, {}, {}, {})
}
