package dynoapps.exchange_rates.ui.compose

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable


/**
 * Draws edge-to-edge with system bar icons that suit a [dark] or light app, and paints the window
 * background to match, so no light window shows behind a dark screen. Android keeps a translucent
 * scrim behind 3-button navigation, as content scrolls behind it.
 */
fun ComponentActivity.applyRatesWindowTheme(dark: Boolean) {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
        navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
    )
    window.setBackgroundDrawable((if (dark) DarkColors else LightColors).background.toArgb().toDrawable())
}
