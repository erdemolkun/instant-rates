package dynoapps.exchange_rates.alarm

import androidx.lifecycle.viewModelScope
import dynoapps.exchange_rates.TestData.FakeAlarmsRepository
import dynoapps.exchange_rates.TestData.alarm
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.model.rates.RateType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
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

    private val viewModels = mutableListOf<AlarmsViewModel>()

    @After
    fun tearDown() {
        // Like a cleared view model: otherwise a state update could resume on Dispatchers.Main after
        // resetMain and fail whichever test runs next.
        viewModels.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
    }

    /** No sources: alarms are shown without a source name or colour. */
    private object NoSources : SourcesRepository {
        override val sources = MutableStateFlow(emptyList<CurrencySource>())
        override fun setEnabled(types: Set<SourceType>) = Unit
    }

    private fun TestScope.viewModel(repository: AlarmsRepository): AlarmsViewModel {
        val viewModel = AlarmsViewModel(
            repository,
            NoSources,
            CoroutineScope(UnconfinedTestDispatcher(testScheduler)),
            formatter = { value, _ -> value.toString() },
            notificationAccess = { true },
        ).also { viewModels += it }
        // A screen collecting the state keeps it updated.
        viewModel.uiState.launchIn(backgroundScope)
        return viewModel
    }

    @Test
    fun `shows the stored alarms sorted by source, rate and value`() = runTest(dispatcher) {
        val repository = FakeAlarmsRepository(
            listOf(alarm(1, SourceType.BIGPARA, RateType.USD, 2f, isAbove = true), alarm(2, SourceType.ALTININ, RateType.EUR, 9f, isAbove = true), alarm(3, SourceType.ALTININ, RateType.EUR, 4f, isAbove = true))
        )

        val state = viewModel(repository).uiState.value

        assertEquals(listOf(3L, 2L, 1L), state.items.map { it.id })
    }

    @Test
    fun `a newly stored alarm appears without the screen being told`() = runTest(dispatcher) {
        val repository = FakeAlarmsRepository(emptyList())
        val viewModel = viewModel(repository)

        repository.add(alarm(0, SourceType.ALTININ, RateType.USD, 40f, isAbove = true))
        advanceUntilIdle()

        assertEquals(listOf(100L), viewModel.uiState.value.items.map { it.id })
    }

    @Test
    fun `toggling and deleting go through the repository`() = runTest(dispatcher) {
        val repository = FakeAlarmsRepository(listOf(alarm(1, SourceType.ALTININ, RateType.USD, 40f, isAbove = true), alarm(2, SourceType.ALTININ, RateType.EUR, 50f, isAbove = true)))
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

}
