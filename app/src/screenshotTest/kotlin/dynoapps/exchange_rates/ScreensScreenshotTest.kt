package dynoapps.exchange_rates

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.toArgb
import com.android.tools.screenshot.PreviewTest
import dynoapps.exchange_rates.alarm.AlarmItemState
import dynoapps.exchange_rates.alarm.AlarmsScreen
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.ui.compose.RatesTheme

// Screen-level screenshots: each screen with representative state, at every window size and in
// the dark theme and at a large font. Behaviour is covered by the UI tests, not here.

private val rows = listOf(
    RateRowState(
        RateType.USD, R.drawable.ic_dollar, insetIcon = true,
        cards = listOf(
            RateCardState(SourceType.ALTININ, ValueType.AVG, "Altın.in", "50,2553 TL"),
            RateCardState(SourceType.YAPIKREDI, ValueType.BUY, "Yapı Kredi Buy", "50,9806 TL"),
            RateCardState(SourceType.YAPIKREDI, ValueType.SELL, "Yapı Kredi Sell", "50,9868 TL"),
        ),
    ),
    RateRowState(
        RateType.EUR, R.drawable.ic_euro, insetIcon = true,
        cards = listOf(RateCardState(SourceType.ALTININ, ValueType.AVG, "Altın.in", "55,7324 TL")),
    ),
    // No enabled source provides gram gold: the row explains how to enable one.
    RateRowState(RateType.ONS_TRY, R.drawable.ic_gold, insetIcon = false, cards = emptyList()),
    RateRowState(
        RateType.EUR_USD, R.drawable.ic_exchange_eur_usd, insetIcon = false,
        // A source whose first result hasn't arrived yet shows no value.
        cards = listOf(RateCardState(SourceType.ALTININ, ValueType.AVG, "Altın.in", "")),
    ),
    RateRowState(
        RateType.ONS, R.drawable.ic_gold, insetIcon = false,
        cards = listOf(RateCardState(SourceType.ALTININ, ValueType.AVG, "Altın.in", "3.947,89 $")),
    ),
)

@Composable
private fun Landing() = RatesTheme {
    LandingScreen(rows, "10 secs", {}, { _, _ -> }, {}, {}, {}, {})
}

@PreviewTest
@ScreenSizes
@Composable
fun LandingScreenSizes() = Landing()

@PreviewTest
@ScreenVariants
@Composable
fun LandingScreenVariants() = Landing()

private val alarms = listOf(
    AlarmItemState(1, isAbove = true, value = "51,0000 TL", rateIcon = R.drawable.ic_dollar, sourceName = "Altın.in", sourceColor = 0xFFE0A82E.toInt(), isEnabled = true),
    AlarmItemState(2, isAbove = false, value = "54,5000 TL", rateIcon = R.drawable.ic_euro, sourceName = "Yapı Kredi", sourceColor = 0xFF2E7DE0.toInt(), isEnabled = true),
    // A disabled alarm is dimmed.
    AlarmItemState(3, isAbove = true, value = "3.900 $", rateIcon = R.drawable.ic_gold, sourceName = "Bloomberg HT", sourceColor = 0xFF8E44AD.toInt(), isEnabled = false),
)

@Composable
private fun Alarms(items: List<AlarmItemState> = alarms, enabled: Boolean = true, notificationsOff: Boolean = false) = RatesTheme {
    AlarmsScreen(items, enabled, {}, { _, _ -> }, {}, {}, {}, notificationsOff = notificationsOff)
}

@PreviewTest
@ScreenSizes
@Composable
fun AlarmsScreenSizes() = Alarms()

@PreviewTest
@ScreenVariants
@Composable
fun AlarmsScreenVariants() = Alarms()

@PreviewTest
@ScreenVariants
@Composable
fun AlarmsScreenEmpty() = Alarms(items = emptyList())

@PreviewTest
@ScreenVariants
@Composable
fun AlarmsScreenSwitchedOff() = Alarms(enabled = false)

/** With notifications off, a notice explains why alarms can't alert. */
@PreviewTest
@ScreenVariants
@Composable
fun AlarmsScreenNotificationsOff() = Alarms(notificationsOff = true)

@Composable
private fun Chart() = RatesTheme {
    // The live chart needs a ViewModel; a placeholder keeps the screen's layout in the picture.
    ChartScreen(
        title = "Dollar / TL Graph",
        isRefreshing = false,
        onRefresh = {},
        onBack = {},
        onIntervalClick = {},
        onSourcesClick = {},
        chart = { modifier -> Box(modifier, contentAlignment = Alignment.Center) { Text("Chart") } },
    )
}

@PreviewTest
@ScreenSizes
@Composable
fun ChartScreenSizes() = Chart()

@PreviewTest
@ScreenVariants
@Composable
fun ChartScreenVariants() = Chart()
