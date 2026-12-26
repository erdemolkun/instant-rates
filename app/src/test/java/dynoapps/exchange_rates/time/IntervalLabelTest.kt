package dynoapps.exchange_rates.time

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import dynoapps.exchange_rates.TestData.FakeSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The interval picker's labels, with the app's own texts. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class IntervalLabelTest {

    @Test
    fun options_areInSecondsAndWholeMinutes() {
        val intervals = PollingIntervalManager(
            FakeSettingsRepository(),
            CoroutineScope(Dispatchers.Unconfined),
            label = { it.intervalLabel(ApplicationProvider.getApplicationContext<Application>().resources) },
        )
        assertEquals(LABELS, intervals.options)
    }

    private companion object {
        val LABELS = listOf("3 secs", "5 secs", "10 secs", "15 secs", "20 secs", "30 secs", "1 min")
    }
}
