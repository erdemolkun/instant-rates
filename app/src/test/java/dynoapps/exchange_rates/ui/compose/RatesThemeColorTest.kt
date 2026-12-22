package dynoapps.exchange_rates.ui.compose

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import dynoapps.exchange_rates.data.SourceColor
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Colours follow the app's own theme setting, also when it differs from the device's. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36], qualifiers = "notnight")
class RatesThemeColorTest {

    private val day = Color(0xFFBD1B2D)
    private val night = Color(0xFFF19AA4)

    @Test
    fun aColour_changesWithTheAppsTheme_onALightDevice() {
        var dark by mutableStateOf(true)
        var shown = Color.Unspecified
        Robolectric.buildActivity(ComponentActivity::class.java).setup().get().setContent {
            RatesTheme(darkTheme = dark) { shown = RatesTheme.color(SourceColor(light = 0xFFBD1B2D.toInt(), dark = 0xFFF19AA4.toInt())) }
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(night, shown)

        dark = false
        Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(day, shown)
    }
}
