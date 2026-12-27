package dynoapps.exchange_rates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dynoapps.exchange_rates.navigation.AppNavigation
import dynoapps.exchange_rates.navigation.rememberAppBackStack
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.compose.collectIsDark

/**
 * The whole app: its screens, in the user's theme. Koin has to be started first.
 *
 * [requestedRoute] is a screen to open on top, such as the alarms from a notification;
 * [onRouteOpened] is called once it is. [overlay] is drawn over the screens, in the same theme.
 */
@Composable
fun RatesApp(
    appInfo: AppInfo,
    settings: SettingsRepository,
    onAlarmAdded: () -> Unit,
    onTurnOnNotifications: () -> Unit,
    requestedRoute: NavKey? = null,
    onRouteOpened: () -> Unit = {},
    overlay: @Composable () -> Unit = {},
) {
    val themeMode by settings.themeMode.collectAsStateWithLifecycle()
    val backStack = rememberAppBackStack()
    LaunchedEffect(requestedRoute) {
        val route = requestedRoute ?: return@LaunchedEffect
        // On top of the current screen, so back returns to it.
        if (backStack.lastOrNull() != route) backStack.add(route)
        onRouteOpened()
    }
    RatesTheme(darkTheme = settings.themeMode.collectIsDark()) {
        AppNavigation(
            backStack = backStack,
            appInfo = appInfo,
            themeMode = themeMode,
            onThemeSelected = settings::setThemeMode,
            onAlarmAdded = onAlarmAdded,
            onTurnOnNotifications = onTurnOnNotifications,
        )
        overlay()
    }
}
