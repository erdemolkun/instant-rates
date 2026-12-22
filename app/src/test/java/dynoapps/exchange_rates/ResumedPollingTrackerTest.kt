package dynoapps.exchange_rates

import android.app.Application
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.test.core.app.ApplicationProvider
import dynoapps.exchange_rates.TestData.FakeRatesRepository
import dynoapps.exchange_rates.data.RatesRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The app polls only while one of its activities is resumed; nothing runs in the background. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class ResumedPollingTrackerTest {

    /** Records every switch, so a brief stop would show. */
    private class Recording(private val fake: FakeRatesRepository = FakeRatesRepository()) : RatesRepository by fake {
        val switches = mutableListOf<Boolean>()
        override fun setPolling(polling: Boolean) {
            switches += polling
            fake.setPolling(polling)
        }
    }

    private val rates = Recording()
    private val sources = TestData.FakeSourcesRepository(emptyList())
    private val tracker = ResumedPollingTracker(rates, sources)
    private val app: Application = ApplicationProvider.getApplicationContext()

    @Before
    fun register() = app.registerActivityLifecycleCallbacks(tracker)

    @After
    fun unregister() = app.unregisterActivityLifecycleCallbacks(tracker)

    @Test
    fun polls_whileResumed_andStopsWhenPaused() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        assertEquals(listOf(true), rates.switches)

        activity.pause().stop()
        assertEquals(listOf(true, false), rates.switches)

        activity.start().resume()
        assertEquals(listOf(true, false, true), rates.switches)

        activity.pause().stop().destroy()
        assertEquals(listOf(true, false, true, false), rates.switches)
        // The list of sources is kept up to date at the same times.
        assertEquals(rates.switches, sources.updating)
    }

    @Test
    fun keepsPolling_throughAConfigurationChange() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup()

        activity.configurationChange(Configuration(app.resources.configuration).apply { orientation = Configuration.ORIENTATION_LANDSCAPE })

        // Recreating the activity resumes the new one without a stop in between.
        assertEquals(listOf(true, true), rates.switches)
    }
}
