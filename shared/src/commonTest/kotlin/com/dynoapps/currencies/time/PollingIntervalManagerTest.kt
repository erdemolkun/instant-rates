package com.dynoapps.currencies.time

import com.dynoapps.currencies.TestData.FakeSettingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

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
}
