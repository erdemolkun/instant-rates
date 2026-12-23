package dynoapps.exchange_rates

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.ui.compose.BarAction
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.compose.tabularNumbers

/** Test tags for [LandingScreen]. */
object LandingScreenTags {
    const val SOURCES_NOTICE = "sources_notice"
    const val NO_PROVIDER_SOURCES = "no_provider_sources"
    fun row(rateType: RateType) = "rate_row_${rateType.id}"
    fun noProvider(rateType: RateType) = "no_provider_${rateType.id}"
    fun card(rateType: RateType, source: SourceType, valueType: ValueType) = "rate_card_${rateType.id}_${source.id}_${valueType.id}"
}

private const val SOURCES_ICON_ID = "sources"
private const val PLACEHOLDER = "%1\$s"

/** The main screen: the polling interval and a row of rate cards per rate type. */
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
) {
    Scaffold(
        bottomBar = {
            BottomAppBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                BarAction(R.drawable.ic_hamburger, stringResource(R.string.menu), onMenuClick)
                Spacer(Modifier.weight(1f))
                BarAction(R.drawable.ic_update_white_24dp, stringResource(R.string.time_interval), onIntervalClick)
                BarAction(R.drawable.ic_sources_24dp, stringResource(R.string.sources), onSourcesClick)
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddAlarmClick) {
                Icon(painterResource(R.drawable.ic_add_alarm_white_24dp), stringResource(R.string.add_alarm))
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
    ) { padding ->
        Box {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(bottom = 32.dp),
            ) {
                Text(
                    text = stringResource(R.string.interval_hint, intervalSelection),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 12.dp),
                )
                if (sourcesStatus != SourcesStatus.READY) SourcesNotice(failed = sourcesStatus == SourcesStatus.FAILED)
                else rows.forEach { row ->
                    // Capture the rate type, not the row: a new row object arrives with every poll,
                    // and capturing it would give every card new lambdas, so none could skip.
                    val rateType = row.rateType
                    RateRow(
                        row = row,
                        onCardClick = { onCardClick(rateType) },
                        onCardLongClick = { card -> onCardLongClick(rateType, card) },
                        onSourcesClick = onSourcesClick,
                    )
                }
            }
            // This screen has no top bar, so cards scroll under the status bar: keep its icons legible.
            StatusBarProtection()
        }
    }
}

/** Shown before the app has its first list of sources: that it is loading, or that it can't (yet). */
@Composable
private fun SourcesNotice(failed: Boolean) {
    Text(
        text = stringResource(if (failed) R.string.sources_failed else R.string.sources_loading),
        color = MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(LandingScreenTags.SOURCES_NOTICE),
    )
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
 * The rate type's icon followed by its cards, which scroll sideways, or by a message when no
 * enabled source provides the rate.
 */
@Composable
fun RateRow(
    row: RateRowState,
    onCardClick: () -> Unit,
    onCardLongClick: (RateCardState) -> Unit,
    onSourcesClick: () -> Unit,
) {
    val rowModifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp)
        .testTag(LandingScreenTags.row(row.rateType))
    if (row.cards.isEmpty()) {
        Row(modifier = rowModifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            RateIcon(row.icon, row.insetIcon)
            NoProviderLabel(
                onSourcesClick = onSourcesClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag(LandingScreenTags.noProvider(row.rateType)),
            )
        }
    } else {
        Row(
            modifier = rowModifier
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RateIcon(row.icon, row.insetIcon)
            row.cards.forEach { card ->
                RateCard(
                    card = card,
                    onClick = onCardClick,
                    onLongClick = { onCardLongClick(card) },
                    modifier = Modifier.testTag(LandingScreenTags.card(row.rateType, card.source, card.valueType)),
                )
            }
        }
    }
}

@Composable
private fun RateIcon(@DrawableRes icon: Int, inset: Boolean) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier
            .padding(6.dp)
            .size(32.dp)
            .padding(if (inset) 4.dp else 0.dp),
    )
}

/**
 * A source's value for a rate type. Tapping opens the chart, a long press offers an alarm. The value
 * fades out and in when it changes.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RateCard(card: RateCardState, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    val valueAlpha = remember { Animatable(1f) }
    var shownValue by remember { mutableStateOf(card.value) }
    LaunchedEffect(card.value) {
        // Only animate changes, not the first value.
        if (card.value == shownValue) return@LaunchedEffect
        shownValue = card.value
        valueAlpha.animateTo(0.3f, tween(450, easing = FastOutSlowInEasing))
        valueAlpha.animateTo(1f, tween(450, easing = LinearOutSlowInEasing))
    }
    Card(
        modifier = modifier.padding(4.dp),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(
            modifier = Modifier
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .defaultMinSize(minWidth = 100.dp, minHeight = 72.dp)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(card.title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = card.value,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleLargeEmphasized.tabularNumbers,
                modifier = Modifier.graphicsLayer { alpha = valueAlpha.value },
            )
        }
    }
}

/**
 * "No supported provider found, click 🏛 to change", with the bottom bar's sources icon in the
 * text. Clicking the icon opens the source selection. Screen readers hear the word "Sources", and
 * activating the label opens the source selection too.
 */
@Composable
fun NoProviderLabel(onSourcesClick: () -> Unit, modifier: Modifier = Modifier) {
    val template = stringResource(R.string.no_provider_found)
    val sourcesWord = stringResource(R.string.sources)
    val selectSources = stringResource(R.string.select_sources)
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
                painter = painterResource(R.drawable.ic_sources_24dp),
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
        RateType.USD, R.drawable.ic_dollar, insetIcon = true,
        cards = listOf(
            RateCardState(SourceType(1), ValueType.AVG, "Source A", "50.2553 TL"),
            RateCardState(SourceType(2), ValueType.BUY, "Source B Buy", "50.2494 TL"),
            RateCardState(SourceType(2), ValueType.SELL, "Source B Sell", ""),
        ),
    ),
    RateRowState(RateType.EUR, R.drawable.ic_euro, insetIcon = true, cards = listOf(RateCardState(SourceType(1), ValueType.AVG, "Source A", "55.7324 TL"))),
    RateRowState(RateType.ONS_TRY, R.drawable.ic_gold, insetIcon = false, cards = emptyList()),
    RateRowState(RateType.EUR_USD, R.drawable.ic_exchange_eur_usd, insetIcon = false, cards = listOf(RateCardState(SourceType(1), ValueType.AVG, "Source A", "1.1093"))),
    RateRowState(RateType.ONS, R.drawable.ic_gold, insetIcon = false, cards = listOf(RateCardState(SourceType(1), ValueType.AVG, "Source A", "3,947.89 $"))),
)

@Preview
@Composable
private fun LandingScreenPreview() = RatesTheme {
    LandingScreen(SourcesStatus.READY, previewRows, "10 secs", {}, { _, _ -> }, {}, {}, {}, {})
}

@Preview(uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LandingScreenDarkPreview() = RatesTheme {
    LandingScreen(SourcesStatus.READY, previewRows, "10 secs", {}, { _, _ -> }, {}, {}, {}, {})
}
