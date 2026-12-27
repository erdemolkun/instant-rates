package dynoapps.exchange_rates

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import dynoapps.exchange_rates.settings.ThemeMode
import dynoapps.exchange_rates.ui.compose.InstantChoiceDialog
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val ThemeMode.label: StringResource
    get() = when (this) {
        ThemeMode.LIGHT -> Res.string.theme_light
        ThemeMode.DARK -> Res.string.theme_dark
        ThemeMode.SYSTEM -> Res.string.theme_system
    }

/**
 * Lets the user make the app light or dark, or follow the device setting. Tapping an option calls
 * [onSelect] at once; OK closes the dialog.
 */
@Composable
fun ThemeDialog(selected: ThemeMode, onSelect: (ThemeMode) -> Unit, onDismiss: () -> Unit) {
    InstantChoiceDialog(
        title = stringResource(Res.string.theme),
        items = ThemeMode.entries.map { stringResource(it.label) },
        selected = selected.ordinal,
        confirmText = stringResource(Res.string.ok),
        onSelect = { index -> onSelect(ThemeMode.entries[index]) },
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun ThemeDialogPreview() = RatesTheme {
    ThemeDialog(selected = ThemeMode.SYSTEM, onSelect = {}, onDismiss = {})
}
