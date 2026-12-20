package dynoapps.exchange_rates

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import dagger.hilt.android.AndroidEntryPoint
import dynoapps.exchange_rates.navigation.Alarms
import dynoapps.exchange_rates.navigation.AppNavigation
import dynoapps.exchange_rates.navigation.Landing
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.compose.applyRatesWindowTheme
import dynoapps.exchange_rates.ui.compose.collectIsDark
import dynoapps.exchange_rates.ui.compose.isDark
import javax.inject.Inject

/**
 * The app's only activity. Its screens are Navigation 3 destinations (see [AppNavigation]), drawn
 * edge-to-edge, with system bars and window background matching the user's theme choice.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settings: SettingsRepository

    /** Asks for the notification permission alarms need, once the user saves an alarm. */
    private val notificationPermission = NotificationPermission(this)

    /** A screen an intent asked for, such as the alarms from an alarm notification. */
    private var requestedRoute by mutableStateOf<NavKey?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Hilt injects during super.onCreate.
        super.onCreate(savedInstanceState)
        applyRatesWindowTheme(settings.themeMode.value.isDark(resources))
        holdFirstFrameUntilSettingsLoad()
        // After a recreation the restored back stack already includes what the intent asked for.
        if (savedInstanceState == null) requestedRoute = routeFor(intent)
        setContent {
            val dark = settings.themeMode.collectIsDark()
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            val ratesServerUrl by settings.ratesServerUrl.collectAsStateWithLifecycle()
            val backStack = rememberNavBackStack(Landing)
            LaunchedEffect(requestedRoute) {
                val route = requestedRoute ?: return@LaunchedEffect
                // On top of the current screen, so back returns to it.
                if (backStack.lastOrNull() != route) backStack.add(route)
                requestedRoute = null
            }
            // The landing screen's bottom bar reaches the bottom edge; on the other screens
            // Android keeps a scrim behind 3-button navigation.
            val navigationBarContrast = backStack.lastOrNull() != Landing
            SideEffect { applyRatesWindowTheme(dark, navigationBarContrast) }
            RatesTheme(darkTheme = dark) {
                AppNavigation(
                    backStack = backStack,
                    themeMode = themeMode,
                    onThemeSelected = settings::setThemeMode,
                    ratesServerUrl = ratesServerUrl,
                    onRatesServerUrlChanged = settings::setRatesServerUrl,
                    onAlarmAdded = notificationPermission::request,
                )
                NotificationPermissionPrompt(notificationPermission)
            }
        }
    }

    // The activity is singleTask, so a notification tap while it exists arrives here.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        routeFor(intent)?.let { requestedRoute = it }
    }

    /**
     * Settings load in the background from app start, usually long before the first frame. If they
     * haven't yet, the system splash screen stays until they have, so the app never shows the
     * default theme or sources first. Nothing blocks the main thread.
     */
    private fun holdFirstFrameUntilSettingsLoad() {
        if (settings.isLoaded) return
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (!settings.isLoaded) return false
                    content.viewTreeObserver.removeOnPreDrawListener(this)
                    return true
                }
            },
        )
    }

    companion object {
        /** Opens the alarms screen, as an alarm notification does. */
        const val ACTION_OPEN_ALARMS = "dynoapps.exchange_rates.action.OPEN_ALARMS"

        /** The screen [intent] asks for, or null for the app's start screen. */
        fun routeFor(intent: Intent?): NavKey? = when (intent?.action) {
            ACTION_OPEN_ALARMS -> Alarms
            else -> null
        }
    }
}
