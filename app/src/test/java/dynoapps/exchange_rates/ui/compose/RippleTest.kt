package dynoapps.exchange_rates.ui.compose

import android.app.Application
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.RippleDrawable
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dynoapps.exchange_rates.ui.resources.*
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The touch feedback of a bar button, as handed to Android's ripple when it's pressed. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class RippleTest {

    @Test
    fun aPress_isStrongerInTheDarkTheme() {
        assertEquals(0.24f, pressedAlpha(dark = true), 0.01f)
        assertEquals(0.10f, pressedAlpha(dark = false), 0.01f)
    }

    private fun pressedAlpha(dark: Boolean): Float {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent { RatesTheme(darkTheme = dark) { BarAction(Res.drawable.ic_sources, "Sources") {} } }
        shadowOf(Looper.getMainLooper()).idle()
        val now = SystemClock.uptimeMillis()
        val root = activity.window.decorView
        root.dispatchTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 24f, 24f, 0))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300))
        val ripple = root.descendants().firstNotNullOf { it.background as? RippleDrawable }
        // The ripple's colour has no public getter.
        val state = ripple.constantState!!
        val colors = state.javaClass.getDeclaredField("mColor").apply { isAccessible = true }.get(state) as ColorStateList
        return Color.alpha(colors.defaultColor) / 255f
    }

    private fun View.descendants(): Sequence<View> = sequence {
        yield(this@descendants)
        if (this@descendants is ViewGroup) for (i in 0 until childCount) yieldAll(getChildAt(i).descendants())
    }
}
