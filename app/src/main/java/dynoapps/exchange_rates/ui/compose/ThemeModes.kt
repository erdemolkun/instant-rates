package dynoapps.exchange_rates.ui.compose

import android.content.res.Configuration
import android.content.res.Resources
import dynoapps.exchange_rates.settings.ThemeMode

/** Whether the app is dark in this mode, with [resources] giving the device setting. */
fun ThemeMode.isDark(resources: Resources): Boolean =
    isDark(systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)
