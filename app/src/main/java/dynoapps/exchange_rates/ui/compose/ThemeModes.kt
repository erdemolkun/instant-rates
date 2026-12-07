package dynoapps.exchange_rates.ui.compose

import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dynoapps.exchange_rates.settings.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/** Whether the app is dark in this mode, with [resources] giving the device setting. */
fun ThemeMode.isDark(resources: Resources): Boolean =
    isDark(systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)

/** Whether the app is dark under the user's theme choice; recomposes when either changes. */
@Composable
fun StateFlow<ThemeMode>.collectIsDark(): Boolean {
    // collectAsState rather than the lifecycle-aware variant: dialog hosts have no lifecycle owner of
    // their own, and reading a StateFlow costs nothing.
    val mode by collectAsState()
    return mode.isDark(isSystemInDarkTheme())
}
