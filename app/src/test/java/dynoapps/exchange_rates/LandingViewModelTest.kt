package dynoapps.exchange_rates

import androidx.lifecycle.viewModelScope
import dynoapps.exchange_rates.TestData.FakeIntervals
import dynoapps.exchange_rates.TestData.FakeRatesRepository
import dynoapps.exchange_rates.TestData.FakeSourcesRepository
import dynoapps.exchange_rates.TestData.avgUsd
import dynoapps.exchange_rates.TestData.buySellUsd
import dynoapps.exchange_rates.TestData.event
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.time.PollingIntervals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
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

    private val viewModels = mutableListOf<LandingViewModel>()

    @After
    fun tearDown() {
        // Like a cleared view model: otherwise a state update could resume on Dispatchers.Main after
        // resetMain and fail whichever test runs next.
        viewModels.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
    }

    private val rates = FakeRatesRepository()
    private val sources = FakeSourcesRepository(listOf(TestData.altinIn, TestData.yapiKredi))
    private val intervals = FakeIntervals()

    private fun TestScope.viewModel(): LandingViewModel {
        val viewModel = LandingViewModel(rates, sources, intervals, ValueLabels("Sell", "Buy"), { value, _ -> "$value" })
            .also { viewModels += it }
        // A screen collecting the state keeps it updated.
        viewModel.uiState.launchIn(backgroundScope)
        return viewModel
    }

    private fun LandingViewModel.usdCards() = uiState.value.rows.single { it.rateType == RateType.USD }.cards

    @Test
    fun `shows a card per enabled source and value type, empty until rates arrive`() = runTest(dispatcher) {
        val cards = viewModel().usdCards()

        assertEquals(listOf("Altın.in", "Yapı Kredi Buy", "Yapı Kredi Sell"), cards.map { it.title })
        assertEquals(listOf(ValueType.AVG, ValueType.BUY, ValueType.SELL), cards.map { it.valueType })
        assertEquals(listOf("", "", ""), cards.map { it.value })
    }

    @Test
    fun `fills the cards from the latest rates`() = runTest(dispatcher) {
        val viewModel = viewModel()

        rates.latestRates.value = mapOf(
            TestSources.ALTININ to event(TestSources.ALTININ, avgUsd(41.5f)),
            TestSources.YAPIKREDI to event(TestSources.YAPIKREDI, buySellUsd(buy = 41.2f, sell = 41.3f)),
        )
        advanceUntilIdle()

        assertEquals(listOf("41.5", "41.2", "41.3"), viewModel.usdCards().map { it.value })
    }

    @Test
    fun `disabling a source removes its cards, and rate rows without a source are empty`() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.setEnabledSources(setOf(TestSources.ALTININ))
        advanceUntilIdle()

        assertEquals(listOf("Altın.in"), viewModel.usdCards().map { it.title })
        // Only Yapı Kredi provides gram gold.
        assertEquals(emptyList<Any>(), viewModel.uiState.value.rows.single { it.rateType == RateType.ONS_TRY }.cards)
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

    @Test
    fun `says whether the sources are loading, can't be loaded or are there`() = runTest(dispatcher) {
        val listed = sources.sources.value
        sources.sources.value = emptyList()
        val viewModel = viewModel()
        assertEquals(SourcesStatus.LOADING, viewModel.uiState.value.sourcesStatus)

        sources.loadFailed.value = true
        advanceUntilIdle()
        assertEquals(SourcesStatus.FAILED, viewModel.uiState.value.sourcesStatus)

        // A later failure doesn't hide the sources the app already has.
        sources.sources.value = listed
        advanceUntilIdle()
        assertEquals(SourcesStatus.READY, viewModel.uiState.value.sourcesStatus)
    }
}
