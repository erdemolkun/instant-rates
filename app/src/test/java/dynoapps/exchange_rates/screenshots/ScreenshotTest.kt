package dynoapps.exchange_rates.screenshots

import android.app.Application
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.background
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.fontScale
import com.github.takahirom.roborazzi.locale
import com.github.takahirom.roborazzi.size
import com.github.takahirom.roborazzi.uiMode
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import dynoapps.exchange_rates.AboutScreen
import dynoapps.exchange_rates.ChartLine
import dynoapps.exchange_rates.ChartPoint
import dynoapps.exchange_rates.ChartScreen
import dynoapps.exchange_rates.ChartSeries
import dynoapps.exchange_rates.ChartUiState
import dynoapps.exchange_rates.LandingScreen
import dynoapps.exchange_rates.NavigationBottomSheet
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.RateCardState
import dynoapps.exchange_rates.RateChart
import dynoapps.exchange_rates.RateRowState
import dynoapps.exchange_rates.SourcesStatus
import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.ThemeDialog
import dynoapps.exchange_rates.alarm.AddAlarmDialog
import dynoapps.exchange_rates.alarm.AlarmItemState
import dynoapps.exchange_rates.alarm.AlarmsScreen
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourceColor
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.settings.ThemeMode
import dynoapps.exchange_rates.show
import dynoapps.exchange_rates.ui.compose.IntervalDialog
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.compose.SourcesDialog
import java.util.Calendar
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshots of the whole app window, rendered on Robolectric by Roborazzi and compared with the
 * images in src/test/screenshots. Screens are captured at nine window sizes (400, 610 and 900 dp
 * wide by 400, 500 and 1000 dp tall) and a tablet's, in the dark theme and at 1.5× font; dialogs and the
 * navigation sheet open over their screen, in the light and dark themes and at 1.5× font.
 * Behaviour is covered by the unit and device tests, not here.
 *
 * Each case is its own test, so one capture's configuration never carries over to the next. A plain
 * test run skips the captures; see app/build.gradle.kts for recording and verifying.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// A plain Application: the screens get their state as parameters, so Koin isn't needed. Rendered at
// 2x (xhdpi), so text stays readable in diffs.
@Config(application = Application::class, sdk = [36], qualifiers = "xhdpi")
class ScreenshotTest(private val case: Case) {

    /** One screenshot: a [name] for its file, the [variant] to render it in, and its [content]. */
    class Case(val name: String, val variant: Variant, val content: @Composable () -> Unit) {
        override fun toString() = "${name}_${variant.name}"
    }

    /** A window size, theme, font scale or language. */
    class Variant(
        val name: String,
        val widthDp: Int = 0,
        val heightDp: Int = 0,
        val dark: Boolean = false,
        val fontScale: Float = 1f,
        val locale: String? = null,
    )

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun capture() {
        val variant = case.variant
        captureRoboImage(
            filePath = "src/test/screenshots/$case.png",
            roborazziComposeOptions = RoborazziComposeOptions {
                if (variant.widthDp > 0) size(widthDp = variant.widthDp, heightDp = variant.heightDp)
                background(showBackground = true)
                if (variant.dark) uiMode(Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL)
                if (variant.fontScale != 1f) fontScale(variant.fontScale)
                variant.locale?.let { locale(it) }
                addOption(PlatformDialogWidth)
            },
        ) {
            RatesTheme(darkTheme = variant.dark) { case.content() }
        }
    }

    companion object {
        private val sizes = listOf(400, 610, 900).flatMap { w ->
            listOf(400, 500, 1000).map { h -> Variant("w$w-h$h", widthDp = w, heightDp = h) }
        }

        /** A 10 inch tablet on its side. */
        private val tabletVariant = Variant("tablet", widthDp = 1280, heightDp = 800)

        /** A phone-sized screen in the dark theme and with a large font. */
        private val screenVariants = listOf(
            Variant("dark", widthDp = 400, heightDp = 500, dark = true),
            Variant("font150", widthDp = 400, heightDp = 500, fontScale = 1.5f),
        )

        /** A phone-sized app screen with a dialog or sheet open, in both themes and at a large font. */
        private val overlayVariants = listOf(
            Variant("light", widthDp = 400, heightDp = 800),
            Variant("dark", widthDp = 400, heightDp = 800, dark = true),
            Variant("font150", widthDp = 400, heightDp = 800, fontScale = 1.5f),
        )

        /** Turkish words are often longer: for the places with the least room to spare. */
        private val turkishVariant = Variant("tr-font150", widthDp = 400, heightDp = 800, fontScale = 1.5f, locale = "tr")

        private fun screen(name: String, content: @Composable () -> Unit) =
            (sizes + tabletVariant + screenVariants).map { Case(name, it, content) }

        private fun screenStates(name: String, content: @Composable () -> Unit) =
            screenVariants.map { Case(name, it, content) }

        /**
         * [overlay] open over [screen], as the user sees it: the screen behind, dimmed, and the
         * dialog or sheet in its own window on top. Roborazzi captures every window of the app.
         */
        private fun open(name: String, screen: @Composable () -> Unit, overlay: @Composable () -> Unit) =
            overlayVariants.map {
                Case(name, it) {
                    Box(Modifier.fillMaxSize()) {
                        screen()
                        overlay()
                    }
                }
            }

        /** For the release page, which .github/scripts/release-screenshots.sh puts them on. */
        private fun release(name: String, content: @Composable () -> Unit) = listOf(
            Case("Release_$name", Variant("light", widthDp = 400, heightDp = 720), content),
            Case("Release_$name", Variant("dark", widthDp = 400, heightDp = 720, dark = true), content),
        )

        @JvmStatic
        @Parameters(name = "{0}")
        fun cases(): List<Case> =
            screen("LandingScreen") { Landing() } +
                screenStates("LandingScreenLoading") {
                    // Stops the loading indicator, which would never let the capture start.
                    CompositionLocalProvider(LocalInspectionMode provides true) { Landing(SourcesStatus.LOADING) }
                } +
                screenStates("LandingScreenFailed") { Landing(SourcesStatus.FAILED) } +
                screenStates("LandingScreenSaved") { Landing(shownRows = savedRows) } +
                Case("LandingScreenSaved", Variant("light", widthDp = 400, heightDp = 500)) { Landing(shownRows = savedRows) } +
                screen("ChartScreen") { Chart() } +
                screen("AlarmsScreen") { Alarms() } +
                screenStates("AlarmsScreenEmpty") { Alarms(items = emptyList()) } +
                screenStates("AlarmsScreenSwitchedOff") { Alarms(enabled = false) } +
                screenStates("AlarmsScreenNotificationsOff") { Alarms(notificationsOff = true) } +
                screenStates("AlarmsScreenDelete") { Alarms(openItem = 2) } +
                Case("AlarmsScreenDelete", Variant("light", widthDp = 400, heightDp = 500)) { Alarms(openItem = 2) } +
                screenStates("AboutScreen") { About() } +
                Case("AboutScreen", Variant("light", widthDp = 400, heightDp = 720)) { About() } +
                Case("AboutScreen", tabletVariant) { About() } +
                Case("AlarmsScreenEmpty", tabletVariant) { Alarms(items = emptyList()) } +
                open("LandingScreen_NavigationSheet", { Landing() }) { MenuSheet() } +
                open("LandingScreen_ThemeDialog", { Landing() }) {
                    ThemeDialog(selected = ThemeMode.SYSTEM, onSelect = {}, onDismiss = {})
                } +
                open("LandingScreen_SourcesDialog", { Landing() }) { SourcesDialog(sources, onApply = {}, onDismiss = {}) } +
                open("LandingScreen_IntervalDialog", { Landing() }) { Interval() } +
                open("LandingScreen_AddAlarmDialog", { Landing() }) { AddAlarm() } +
                open("AlarmsScreen_AddAlarmDialog", { Alarms() }) { AddAlarm() } +
                Case("AddAlarmDialog", turkishVariant) { AddAlarm() } +
                Case("AlarmsScreen", turkishVariant) { Alarms(enabled = false) } +
                release("Main") { Landing(shownRows = releaseRows) } +
                release("Chart") { Chart() } +
                release("Alarms") { Alarms() }
    }
}

// The sources' colours, as the server sends them.
private val altinInColor = SourceColor(0xFFD4AF37.toInt(), 0xFFD4AF37.toInt())
private val bigparaColor = SourceColor(0xFFF57C00.toInt(), 0xFFF57C00.toInt())
private val yapiKrediColor = SourceColor(0xFF3F51B5.toInt(), 0xFFA2AEF2.toInt())
private val bloombergColor = SourceColor(0xFFBD1B2D.toInt(), 0xFFF19AA4.toInt())
private val tcmbColor = SourceColor(0xFF00796B.toInt(), 0xFF80CBC4.toInt())

private val sources = listOf(
    CurrencySource("Altın.in", TestSources.ALTININ, altinInColor, true, listOf(RateType.USD, RateType.EUR), isAverage = true),
    CurrencySource("Bigpara", TestSources.BIGPARA, bigparaColor, false, listOf(RateType.USD)),
    CurrencySource("Yapı Kredi", TestSources.YAPIKREDI, yapiKrediColor, true, listOf(RateType.USD, RateType.EUR, RateType.ONS_TRY)),
    CurrencySource("Bloomberg HT", TestSources.BLOOMBERGHT, bloombergColor, true, listOf(RateType.USD), isAverage = true),
    CurrencySource("TCMB", TestSources.TCMB, tcmbColor, false, listOf(RateType.USD, RateType.EUR)),
)

private val rows = listOf(
    RateRowState(
        RateType.USD,
        cards = listOf(
            RateCardState(TestSources.ALTININ, ValueType.AVG, "Altın.in", "50,2553 TL"),
            RateCardState(TestSources.YAPIKREDI, ValueType.BUY, "Yapı Kredi Buy", "50,9806 TL"),
            RateCardState(TestSources.YAPIKREDI, ValueType.SELL, "Yapı Kredi Sell", "50,9868 TL"),
        ),
    ),
    RateRowState(
        RateType.EUR,
        cards = listOf(RateCardState(TestSources.ALTININ, ValueType.AVG, "Altın.in", "55,7324 TL")),
    ),
    // No enabled source provides gram gold: the row explains how to enable one.
    RateRowState(RateType.ONS_TRY, cards = emptyList()),
    RateRowState(
        RateType.EUR_USD,
        // A source whose first result hasn't arrived yet shows no value.
        cards = listOf(RateCardState(TestSources.ALTININ, ValueType.AVG, "Altın.in", "")),
    ),
    RateRowState(
        RateType.ONS,
        cards = listOf(RateCardState(TestSources.ALTININ, ValueType.AVG, "Altın.in", "3.947,89 $")),
    ),
)

/** [rows] while the server hasn't answered yet, with the values from the last time. */
private val savedRows = rows.map { row -> row.copy(cards = row.cards.map { it.copy(isSaved = it.value.isNotEmpty()) }) }

/** Every rate with its values, unlike [rows], which has gaps to test. */
private val releaseRows = listOf(
    RateRowState(
        RateType.USD,
        cards = listOf(
            RateCardState(TestSources.ALTININ, ValueType.AVG, "Altın.in", "50,2553 TL"),
            RateCardState(TestSources.YAPIKREDI, ValueType.BUY, "Yapı Kredi Buy", "50,9806 TL"),
            RateCardState(TestSources.YAPIKREDI, ValueType.SELL, "Yapı Kredi Sell", "50,9868 TL"),
        ),
    ),
    RateRowState(
        RateType.EUR,
        cards = listOf(
            RateCardState(TestSources.ALTININ, ValueType.AVG, "Altın.in", "55,7324 TL"),
            RateCardState(TestSources.YAPIKREDI, ValueType.BUY, "Yapı Kredi Buy", "56,4871 TL"),
        ),
    ),
    RateRowState(
        RateType.ONS_TRY,
        cards = listOf(RateCardState(TestSources.YAPIKREDI, ValueType.BUY, "Yapı Kredi Buy", "6.471,25 TL")),
    ),
    RateRowState(
        RateType.EUR_USD,
        cards = listOf(RateCardState(TestSources.ALTININ, ValueType.AVG, "Altın.in", "1,109")),
    ),
    RateRowState(
        RateType.ONS,
        cards = listOf(RateCardState(TestSources.ALTININ, ValueType.AVG, "Altın.in", "3.947,89 $")),
    ),
)

@Composable
private fun Landing(status: SourcesStatus = SourcesStatus.READY, shownRows: List<RateRowState> = rows) =
    LandingScreen(status, shownRows, "10 secs", {}, { _, _ -> }, {}, {}, {}, {}) { _, modifier -> SampleChart(modifier) }

private val alarms = listOf(
    AlarmItemState(1, isAbove = true, value = "51,0000 TL", rateType = RateType.USD, sourceName = "Altın.in", sourceColor = altinInColor, isEnabled = true),
    AlarmItemState(2, isAbove = false, value = "54,5000 TL", rateType = RateType.EUR, sourceName = "Yapı Kredi", sourceColor = yapiKrediColor, isEnabled = true),
    // A disabled alarm is dimmed.
    AlarmItemState(3, isAbove = true, value = "3.900 $", rateType = RateType.ONS, sourceName = "Bloomberg HT", sourceColor = bloombergColor, isEnabled = false),
)

@Composable
private fun Alarms(items: List<AlarmItemState> = alarms, enabled: Boolean = true, notificationsOff: Boolean = false, openItem: Long? = null) =
    AlarmsScreen(items, enabled, {}, { _, _ -> }, {}, {}, {}, notificationsOff = notificationsOff, initialOpenItem = openItem)

/** When the sample chart starts: 14:00 in whatever time zone the test runs, so its labels are fixed. */
private val chartStart: Long = Calendar.getInstance().apply {
    clear()
    set(2026, Calendar.JANUARY, 5, 14, 0, 0)
}.timeInMillis

/** Twenty polls, 10 seconds apart, of two average sources and a buy/sell one. */
private val chartState = ChartUiState(
    startMillis = chartStart,
    windowSeconds = 200,
    endSeconds = 200,
    series = listOf(
        chartLine("Altın.in", altinInColor, 51.02f, phase = 0),
        chartLine("Bloomberg HT", bloombergColor, 51.05f, phase = 3),
        chartLine("Yapı Kredi Sell", yapiKrediColor, 51.16f, phase = 6, dashed = true),
        chartLine("Yapı Kredi Buy", yapiKrediColor, 50.90f, phase = 6),
    ),
)

/** A line that wanders around [base] and rises a little; the same on every run. */
private fun chartLine(name: String, color: SourceColor, base: Float, phase: Int, dashed: Boolean = false): ChartSeries {
    val steps = listOf(0, 1, 1, 2, 1, 3, 4, 3, 2, 3, 5, 4, 4, 6, 5, 7, 6, 6, 8, 7)
    return ChartSeries(ChartLine(name, color, dashed), steps.indices.map { i ->
        ChartPoint(seconds = (i + 1) * 10L, value = base + (steps[(i + phase) % steps.size] + i / 2) * 0.005f)
    })
}

@Composable
private fun Chart() = ChartScreen(
    title = "Dollar / TL Graph",
    interval = "10 secs",
    isRefreshing = false,
    onRefresh = {},
    onBack = {},
    onIntervalClick = {},
    onSourcesClick = {},
    chart = { modifier -> SampleChart(modifier) },
)

/** The app's own chart, with sample rates in place of the view model's. */
@Composable
private fun SampleChart(modifier: Modifier) {
    val model = remember { CartesianChartModelProducer().also { runBlocking { it.show(chartState) } } }
    // In inspection mode Vico prepares the chart at once instead of on a background thread, so
    // it's always there when the screenshot is taken.
    CompositionLocalProvider(LocalInspectionMode provides true) {
        RateChart(model, chartStart, RateType.USD, contentDescription = "Dollar / TL Graph", modifier = modifier)
    }
}

/** The sources with made-up sites. */
@Composable
private fun About() = AboutScreen(
    sources = sources.map { it.copy(website = "https://www.${it.type.name.lowercase()}.example/") },
    onOpenWebsite = {},
    onBack = {},
    appName = stringResource(R.string.app_name),
    version = "0.7",
)

/** The navigation sheet as the app opens it: the bottom sheet itself, expanded. */
@Composable
private fun MenuSheet() = NavigationBottomSheet(
    appName = stringResource(R.string.app_name),
    version = "0.5",
    onChartSelected = {},
    onAlarmsSelected = {},
    onThemeSelected = {},
    onAboutSelected = {},
    onDismiss = {},
)

@Composable
private fun AddAlarm() = AddAlarmDialog(
    sources = sources.filter { it.isEnabled && it.isAverage },
    initialSource = TestSources.ALTININ,
    initialRateType = RateType.EUR,
    initialValue = "55.5",
    onAdd = { _, _, _, _ -> },
    onDismiss = {},
)

@Composable
private fun Interval() = IntervalDialog(
    options = listOf("3 secs", "5 secs", "10 secs", "15 secs", "20 secs", "30 secs", "1 min"),
    selectedIndex = 2,
    onApply = {},
    onDismiss = {},
)
