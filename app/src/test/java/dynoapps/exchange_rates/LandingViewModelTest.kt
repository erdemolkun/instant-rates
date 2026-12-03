package dynoapps.exchange_rates

import dynoapps.exchange_rates.TestData.FakeSourcesRepository
import dynoapps.exchange_rates.TestData.avgUsd
import dynoapps.exchange_rates.TestData.buySellUsd
import dynoapps.exchange_rates.TestData.event
import dynoapps.exchange_rates.data.CurrencyType
import dynoapps.exchange_rates.data.PollingMode
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.interfaces.ValueType
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.time.PollingIntervals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LandingViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeRatesRepository : RatesRepository {
        override val latestRates = MutableStateFlow<Map<Int, RatesEvent<*>>>(emptyMap())
        override val rateEvents = MutableSharedFlow<RatesEvent<*>>()
        override val pollingMode = MutableStateFlow(PollingMode.Foreground)
        override fun setPollingMode(mode: PollingMode) {
            pollingMode.value = mode
        }
        override fun refresh() = Unit
    }

    private class FakeIntervals : PollingIntervals {
        override val options = listOf("5 secs", "10 secs")
        override val selectedIndex = MutableStateFlow(1)
        override val selection = MutableStateFlow("10 secs")
        override val intervalUpdates = MutableSharedFlow<Boolean>()
        override fun select(index: Int) {
            selectedIndex.value = index
            selection.value = options[index]
        }
        override fun getPollingInterval() = 10_000L
    }

    private val rates = FakeRatesRepository()
    private val sources = FakeSourcesRepository(listOf(TestData.altinIn, TestData.truncgil))
    private val intervals = FakeIntervals()

    private fun TestScope.viewModel(): LandingViewModel {
        val viewModel = LandingViewModel(rates, sources, intervals, "Sell", "Buy", formatValue = { value, _ -> "$value" })
        // A screen collecting the state keeps it updated.
        viewModel.uiState.launchIn(backgroundScope)
        return viewModel
    }

    private fun LandingViewModel.usdCards() = uiState.value.rows.single { it.rateType == IRate.USD }.cards

    @Test
    fun `shows a card per enabled source and value type, empty until rates arrive`() = runTest(dispatcher) {
        val cards = viewModel().usdCards()

        assertEquals(listOf("Altın.in", "Truncgil Buy", "Truncgil Sell"), cards.map { it.title })
        assertEquals(listOf(ValueType.AVG, ValueType.BUY, ValueType.SELL), cards.map { it.valueType })
        assertEquals(listOf("", "", ""), cards.map { it.value })
    }

    @Test
    fun `fills the cards from the latest rates`() = runTest(dispatcher) {
        val viewModel = viewModel()

        rates.latestRates.value = mapOf(
            CurrencyType.ALTININ to event(CurrencyType.ALTININ, avgUsd(41.5f)),
            CurrencyType.TRUNCGIL to event(CurrencyType.TRUNCGIL, buySellUsd(buy = 41.2f, sell = 41.3f)),
        )
        advanceUntilIdle()

        assertEquals(listOf("41.5", "41.2", "41.3"), viewModel.usdCards().map { it.value })
    }

    @Test
    fun `disabling a source removes its cards, and rate rows without a source are empty`() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.setEnabledSources(setOf(CurrencyType.ALTININ))
        advanceUntilIdle()

        assertEquals(listOf("Altın.in"), viewModel.usdCards().map { it.title })
        // Only Truncgil provides gram gold.
        assertEquals(emptyList<Any>(), viewModel.uiState.value.rows.single { it.rateType == IRate.ONS_TRY }.cards)
    }

    @Test
    fun `shows and changes the polling interval`() = runTest(dispatcher) {
        val viewModel = viewModel()
        assertEquals("10 secs", viewModel.uiState.value.intervalSelection)

        viewModel.selectInterval(0)
        advanceUntilIdle()

        assertEquals("5 secs", viewModel.uiState.value.intervalSelection)
        assertEquals(0, viewModel.uiState.value.selectedIntervalIndex)
    }
}
