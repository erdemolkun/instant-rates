package dynoapps.exchange_rates

import androidx.lifecycle.viewModelScope
import dynoapps.exchange_rates.TestData.FakeIntervals
import dynoapps.exchange_rates.TestData.FakeRatesRepository
import dynoapps.exchange_rates.TestData.FakeSourcesRepository
import dynoapps.exchange_rates.TestData.avgUsd
import dynoapps.exchange_rates.TestData.buySellUsd
import dynoapps.exchange_rates.TestData.event
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.navigation.Chart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChartViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    /** Every view model a test made, so their coroutines end with the test. */
    private val viewModels = mutableListOf<ChartViewModel>()

    @After
    fun tearDown() {
        // Like a cleared view model. Vico runs a chart model update on Dispatchers.Default, and it
        // resumes on Dispatchers.Main when it ends even once cancelled, so wait for it while the test
        // dispatcher is still Main: otherwise it fails whichever runTest comes next.
        viewModels.forEach { it.viewModelScope.cancel() }
        runBlocking { withTimeout(5_000) { viewModels.forEach { it.viewModelScope.coroutineContext.job.join() } } }
        Dispatchers.resetMain()
    }

    private val rates = FakeRatesRepository()

    // Altın.in takes chart line 0; Yapı Kredi, a buy/sell source, lines 1 (sell) and 2 (buy).
    private val sources = FakeSourcesRepository(listOf(TestData.altinIn, TestData.yapiKredi.copy(chartIndex = 1)))

    private fun viewModel(rateType: RateType = RateType.USD) =
        ChartViewModel(rates, sources, FakeIntervals(), ValueLabels(sell = "Sell", buy = "Buy"), Chart(rateType))
            .also { viewModels += it }

    private fun ChartViewModel.values() = chartState.value.series.associate { it.line.name to it.points.map { p -> p.value } }

    @Test
    fun linesPerSource_sellAndBuyForBuySellSources() {
        assertEquals(listOf("Altın.in", "Yapı Kredi Sell", "Yapı Kredi Buy"), viewModel().chartState.value.series.map { it.line.name })
    }

    @Test
    fun onlySellLinesAreDashed() {
        assertEquals(listOf("Yapı Kredi Sell"), viewModel().chartState.value.series.filter { it.line.dashed }.map { it.line.name })
    }

    @Test
    fun plotsTheCachedRates_thenEveryNewOne() {
        val now = System.currentTimeMillis()
        rates.latestRates.value = mapOf(TestSources.ALTININ to event(TestSources.ALTININ, avgUsd(41f), time = now))
        val viewModel = viewModel()
        assertEquals(listOf(41f), viewModel.values().getValue("Altın.in"))

        rates.rateEvents.tryEmit(event(TestSources.YAPIKREDI, buySellUsd(buy = 40.5f, sell = 40.7f), time = now + 2_000))
        rates.rateEvents.tryEmit(event(TestSources.ALTININ, avgUsd(41.2f), time = now + 4_000))

        val values = viewModel.values()
        assertEquals(listOf(41f, 41.2f), values.getValue("Altın.in"))
        assertEquals(listOf(40.7f), values.getValue("Yapı Kredi Sell"))
        assertEquals(listOf(40.5f), values.getValue("Yapı Kredi Buy"))
    }

    @Test
    fun aNewListFromTheServer_changesTheLines_andKeepsTheLatestRates() {
        val listed = sources.sources.value
        sources.sources.value = emptyList()
        val viewModel = viewModel()
        assertEquals(emptyList<String>(), viewModel.values().keys.toList())

        rates.latestRates.value = mapOf(TestSources.ALTININ to event(TestSources.ALTININ, avgUsd(41f), time = System.currentTimeMillis()))
        sources.sources.value = listed
        assertEquals(listOf("Altın.in", "Yapı Kredi Sell", "Yapı Kredi Buy"), viewModel.values().keys.toList())
        assertEquals(listOf(41f), viewModel.values().getValue("Altın.in"))
    }

    @Test
    fun otherRateTypes_areIgnored() {
        val viewModel = viewModel(RateType.EUR)
        rates.rateEvents.tryEmit(event(TestSources.ALTININ, avgUsd(41f), time = System.currentTimeMillis()))
        assertEquals(false, viewModel.chartState.value.hasData)

        rates.rateEvents.tryEmit(event(TestSources.ALTININ, AvgRate(RateType.EUR, 48f), time = System.currentTimeMillis()))
        assertEquals(listOf(48f), viewModel.values().getValue("Altın.in"))
    }

    @Test
    fun theWindowIs20PollingIntervals_andFollowsTheChoice() {
        val viewModel = viewModel()
        assertEquals(200L, viewModel.chartState.value.windowSeconds)
        viewModel.selectInterval(0)
        assertEquals(100L, viewModel.chartState.value.windowSeconds)
    }

    @Test
    fun refresh_asksTheRepository() {
        viewModel().refresh()
        assertEquals(1, rates.refreshes)
    }
}
