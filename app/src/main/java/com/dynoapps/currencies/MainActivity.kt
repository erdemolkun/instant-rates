package com.dynoapps.currencies

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import com.dynoapps.currencies.navigation.Alarms
import com.dynoapps.currencies.settings.SettingsRepository
import com.dynoapps.currencies.ui.compose.applyRatesWindowTheme
import com.dynoapps.currencies.ui.compose.collectIsDark
import com.dynoapps.currencies.ui.compose.isDark
import org.koin.android.ext.android.inject

/**
 * The app's only activity. Its screens are [RatesApp]'s, drawn
 * edge-to-edge, with system bars and window background matching the user's theme choice.
 */
class MainActivity : ComponentActivity() {

    private val settings: SettingsRepository by inject()
    private val appInfo: AppInfo by inject()

    /** Asks for the notification permission alarms need, once the user saves an alarm. */
    private val notificationPermission = NotificationPermission(this)

    /** A screen an intent asked for, such as the alarms from an alarm notification. */
    private var requestedRoute by mutableStateOf<NavKey?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyRatesWindowTheme(settings.themeMode.value.isDark(resources))
        holdFirstFrameUntilSettingsLoad()
        // After a recreation the restored back stack already includes what the intent asked for.
        if (savedInstanceState == null) requestedRoute = routeFor(intent)
        setContent {
            val dark = settings.themeMode.collectIsDark()
            SideEffect { applyRatesWindowTheme(dark) }
            RatesApp(
                appInfo = appInfo,
                settings = settings,
                onAlarmAdded = notificationPermission::request,
                onTurnOnNotifications = notificationPermission::openSettings,
                requestedRoute = requestedRoute,
                onRouteOpened = { requestedRoute = null },
                overlay = { NotificationPermissionPrompt(notificationPermission) },
            )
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
        const val ACTION_OPEN_ALARMS = "com.dynoapps.currencies.action.OPEN_ALARMS"

        /** The screen [intent] asks for, or null for the app's start screen. */
        fun routeFor(intent: Intent?): NavKey? = when (intent?.action) {
            ACTION_OPEN_ALARMS -> Alarms
            else -> null
        }
    }
}
