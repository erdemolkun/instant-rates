package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.TestData.avgUsd
import dynoapps.exchange_rates.TestData.buySellUsd
import dynoapps.exchange_rates.TestData.event
import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.alarm.AlarmTestData.FakeAlarmsRepository
import dynoapps.exchange_rates.alarm.AlarmTestData.alarm
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmCheckerTest {

    private val triggered = mutableListOf<TriggeredAlarm>()

    private fun checker(repository: AlarmsRepository) =
        AlarmChecker(repository, CoroutineScope(UnconfinedTestDispatcher())) { triggered += it }

    @Test
    fun `fires when the rate crosses above the alarm value, and deletes the alarm`() {
        val repository = FakeAlarmsRepository(listOf(alarm(1, TestSources.ALTININ, RateType.USD, 41f, isAbove = true)))
        val checker = checker(repository)

        checker.check(event(TestSources.ALTININ, avgUsd(40.9f)))
        checker.check(event(TestSources.ALTININ, avgUsd(41.1f)))

        assertEquals(listOf(1L), triggered.map { it.alarm.id })
        assertTrue(triggered.single().crossedAbove)
        assertEquals(emptyList<Alarm>(), repository.alarms.value)
    }

    @Test
    fun `fires when the rate crosses below the alarm value`() {
        val checker = checker(FakeAlarmsRepository(listOf(alarm(1, TestSources.ALTININ, RateType.USD, 41f, isAbove = false))))

        checker.check(event(TestSources.ALTININ, avgUsd(41.2f)))
        checker.check(event(TestSources.ALTININ, avgUsd(40.8f)))

        assertEquals(false, triggered.single().crossedAbove)
    }

    @Test
    fun `needs a previous fetch from the same source to detect a crossing`() {
        val checker = checker(FakeAlarmsRepository(listOf(alarm(1, TestSources.ALTININ, RateType.USD, 41f, isAbove = true))))

        // Already above on the first fetch: no crossing seen.
        checker.check(event(TestSources.ALTININ, avgUsd(42f)))
        // A fetch from another source isn't a previous value for Altın.in.
        checker.check(event(TestSources.YAPIKREDI, buySellUsd(40f, 40.1f)))
        checker.check(event(TestSources.ALTININ, avgUsd(43f)))

        assertEquals(emptyList<TriggeredAlarm>(), triggered)
    }

    @Test
    fun `ignores disabled alarms and fires nothing while alarms are switched off`() {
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
    fun `compares buy or sell as the alarm asks, sell by default`() {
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
