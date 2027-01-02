package com.dynoapps.currencies.alarm

import com.dynoapps.currencies.TestData.FakeAlarmsRepository
import com.dynoapps.currencies.TestData.alarm
import com.dynoapps.currencies.TestData.avgUsd
import com.dynoapps.currencies.TestData.buySellUsd
import com.dynoapps.currencies.TestData.event
import com.dynoapps.currencies.TestSources
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.model.rates.ValueType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmCheckerTest {

    private val triggered = mutableListOf<TriggeredAlarm>()

    private fun checker(repository: AlarmsRepository) =
        AlarmChecker(repository, CoroutineScope(UnconfinedTestDispatcher())) { triggered += it }

    @Test
    fun firesWhenTheRateCrossesAboveTheAlarmValueAndDeletesTheAlarm() {
        val repository = FakeAlarmsRepository(listOf(alarm(1, TestSources.ALTININ, RateType.USD, 41f, isAbove = true)))
        val checker = checker(repository)

        checker.check(event(TestSources.ALTININ, avgUsd(40.9f)))
        checker.check(event(TestSources.ALTININ, avgUsd(41.1f)))

        assertEquals(listOf(1L), triggered.map { it.alarm.id })
        assertTrue(triggered.single().crossedAbove)
        assertEquals(emptyList<Alarm>(), repository.alarms.value)
    }

    @Test
    fun firesWhenTheRateCrossesBelowTheAlarmValue() {
        val checker = checker(FakeAlarmsRepository(listOf(alarm(1, TestSources.ALTININ, RateType.USD, 41f, isAbove = false))))

        checker.check(event(TestSources.ALTININ, avgUsd(41.2f)))
        checker.check(event(TestSources.ALTININ, avgUsd(40.8f)))

        assertEquals(false, triggered.single().crossedAbove)
    }

    @Test
    fun needsAPreviousFetchFromTheSameSourceToDetectACrossing() {
        val checker = checker(FakeAlarmsRepository(listOf(alarm(1, TestSources.ALTININ, RateType.USD, 41f, isAbove = true))))

        // Already above on the first fetch: no crossing seen.
        checker.check(event(TestSources.ALTININ, avgUsd(42f)))
        // A fetch from another source isn't a previous value for Altın.in.
        checker.check(event(TestSources.YAPIKREDI, buySellUsd(40f, 40.1f)))
        checker.check(event(TestSources.ALTININ, avgUsd(43f)))

        assertEquals(emptyList<TriggeredAlarm>(), triggered)
    }

    @Test
    fun ignoresDisabledAlarmsAndFiresNothingWhileAlarmsAreSwitchedOff() {
        val repository = FakeAlarmsRepository(
            listOf(
                alarm(1, TestSources.ALTININ, RateType.USD, 41f, isAbove = true, isEnabled = false),
                alarm(2, TestSources.ALTININ, RateType.USD, 41f, isAbove = true),
            )
        )
        repository.setAlarmsEnabled(false)
        val checker = checker(repository)

        checker.check(event(TestSources.ALTININ, avgUsd(40f)))
        checker.check(event(TestSources.ALTININ, avgUsd(42f)))

        assertEquals(emptyList<TriggeredAlarm>(), triggered)
    }

    @Test
    fun comparesBuyOrSellAsTheAlarmAsksSellByDefault() {
        val repository = FakeAlarmsRepository(
            listOf(
                alarm(1, TestSources.YAPIKREDI, RateType.USD, 41f, isAbove = true),
                alarm(2, TestSources.YAPIKREDI, RateType.USD, 41f, isAbove = true).copy(valueType = ValueType.BUY),
            )
        )
        val checker = checker(repository)

        checker.check(event(TestSources.YAPIKREDI, buySellUsd(buy = 40.5f, sell = 40.9f)))
        // Sell crosses 41, buy doesn't.
        checker.check(event(TestSources.YAPIKREDI, buySellUsd(buy = 40.8f, sell = 41.2f)))

        assertEquals(listOf(1L), triggered.map { it.alarm.id })
    }
}
