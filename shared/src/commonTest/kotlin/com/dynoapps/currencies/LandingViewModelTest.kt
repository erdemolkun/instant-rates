package com.dynoapps.currencies

import androidx.lifecycle.viewModelScope
import com.dynoapps.currencies.TestData.FakeIntervals
import com.dynoapps.currencies.TestData.FakeRatesRepository
import com.dynoapps.currencies.TestData.FakeSourcesRepository
import com.dynoapps.currencies.TestData.avgUsd
import com.dynoapps.currencies.TestData.buySellUsd
import com.dynoapps.currencies.TestData.event
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.model.rates.ValueType
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class LandingViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    private val viewModels = mutableListOf<LandingViewModel>()

    @AfterTest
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
    fun showsACardPerEnabledSourceAndValueTypeEmptyUntilRatesArrive() = runTest(dispatcher) {
        val cards = viewModel().usdCards()

        assertEquals(listOf("Altın.in", "Yapı Kredi Buy", "Yapı Kredi Sell"), cards.map { it.title })
        assertEquals(listOf(ValueType.AVG, ValueType.BUY, ValueType.SELL), cards.map { it.valueType })
        assertEquals(listOf("", "", ""), cards.map { it.value })
    }

    @Test
    fun savedRates_areShownAndMarked_untilTheirSourceAnswers() = runTest(dispatcher) {
        rates.savedRates.value = mapOf(
            TestSources.ALTININ.name to listOf(avgUsd(40f)),
            TestSources.YAPIKREDI.name to listOf(buySellUsd(buy = 39f, sell = 39.5f)),
        )
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(listOf("40.0" to true, "39.0" to true, "39.5" to true), viewModel.usdCards().map { it.value to it.isSaved })

        rates.latestRates.value = mapOf(TestSources.ALTININ to event(TestSources.ALTININ, avgUsd(41f)))
        advanceUntilIdle()
        assertEquals(listOf("41.0" to false, "39.0" to true, "39.5" to true), viewModel.usdCards().map { it.value to it.isSaved })
    }

    @Test
    fun fillsTheCardsFromTheLatestRates() = runTest(dispatcher) {
        val viewModel = viewModel()

        rates.latestRates.value = mapOf(
            TestSources.ALTININ to event(TestSources.ALTININ, avgUsd(41.5f)),
            TestSources.YAPIKREDI to event(TestSources.YAPIKREDI, buySellUsd(buy = 41.2f, sell = 41.3f)),
        )
        advanceUntilIdle()

        assertEquals(listOf("41.5", "41.2", "41.3"), viewModel.usdCards().map { it.value })
    }

    @Test
    fun disablingASourceRemovesItsCardsAndRateRowsWithoutASourceAreEmpty() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.setEnabledSources(setOf(TestSources.ALTININ))
        advanceUntilIdle()

        assertEquals(listOf("Altın.in"), viewModel.usdCards().map { it.title })
        // Only Yapı Kredi provides gram gold.
        assertEquals(emptyList<Any>(), viewModel.uiState.value.rows.single { it.rateType == RateType.ONS_TRY }.cards)
    }

    @Test
    fun showsAndChangesThePollingInterval() = runTest(dispatcher) {
        val viewModel = viewModel()
        assertEquals("10 secs", viewModel.uiState.value.intervalSelection)

        viewModel.selectInterval(0)
        advanceUntilIdle()

        assertEquals("5 secs", viewModel.uiState.value.intervalSelection)
        assertEquals(0, viewModel.uiState.value.selectedIntervalIndex)
    }

    @Test
    fun saysWhetherTheSourcesAreLoadingCantBeLoadedOrAreThere() = runTest(dispatcher) {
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
