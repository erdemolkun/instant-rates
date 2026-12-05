package dynoapps.exchange_rates

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dynoapps.exchange_rates.alarm.Alarm
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.di.AppEntryPoint
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.service.RatePollingService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmsDeviceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    /** The repository's alarms follow the database without being told to reload. */
    @Test
    fun repositoryAlarms_followTheDatabase() = runBlocking {
        val repository = AppEntryPoint.from(ApplicationProvider.getApplicationContext()).alarmsRepository()
        val alarm = repository.add(testAlarm())
        try {
            withTimeout(5_000) { repository.alarms.first { alarms -> alarms.any { it.id == alarm.id } } }

            repository.setEnabled(alarm.id, false)
            withTimeout(5_000) {
                repository.alarms.first { alarms -> alarms.single { it.id == alarm.id }.isEnabled.not() }
            }
        } finally {
            repository.delete(alarm.id)
        }
        withTimeout(5_000) { repository.alarms.first { alarms -> alarms.none { it.id == alarm.id } } }
        Unit
    }

    /**
     * With an active alarm, leaving the app must start the foreground polling service. This is the
     * path Android 12+ restricts, so it is checked on a real device.
     */
    @Test
    fun leavingApp_withActiveAlarm_startsPollingService() {
        val repository = AppEntryPoint.from(ApplicationProvider.getApplicationContext()).alarmsRepository()
        val alarm = runBlocking {
            repository.add(testAlarm()).also { added ->
                // Leaving the app reads the repository's current list, so wait until it has the alarm.
                withTimeout(5_000) { repository.alarms.first { alarms -> alarms.any { it.id == added.id } } }
            }
        }

        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                assertEquals(Lifecycle.State.RESUMED, scenario.state)
                instrumentation.uiAutomation.executeShellCommand("input keyevent KEYCODE_HOME").close()

                assertTrue("RatePollingService did not start", waitFor(15_000) { isPollingServiceRunning() })
                Screenshots.take("background_notification")
            }
        } finally {
            context.stopService(Intent(context, RatePollingService::class.java))
            runBlocking { repository.delete(alarm.id) }
        }
    }

    /** An alarm that never fires: USD/TRY below 1 on Altın.in, a source enabled by default. */
    private fun testAlarm() = Alarm(value = 1f, isAbove = false, source = SourceType.ALTININ, rateType = RateType.USD)

    @Suppress("DEPRECATION") // Still returns the caller's own services.
    private fun isPollingServiceRunning(): Boolean {
        val manager = context.getSystemService(ActivityManager::class.java)
        return manager.getRunningServices(Int.MAX_VALUE)
            .any { it.service.className == RatePollingService::class.java.name }
    }

    private fun waitFor(timeoutMillis: Long, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(250)
        }
        return condition()
    }
}
