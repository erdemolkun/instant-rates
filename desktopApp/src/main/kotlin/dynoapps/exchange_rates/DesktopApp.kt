package dynoapps.exchange_rates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.compose.LifecycleStartEffect
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.settings.SettingsRepository
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.Koin

/** What the window shows: all of the app's screens. */
@Composable
internal fun DesktopApp(koin: Koin) {
    val settings = remember { koin.get<SettingsRepository>() }
    val rates = remember { koin.get<RatesRepository>() }
    val sources = remember { koin.get<SourcesRepository>() }

    // Until the window is minimised, also while another window has the focus: on a computer the rates are
    // often watched while doing something else.
    LifecycleStartEffect(Unit) {
        // The list of sources first: without it there is nothing to poll.
        sources.setUpdating(true)
        rates.setPolling(true)
        onStopOrDispose {
            sources.setUpdating(false)
            rates.setPolling(false)
        }
    }

    // Nothing until the settings are there, or the default theme would show first.
    var isLoaded by remember { mutableStateOf(settings.isLoaded) }
    LaunchedEffect(Unit) {
        settings.awaitLoaded()
        isLoaded = true
    }
    if (isLoaded) {
        RatesApp(
            appInfo = remember { koin.get() },
            settings = settings,
            // A computer doesn't ask before the first notification.
            onAlarmAdded = {},
            onTurnOnNotifications = {},
        )
    }
}

/** Waits until what was just saved, such as the last rates, is on the disk, but not long: the user is closing the app. */
internal fun Koin.awaitSaved() = runBlocking {
    // Changes are written one after another, so one that changes nothing ends after all that came before.
    withTimeoutOrNull(SAVE_TIMEOUT_MILLIS) { get<DataStore<Preferences>>().updateData { it } }
}

private const val SAVE_TIMEOUT_MILLIS = 2_000L
