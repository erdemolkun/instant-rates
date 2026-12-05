package dynoapps.exchange_rates.ui.compose

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.core.graphics.drawable.toDrawable
import dynoapps.exchange_rates.settings.ThemeMode
import kotlinx.coroutines.flow.StateFlow


/**
 * Sets [content] in [RatesTheme] and keeps the system bars and window background in step with the
 * user's [themeMode], also when it changes while the screen is open.
 */
fun ComponentActivity.setRatesContent(
    themeMode: StateFlow<ThemeMode>,
    navigationBarContrast: Boolean = true,
    content: @Composable () -> Unit,
) {
    setContent {
        val dark = themeMode.collectIsDark()
        // The root recomposes only when the theme changes, so this runs once per change.
        SideEffect { applyRatesWindowTheme(dark, navigationBarContrast) }
        RatesTheme(darkTheme = dark, content = content)
    }
}

/**
 * Draws edge-to-edge with system bar icons that suit a [dark] or light app, and paints the window
 * background to match, so no light window shows behind a dark screen. With [navigationBarContrast],
 * Android keeps a translucent scrim behind 3-button navigation; screens with a bottom bar turn it
 * off.
 */
fun ComponentActivity.applyRatesWindowTheme(dark: Boolean, navigationBarContrast: Boolean = true) {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
        navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
    )
    // enableEdgeToEdge turns the scrim on, so this goes after it.
    window.isNavigationBarContrastEnforced = navigationBarContrast
    window.setBackgroundDrawable((if (dark) Color.rgb(0x12, 0x12, 0x12) else Color.WHITE).toDrawable())
}
