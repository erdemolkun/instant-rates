package dynoapps.exchange_rates.ui.compose

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dynoapps.exchange_rates.settings.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/** Whether the app is dark under the user's theme choice; recomposes when either changes. */
@Composable
fun StateFlow<ThemeMode>.collectIsDark(): Boolean {
    // collectAsState rather than the lifecycle-aware variant: dialog hosts have no lifecycle owner of
    // their own, and reading a StateFlow costs nothing.
    val mode by collectAsState()
    return mode.isDark(isSystemInDarkTheme())
}
