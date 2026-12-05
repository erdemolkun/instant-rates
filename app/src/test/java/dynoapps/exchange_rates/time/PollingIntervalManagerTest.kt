package dynoapps.exchange_rates.time

import dynoapps.exchange_rates.TestData.FakeSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test

class PollingIntervalManagerTest {

    private fun manager(savedMillis: Long? = null) =
        PollingIntervalManager(FakeSettingsRepository(pollingIntervalMillis = savedMillis), CoroutineScope(Dispatchers.Unconfined)) { it.toString() }

    @Test
    fun defaultsTo10Seconds_whenNothingIsSaved() {
        val intervals = manager()
        assertEquals(2, intervals.selectedIndex.value)
        assertEquals(10_000L, intervals.getPollingInterval())
    }

    @Test
    fun startsFromTheSavedInterval() {
        val intervals = manager(savedMillis = 5_000)
        assertEquals(1, intervals.selectedIndex.value)
        assertEquals(5_000L, intervals.getPollingInterval())
    }

    @Test
    fun unknownSavedInterval_fallsBackToTheDefault() {
        assertEquals(10_000L, manager(savedMillis = 7_000).getPollingInterval())
    }

    @Test
    fun select_savesTheChoice() {
        val settings = FakeSettingsRepository()
        val intervals = PollingIntervalManager(settings, CoroutineScope(Dispatchers.Unconfined)) { it.toString() }

        intervals.select(5)

        assertEquals(30_000L, settings.pollingIntervalMillis.value)
        assertEquals(5, intervals.selectedIndex.value)
        assertEquals(30_000L, intervals.getPollingInterval())
    }

    @Test
    fun alarmMode_pollsAtLeastEvery20Seconds_andRestoresTheChoiceAfter() {
        val intervals = manager(savedMillis = 3_000)

        intervals.setAlarmMode(true)
        assertEquals(20_000L, intervals.getPollingInterval())
        assertEquals(4, intervals.selectedIndex.value)

        intervals.setAlarmMode(false)
        assertEquals(3_000L, intervals.getPollingInterval())
        assertEquals(0, intervals.selectedIndex.value)
    }

    @Test
    fun alarmMode_keepsASlowerChoice() {
        val intervals = manager(savedMillis = 60_000)
        intervals.setAlarmMode(true)
        assertEquals(60_000L, intervals.getPollingInterval())
    }
}
