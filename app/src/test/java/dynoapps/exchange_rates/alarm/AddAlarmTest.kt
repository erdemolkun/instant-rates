package dynoapps.exchange_rates.alarm

import androidx.compose.runtime.saveable.SaverScope
import dynoapps.exchange_rates.TestData
import dynoapps.exchange_rates.TestData.FakeSourcesRepository
import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.alarm.AlarmTestData.FakeAlarmsRepository
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AddAlarmTest {

    private val repository = FakeAlarmsRepository(emptyList())
    private val viewModel = AddAlarmViewModel(
        FakeSourcesRepository(listOf(TestData.altinIn, TestData.yapiKredi.copy(isEnabled = false))),
        repository,
        CoroutineScope(Dispatchers.Unconfined),
    )

    @Test
    fun offersOnlyEnabledSources() {
        assertEquals(listOf(TestSources.ALTININ), viewModel.enabledSources().map { it.type })
    }

    @Test
    fun add_savesTheAlarm() {
        viewModel.add(42f, isAbove = true, source = TestSources.ALTININ, rateType = RateType.USD, valueType = ValueType.AVG)

        val saved = repository.alarms.value.single()
        assertEquals(42f, saved.value)
        assertEquals(true, saved.isAbove)
        assertEquals(TestSources.ALTININ, saved.source)
        assertEquals(RateType.USD, saved.rateType)
        assertEquals(ValueType.AVG, saved.valueType)
    }

    private fun AddAlarmRequest?.saveAndRestore(): AddAlarmRequest? {
        val scope = SaverScope { true }
        val saved = with(AddAlarmRequest.Saver) { scope.save(this@saveAndRestore) } ?: return null
        return AddAlarmRequest.Saver.restore(saved)
    }

    @Test
    fun openDialog_survivesProcessDeath() {
        val request = AddAlarmRequest(TestSources.YAPIKREDI, RateType.EUR, ValueType.SELL, defaultValue = 55.25f)
        assertEquals(request, request.saveAndRestore())
        assertEquals(AddAlarmRequest(), AddAlarmRequest().saveAndRestore())
        assertNull((null as AddAlarmRequest?).saveAndRestore())
    }
}
