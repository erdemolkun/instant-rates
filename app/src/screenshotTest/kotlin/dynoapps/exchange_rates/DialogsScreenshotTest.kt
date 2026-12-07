package dynoapps.exchange_rates

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import dynoapps.exchange_rates.alarm.AddAlarmDialog
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.settings.RatesServerSetting
import dynoapps.exchange_rates.settings.ThemeMode
import dynoapps.exchange_rates.ui.compose.RatesTheme

// Component-level screenshots of the dialogs, in both themes and at a large font.

@PreviewTest
@ComponentVariants
@Composable
fun AddAlarmDialogScreenshot() = RatesTheme {
    AddAlarmDialog(
        sources = listOf(
            CurrencySource("Altın.in", SourceType.ALTININ, 0, true, listOf(RateType.USD, RateType.EUR), isAverage = true),
            CurrencySource("Bloomberg HT", SourceType.BLOOMBERGHT, 0, true, listOf(RateType.USD), isAverage = true),
        ),
        initialSource = SourceType.ALTININ,
        initialRateType = RateType.EUR,
        initialValue = "55.5",
        onAdd = { _, _, _, _ -> },
        onDismiss = {},
    )
}

@PreviewTest
@ComponentVariants
@Composable
fun ThemeDialogScreenshot() = RatesTheme {
    ThemeDialog(selected = ThemeMode.SYSTEM, onSelect = {}, onDismiss = {})
}

@PreviewTest
@ComponentVariants
@Composable
fun RatesServerDialogScreenshot() = RatesTheme {
    RatesServerDialog(RatesServerSetting(enabled = true, url = "http://10.0.2.2:8080/"), onSave = {}, onDismiss = {})
}

@PreviewTest
@ComponentVariants
@Composable
fun RatesServerDialogInvalidScreenshot() = RatesTheme {
    RatesServerDialog(RatesServerSetting(enabled = true, url = "rates.example.com"), onSave = {}, onDismiss = {})
}
