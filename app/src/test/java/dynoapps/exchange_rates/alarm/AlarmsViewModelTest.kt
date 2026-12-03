package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourcesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** In-memory [AlarmsRepository]: writes change [alarms] as the database would. */
    private class FakeAlarmsRepository(initial: List<Alarm>) : AlarmsRepository {
        override val alarms = MutableStateFlow(initial)
        override val alarmsEnabled = MutableStateFlow(true)
        private var nextId = 100L

        override suspend fun add(alarm: Alarm): Alarm {
            alarm.id = nextId++
            alarms.value = alarms.value + alarm
            return alarm
        }

        override suspend fun delete(id: Long) {
            alarms.value = alarms.value.filterNot { it.id == id }
        }

        override suspend fun setEnabled(id: Long, enabled: Boolean) {
            alarms.value = alarms.value.map { alarm ->
                if (alarm.id == id) copyOf(alarm).also { it.isEnabled = enabled } else alarm
            }
        }

        override fun setAlarmsEnabled(enabled: Boolean) {
            alarmsEnabled.value = enabled
        }

        override fun hasAnyActive(): Boolean = alarms.value.any { it.isEnabled }
    }

    /** No sources: alarms are shown without a source name or colour. */
    private object NoSources : SourcesRepository {
        override val sources = MutableStateFlow(emptyList<CurrencySource>())
        override fun setEnabled(types: Set<Int>) = Unit
    }

    private fun alarm(id: Long, sourceType: Int, rateType: Int, value: Float) = Alarm().apply {
        this.id = id
        this.sourceType = sourceType
        this.rateType = rateType
        this.value = value
    }

    private fun TestScope.viewModel(repository: AlarmsRepository): AlarmsViewModel {
        val viewModel = AlarmsViewModel(
            repository,
            NoSources,
            CoroutineScope(UnconfinedTestDispatcher(testScheduler)),
            formatValue = { value, _ -> value.toString() },
        )
        // A screen collecting the state keeps it updated.
        viewModel.uiState.launchIn(backgroundScope)
        return viewModel
    }

    @Test
    fun `shows the stored alarms sorted by source, rate and value`() = runTest(dispatcher) {
        val repository = FakeAlarmsRepository(
            listOf(alarm(1, sourceType = 3, rateType = 1, value = 2f), alarm(2, sourceType = 1, rateType = 2, value = 9f), alarm(3, sourceType = 1, rateType = 2, value = 4f))
        )

        val state = viewModel(repository).uiState.value

        assertEquals(listOf(3L, 2L, 1L), state.items.map { it.id })
    }

    @Test
    fun `a newly stored alarm appears without the screen being told`() = runTest(dispatcher) {
        val repository = FakeAlarmsRepository(emptyList())
        val viewModel = viewModel(repository)

        repository.add(alarm(0, sourceType = 1, rateType = 1, value = 40f))
        advanceUntilIdle()

        assertEquals(listOf(100L), viewModel.uiState.value.items.map { it.id })
    }

    @Test
    fun `toggling and deleting go through the repository`() = runTest(dispatcher) {
        val repository = FakeAlarmsRepository(listOf(alarm(1, 1, 1, 40f), alarm(2, 1, 2, 50f)))
        val viewModel = viewModel(repository)

        viewModel.setAlarmEnabled(1, false)
        viewModel.deleteAlarm(2)
        advanceUntilIdle()

        val items = viewModel.uiState.first { it.items.size == 1 }.items
        assertEquals(1L, items.single().id)
        assertFalse(items.single().isEnabled)
    }

    @Test
    fun `the master switch is stored and shown`() = runTest(dispatcher) {
        val repository = FakeAlarmsRepository(emptyList())
        val viewModel = viewModel(repository)

        viewModel.setAlarmsEnabled(false)
        advanceUntilIdle()

        assertFalse(repository.alarmsEnabled.value)
        assertFalse(viewModel.uiState.value.alarmsEnabled)
    }

    private companion object {
        fun copyOf(alarm: Alarm) = Alarm().apply {
            id = alarm.id
            value = alarm.value
            isAbove = alarm.isAbove
            isEnabled = alarm.isEnabled
            rateType = alarm.rateType
            sourceType = alarm.sourceType
            value_type = alarm.value_type
        }
    }
}
