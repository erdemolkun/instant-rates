package dynoapps.exchange_rates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.rateOf
import dynoapps.exchange_rates.navigation.Chart
import dynoapps.exchange_rates.time.PollingIntervals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The live chart of one rate type across all sources: one line per average source, two (sell,
 * buy) per buy/sell source, in the order of `CurrencySource.chartIndex`. The chart shows the last
 * [DATA_COUNT] polling intervals.
 */
@HiltViewModel(assistedFactory = ChartViewModel.Factory::class)
class ChartViewModel @AssistedInject constructor(
    private val ratesRepository: RatesRepository,
    private val sourcesRepository: SourcesRepository,
    private val intervals: PollingIntervals,
    private val labels: ValueLabels,
    @Assisted route: Chart,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(route: Chart): ChartViewModel
    }

    /** The rate type to chart, from the route. */
    val rateType: RateType = route.rateType

    private var data: ChartData

    private val _chartState: MutableStateFlow<ChartUiState>

    /** The chart's lines and time window; changes with every new rate and interval. */
    val chartState: StateFlow<ChartUiState>

    /** The chart's Vico model, kept in step with [chartState] off the main thread. */
    val chartModel = CartesianChartModelProducer()

    /** Chart times are seconds since this time. */
    val startMillis: Long

    /** The time range the chart shows: [DATA_COUNT] polling intervals. */
    private val windowSeconds: Long
        get() = intervals.getPollingInterval() * DATA_COUNT / 1000

    init {
        // Plot the cached rates, starting the time axis at the oldest of them.
        val now = System.currentTimeMillis()
        startMillis = minOf(now, cachedEvents().minOfOrNull { it.fetchTime } ?: now)
        data = newData()
        _chartState = MutableStateFlow(data.state(windowSeconds))
        chartState = _chartState.asStateFlow()
        // One update at a time, in order; the conversion runs on Vico's background thread.
        viewModelScope.launch { chartState.collect { chartModel.show(it) } }

        viewModelScope.launch {
            ratesRepository.rateEvents.collect { event ->
                if (data.add(event.rates, event.source, event.fetchTime)) publish()
            }
        }
        // A new list from the server changes the lines; enabling a source doesn't.
        viewModelScope.launch {
            sourcesRepository.sources.map(::lines).distinctUntilChanged().drop(1).collect {
                data = newData()
                publish()
            }
        }
        // A new interval changes the time window.
        viewModelScope.launch { intervals.selectedIndex.collect { publish() } }
    }

    private fun lines(sources: List<CurrencySource>): List<ChartData.Line> = sources.flatMap { source ->
        if (source.isAverage) {
            listOf(ChartData.Line(source.name, source.color))
        } else {
            listOf(
                ChartData.Line("${source.name} ${labels.sell}", source.color, dashed = true),
                ChartData.Line("${source.name} ${labels.buy}", source.color),
            )
        }
    }

    private fun cachedEvents(): List<RatesEvent> {
        val latestRates = ratesRepository.latestRates.value
        return sourcesRepository.sources.value.filter { it.isEnabled }.mapNotNull { latestRates[it.type] }
    }

    /** The current sources' lines, with the cached rates. */
    private fun newData(): ChartData {
        val data = ChartData(lines(sourcesRepository.sources.value), startMillis)
        cachedEvents().forEach { data.add(it.rates, it.source, it.fetchTime) }
        return data
    }

    /** Every source, for the source picker. */
    val sources: StateFlow<List<CurrencySource>> = sourcesRepository.sources

    /** The interval options and the selected one, for the interval picker. */
    val intervalOptions: List<String> get() = intervals.options
    val selectedIntervalIndex: StateFlow<Int> = intervals.selectedIndex

    fun setEnabledSources(types: Set<SourceType>) {
        sourcesRepository.setEnabled(types)
    }

    fun selectInterval(index: Int) {
        intervals.select(index)
    }

    /** Asks every polling source for new rates now. */
    fun refresh() {
        ratesRepository.refresh()
    }

    /** Adds the rate of [rateType] in [rates], if any. Returns whether the chart changed. */
    private fun ChartData.add(rates: List<Rate>, source: SourceType, fetchTimeMillis: Long): Boolean {
        val rate = rates.rateOf(rateType) ?: return false
        val chartIndex = sourcesRepository.source(source)?.chartIndex ?: return false
        return when (rate) {
            is AvgRate -> add(chartIndex, rate.value, fetchTimeMillis, windowSeconds)
            is BuySellRate -> {
                val sell = add(chartIndex, rate.sell, fetchTimeMillis, windowSeconds)
                val buy = add(chartIndex + 1, rate.buy, fetchTimeMillis, windowSeconds)
                sell || buy
            }
        }
    }

    private fun publish() {
        _chartState.value = data.state(windowSeconds)
    }

    private companion object {
        const val DATA_COUNT = 20
    }
}
