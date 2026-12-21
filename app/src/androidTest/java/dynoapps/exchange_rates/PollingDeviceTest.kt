package dynoapps.exchange_rates

import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dynoapps.exchange_rates.di.AppEntryPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The app polls only while it is on screen; nothing runs in the background. */
@RunWith(AndroidJUnit4::class)
class PollingDeviceTest {

    private val rates = AppEntryPoint.from(ApplicationProvider.getApplicationContext()).ratesRepository()

    @Test
    fun polling_runsWhileResumed_andStopsWhenTheAppIsLeft() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
            assertTrue("Polling while the app is on screen", waitFor(5_000) { rates.isPolling.value })

            InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("input keyevent KEYCODE_HOME").close()

            assertTrue("Polling stopped after leaving the app", waitFor(10_000) { !rates.isPolling.value })
            scenario.moveToState(Lifecycle.State.RESUMED)
            assertTrue("Polling again when the app is back", waitFor(5_000) { rates.isPolling.value })
        }
        assertFalse("No polling once the activity is gone", rates.isPolling.value)
    }

    private fun waitFor(timeoutMillis: Long, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(100)
        }
        return condition()
    }
}
