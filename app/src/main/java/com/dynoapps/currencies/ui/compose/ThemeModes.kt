package com.dynoapps.currencies.ui.compose

import android.content.res.Configuration
import android.content.res.Resources
import com.dynoapps.currencies.settings.ThemeMode

/** Whether the app is dark in this mode, with [resources] giving the device setting. */
fun ThemeMode.isDark(resources: Resources): Boolean =
    isDark(systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)
