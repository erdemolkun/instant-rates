package dynoapps.exchange_rates.ui.compose

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import dynoapps.exchange_rates.data.SourceColor

private val LocalDarkTheme = staticCompositionLocalOf { false }

/**
 * Stronger touch feedback for the dark theme. Material's 10% of white is barely visible on the
 * near-black bars and background. Material offers no other way to set how strong a press looks.
 */
@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
private val DarkRipple = RippleConfiguration(
    rippleAlpha = RippleAlpha(pressedAlpha = 0.24f, focusedAlpha = 0.24f, draggedAlpha = 0.24f, hoveredAlpha = 0.12f),
)

/**
 * Material 3 Expressive theme for the Compose UI, dark or light as [darkTheme] says (the device
 * setting by default, as in previews), in the app's own colours.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatesTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalRippleConfiguration provides if (darkTheme) DarkRipple else RippleConfiguration(),
    ) {
        MaterialExpressiveTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
    }
}

/** Access to the sources' colours in this theme, next to [MaterialExpressiveTheme]'s own. */
object RatesTheme {
    /** Picks a source's colour for this theme; a new function whenever the theme changes. */
    val sourceColors: (SourceColor) -> Color
        @Composable
        get() {
            val dark = LocalDarkTheme.current
            return remember(dark) { { color -> Color(if (dark) color.dark else color.light) } }
        }

    /** [color] as this theme shows it. */
    @Composable
    @ReadOnlyComposable
    fun color(color: SourceColor): Color = Color(if (LocalDarkTheme.current) color.dark else color.light)
}

/** This style with digits of equal width, so a value doesn't shift sideways when it changes. */
val TextStyle.tabularNumbers: TextStyle
    get() = copy(fontFeatureSettings = "tnum")
