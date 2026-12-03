package dynoapps.exchange_rates

import androidx.annotation.ColorInt
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import dagger.hilt.android.lifecycle.HiltViewModel
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BaseRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.time.PollingIntervals
import dynoapps.exchange_rates.util.RateUtils
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Tells the chart to refresh: [version] changes with every added entry. */
data class ChartUiState(
    val version: Int,
    /** The x value of the newest entry, which the chart keeps in view. */
    val latestX: Float?,
)

/**
 * The live chart data of one rate type across all sources: one data set per average source, two
 * (sell, buy) per buy/sell source, in the order of `CurrencySource.chartIndex`. The x axis is
 * milliseconds since [startMillis]. Old entries are dropped once a data set spans well beyond the
 * visible time range.
 */
@HiltViewModel
class ChartViewModel @Inject constructor(
    private val ratesRepository: RatesRepository,
    private val sourcesRepository: SourcesRepository,
    private val intervals: PollingIntervals,
    savedStateHandle: SavedStateHandle,
    labels: ValueLabels,
) : ViewModel() {

    /** The rate type to chart, from the activity's [ChartActivity.EXTRA_RATE_TYPE] extra. */
    @IRate.RateDef
    val rateType: Int = savedStateHandle[ChartActivity.EXTRA_RATE_TYPE] ?: IRate.USD

    /** Changed in place; [chartState] tells the chart when. */
    val lineData = LineData()

    /** Chart x values are milliseconds since this time. */
    private var startMillis: Long = System.currentTimeMillis()

    private val _chartState = MutableStateFlow(ChartUiState(version = 0, latestX = null))

    /** Changes with every entry added to [lineData], so the chart knows to refresh. */
    val chartState: StateFlow<ChartUiState> = _chartState.asStateFlow()

    /** The time range the chart shows: [DATA_COUNT] polling intervals. */
    val visibleTimeMillis: Long
        get() = intervals.getPollingInterval() * DATA_COUNT

    init {
        for (source in sourcesRepository.sources.value) {
            if (source.isAverage) {
                lineData.addDataSet(createDataSet(source.color, source.name))
            } else {
                lineData.addDataSet(createDataSet(source.color, "${source.name} ${labels.sell}"))
                lineData.addDataSet(createDataSet(source.color, "${source.name} ${labels.buy}"))
            }
        }

        // Plot the cached rates, starting the time axis at the oldest of them.
        val latestRates = ratesRepository.latestRates.value
        val cachedEvents = sourcesRepository.sources.value
            .filter { it.isEnabled }
            .mapNotNull { latestRates[it.type] }
        cachedEvents.minOfOrNull { it.fetchTime }?.let { startMillis = minOf(startMillis, it) }
        cachedEvents.forEach { add(it.rates, it.sourceType, it.fetchTime) }

        viewModelScope.launch {
            ratesRepository.rateEvents.collect { event -> add(event.rates, event.sourceType, event.fetchTime) }
        }
    }

    /** Every source, for the source picker. */
    val sources: StateFlow<List<CurrencySource>> = sourcesRepository.sources

    /** The interval options and the selected one, for the interval picker. */
    val intervalOptions: List<String> get() = intervals.options
    val selectedIntervalIndex: StateFlow<Int> = intervals.selectedIndex

    fun setEnabledSources(types: Set<Int>) {
        sourcesRepository.setEnabled(types)
    }

    fun selectInterval(index: Int) {
        intervals.select(index)
    }

    /** Asks every polling source for new rates now. */
    fun refresh() {
        ratesRepository.refresh()
    }

    private fun add(rates: List<BaseRate>, sourceType: Int, fetchTimeMillis: Long) {
        val rate = RateUtils.getRate(rates, rateType) ?: return
        val chartIndex = sourcesRepository.source(sourceType)?.chartIndex ?: return
        when (rate) {
            is AvgRate -> addEntry(rate.val_real_avg, chartIndex, fetchTimeMillis)
            is BuySellRate -> {
                rate.valueSellReal?.let { addEntry(it, chartIndex, fetchTimeMillis) }
                rate.valueBuyReal?.let { addEntry(it, chartIndex + 1, fetchTimeMillis) }
            }
        }
    }

    private fun addEntry(value: Float, chartIndex: Int, millis: Long) {
        // Values this small are parse errors, not rates.
        if (value < THRESHOLD_ERROR_USD_TRY) return
        val dataSet = lineData.getDataSetByIndex(chartIndex) ?: return
        val newX = (millis - startMillis).toFloat()
        lineData.addEntry(Entry(newX, value), chartIndex)
        if (abs(dataSet.xMin - dataSet.xMax) > visibleTimeMillis * 3 && dataSet.entryCount > DATA_COUNT) {
            dataSet.removeEntry(0)
        }
        _chartState.update { ChartUiState(version = it.version + 1, latestX = newX) }
    }

    private fun createDataSet(@ColorInt color: Int, name: String): LineDataSet<Nothing?> =
        LineDataSet(mutableListOf<Entry<Nothing?>>(), name).apply {
            cubicIntensity = 0.1f
            isDrawCircleHoleEnabled = false
            circleColor = color
            lineWidth = 2f
            circleRadius = 2.5f
            isDrawCirclesEnabled = true
            highlightColor = android.graphics.Color.rgb(155, 155, 155)
            axisDependency = YAxis.AxisDependency.LEFT
            this.color = color
            fillAlpha = (256 * 0.3f).toInt()
            fillColor = color
            valueTextColor = color
            valueTextSize = 16f
            isDrawValuesEnabled = false
        }

    private companion object {
        const val THRESHOLD_ERROR_USD_TRY = 0.2f
        const val DATA_COUNT = 20
    }
}
