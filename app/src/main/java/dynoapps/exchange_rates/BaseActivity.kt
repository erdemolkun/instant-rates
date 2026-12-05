package dynoapps.exchange_rates

import android.os.Bundle
import androidx.activity.ComponentActivity
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.settings.ThemeMode
import dynoapps.exchange_rates.ui.compose.applyRatesWindowTheme
import dynoapps.exchange_rates.ui.compose.isDark
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/**
 * Base for the app's screens, which are Hilt entry points. Content is drawn edge-to-edge, with
 * system bars and window background matching the user's theme choice; each screen's Compose
 * `Scaffold` keeps it clear of the bars.
 */
abstract class BaseActivity : ComponentActivity() {

    @Inject lateinit var settings: SettingsRepository

    /** Asks for the notification permission alarms need; see [NotificationPermission]. */
    val notificationPermission = NotificationPermission(this)

    /**
     * Whether Android draws a translucent scrim behind 3-button navigation. Screens with their own
     * bottom bar turn it off, so the bar's colour reaches the bottom edge.
     */
    open val navigationBarContrast: Boolean = true

    /** The user's theme choice, for this screen's content and dialogs. */
    val themeMode: StateFlow<ThemeMode>
        get() = settings.themeMode

    override fun onCreate(savedInstanceState: Bundle?) {
        // Hilt injects during super.onCreate.
        super.onCreate(savedInstanceState)
        applyRatesWindowTheme(themeMode.value.isDark(resources), navigationBarContrast)
    }
}
