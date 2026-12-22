package dynoapps.exchange_rates

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dynoapps.exchange_rates.alarm.Alarm
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.di.AppEntryPoint
import dynoapps.exchange_rates.model.rates.RateType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmsDeviceTest {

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

    /** An alarm that never fires: USD/TRY below 1 on Altın.in, a source enabled by default. */
    private fun testAlarm() = Alarm(value = 1f, isAbove = false, source = SourceType(1, "ALTININ"), rateType = RateType.USD)
}
