package com.dynoapps.currencies.alarm

import com.dynoapps.currencies.TestData
import com.dynoapps.currencies.TestData.FakeAlarmsRepository
import com.dynoapps.currencies.TestData.FakeSourcesRepository
import com.dynoapps.currencies.TestSources
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.model.rates.ValueType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

class AddAlarmViewModelTest {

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
}
