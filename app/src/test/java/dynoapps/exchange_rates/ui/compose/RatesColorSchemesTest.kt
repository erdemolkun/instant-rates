package dynoapps.exchange_rates.ui.compose

import android.app.Application
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import dynoapps.exchange_rates.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Text and icons are readable in both themes, and nothing is left in Material's own colours. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class RatesColorSchemesTest {

    @Test
    fun lightTheme_isReadable() = assertReadable(LightColors)

    @Test
    fun darkTheme_isReadable() = assertReadable(DarkColors)

    @Test
    fun everyRole_isTheAppsOwn() {
        assertNoneLeftOut(LightColors, lightColorScheme())
        assertNoneLeftOut(DarkColors, darkColorScheme())
    }

    @Test
    @Config(qualifiers = "notnight")
    fun lightWindowBackground_matchesTheTheme() = assertEquals(LightColors.background, windowBackground())

    @Test
    @Config(qualifiers = "night")
    fun darkWindowBackground_matchesTheTheme() = assertEquals(DarkColors.background, windowBackground())

    private fun windowBackground() =
        Color(ApplicationProvider.getApplicationContext<Application>().getColor(R.color.window_background))

    private fun assertReadable(scheme: ColorScheme) = with(scheme) {
        val surfaces = mapOf(
            "surface" to surface,
            "surfaceContainerLowest" to surfaceContainerLowest,
            "surfaceContainerLow" to surfaceContainerLow,
            "surfaceContainer" to surfaceContainer,
            "surfaceContainerHigh" to surfaceContainerHigh,
            "surfaceContainerHighest" to surfaceContainerHighest,
        )
        val onSurfaces = mapOf(
            "onSurface" to onSurface,
            "onSurfaceVariant" to onSurfaceVariant,
            "primary" to primary,
            "secondary" to secondary,
            "tertiary" to tertiary,
            "error" to error,
        )
        for ((surfaceName, surface) in surfaces) {
            for ((name, color) in onSurfaces) assertContrast("$name on $surfaceName", color, surface)
        }
        assertContrast("onBackground", onBackground, background)
        assertContrast("onPrimary", onPrimary, primary)
        assertContrast("onPrimaryContainer", onPrimaryContainer, primaryContainer)
        assertContrast("onSecondary", onSecondary, secondary)
        assertContrast("onSecondaryContainer", onSecondaryContainer, secondaryContainer)
        assertContrast("onTertiary", onTertiary, tertiary)
        assertContrast("onTertiaryContainer", onTertiaryContainer, tertiaryContainer)
        assertContrast("onError", onError, error)
        assertContrast("onErrorContainer", onErrorContainer, errorContainer)
        assertContrast("inverseOnSurface", inverseOnSurface, inverseSurface)
        assertContrast("inversePrimary", inversePrimary, inverseSurface)
    }

    /** WCAG AA for normal text. */
    private fun assertContrast(pair: String, a: Color, b: Color) {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        val contrast = (light + 0.05f) / (dark + 0.05f)
        assertTrue("$pair has a contrast of $contrast", contrast >= 4.5f)
    }

    /** Colours are longs to Java, so the roles are the scheme's getters that return one. */
    private fun assertNoneLeftOut(scheme: ColorScheme, material: ColorScheme) {
        val roles = ColorScheme::class.java.methods.filter {
            it.name.startsWith("get") && it.returnType == Long::class.java && it.parameterCount == 0
        }
        assertTrue("Found only ${roles.size} roles", roles.size > 40)
        // Black and white have no hue to give away.
        val neutral = setOf(Color.White, Color.Black).map { it.value.toLong() }
        val leftOut = roles.filter { it.invoke(scheme) == it.invoke(material) && it.invoke(scheme) !in neutral }
        assertEquals(emptyList<String>(), leftOut.map { it.name })
    }
}
