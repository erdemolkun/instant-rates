package dynoapps.exchange_rates

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.touchlab.kermit.Logger
import dynoapps.exchange_rates.alarm.AlarmChecker
import dynoapps.exchange_rates.alarm.IosNotifications
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.di.iosModules
import dynoapps.exchange_rates.navigation.Alarms
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.settings.ThemeMode
import kotlin.experimental.ExperimentalNativeApi
import org.koin.core.Koin
import org.koin.core.context.startKoin
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController

/** The app as iosApp, the Xcode project, uses it. */
object IosApp {

    private lateinit var koin: Koin

    /** Call it once, when the app starts. */
    fun start() {
        // As on Android, release builds log nothing.
        @OptIn(ExperimentalNativeApi::class)
        if (!Platform.isDebugBinary) Logger.setLogWriters(emptyList())
        koin = startKoin { modules(iosModules) }.koin
        IosNotifications.start()
        // The checker must see every fetch, so it starts before any screen can start polling.
        koin.get<AlarmChecker>().start(koin.get<RatesRepository>().rateEvents)
    }

    /** All of the app's screens. */
    fun viewController(): UIViewController {
        val settings = koin.get<SettingsRepository>()
        val rates = koin.get<RatesRepository>()
        val sources = koin.get<SourcesRepository>()
        lateinit var controller: UIViewController
        controller = ComposeUIViewController {
            // Rates are only fetched while the app is on screen, and alarms only checked then.
            LifecycleResumeEffect(Unit) {
                // The list of sources first: without it there is nothing to poll.
                sources.setUpdating(true)
                rates.setPolling(true)
                onPauseOrDispose {
                    sources.setUpdating(false)
                    rates.setPolling(false)
                }
            }
            // The status bar and the keyboard follow the user's theme too.
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            SideEffect { controller.overrideUserInterfaceStyle = themeMode.interfaceStyle }

            // Nothing until the settings are there, or the default theme would show first.
            var isLoaded by remember { mutableStateOf(settings.isLoaded) }
            LaunchedEffect(Unit) {
                settings.awaitLoaded()
                isLoaded = true
            }
            val notificationTapped by IosNotifications.tapped.collectAsStateWithLifecycle()
            if (isLoaded) {
                RatesApp(
                    appInfo = koin.get(),
                    settings = settings,
                    onAlarmAdded = IosNotifications::request,
                    onTurnOnNotifications = IosNotifications::turnOn,
                    requestedRoute = if (notificationTapped) Alarms else null,
                    onRouteOpened = IosNotifications::onTapHandled,
                )
            }
        }
        return controller
    }
}

private val ThemeMode.interfaceStyle: UIUserInterfaceStyle
    get() = when (this) {
        ThemeMode.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
        ThemeMode.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
        ThemeMode.SYSTEM -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
    }
