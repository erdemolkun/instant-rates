package dynoapps.exchange_rates

import androidx.annotation.DrawableRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.RatesHolder
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.interfaces.ValueType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BaseRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.time.TimeIntervalManager
import dynoapps.exchange_rates.util.RateUtils
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** One card on the main screen: a source's buy, sell or average value for a rate type. */
data class RateCardState(
    val sourceType: Int,
    val valueType: Int,
    val title: String,
    /** The formatted value, or empty before the source's first result. */
    val value: String,
)

/** One row on the main screen. No cards means no enabled source provides [rateType]. */
data class RateRowState(
    @IRate.RateDef val rateType: Int,
    @DrawableRes val icon: Int,
    /** Whether the icon is drawn smaller, as the dollar and euro icons are. */
    val insetIcon: Boolean,
    val cards: List<RateCardState>,
)

/**
 * State of the main screen: a row per rate type with a card per enabled source that provides it.
 * Starts the rate providers and keeps them in step with the source selection.
 */
class LandingViewModel(
    private val sourcesRepository: SourcesRepository,
    /** The words added to buy/sell card titles, such as "Altın.in Sell". */
    private val sellLabel: String,
    private val buyLabel: String,
) : ViewModel() {

    /** The latest rates per source type. */
    private val latestRates = HashMap<Int, List<BaseRate>>()

    var rows: List<RateRowState> by mutableStateOf(emptyList())
        private set

    /** The polling interval, such as "10 secs". */
    var intervalSelection: String by mutableStateOf(TimeIntervalManager.selection.value)
        private set

    /** Every source, for the source picker. */
    val sources: StateFlow<List<CurrencySource>> = sourcesRepository.sources

    /** The interval options and the selected one, for the interval picker. */
    val intervalOptions: List<String> get() = TimeIntervalManager.options
    val selectedIntervalIndex: StateFlow<Int> = TimeIntervalManager.selectedIndex

    init {
        ProvidersManager.startSources()

        // Show the cached rates until the next fetch arrives.
        for (source in sourcesRepository.sources.value) {
            RatesHolder.getLatestEvent(source.type)?.let { latestRates[it.sourceType] = it.rates }
        }
        rows = buildRows()

        // viewModelScope runs on the main thread, as the providers and screen state expect.
        viewModelScope.launch {
            // Skip the current value: the providers were just started with it.
            sourcesRepository.sources.drop(1).collect {
                ProvidersManager.startOrStopSources()
                rows = buildRows()
            }
        }
        viewModelScope.launch {
            TimeIntervalManager.intervalUpdates.collect { immediateShort ->
                ProvidersManager.refreshIntervals(immediateShort)
            }
        }
        viewModelScope.launch {
            TimeIntervalManager.selection.collect { intervalSelection = it }
        }
        viewModelScope.launch {
            ProvidersManager.ratesEvents.collect { event ->
                latestRates[event.sourceType] = event.rates
                rows = buildRows()
            }
        }
    }

    fun setEnabledSources(types: Set<Int>) {
        sourcesRepository.setEnabled(types)
    }

    fun selectInterval(index: Int) {
        TimeIntervalManager.select(index)
    }

    private fun buildRows(): List<RateRowState> = ROWS.map { (rateType, icon, insetIcon) ->
        val cards = sourcesRepository.sources.value
            .filter { it.isEnabled && it.isRateSupported(rateType) }
            .flatMap { source ->
                val valueTypes = if (source.isAverage) {
                    listOf(ValueType.AVG)
                } else {
                    listOf(ValueType.BUY, ValueType.SELL)
                }
                valueTypes.map { valueType -> card(source, valueType, rateType) }
            }
        RateRowState(rateType, icon, insetIcon, cards)
    }

    private fun card(source: CurrencySource, valueType: Int, rateType: Int): RateCardState {
        val rate = RateUtils.getRate(latestRates[source.type], rateType)
        val value: Float? = when {
            rate is BuySellRate && valueType == ValueType.SELL -> rate.valueSellReal
            rate is BuySellRate && valueType == ValueType.BUY -> rate.valueBuyReal
            rate is AvgRate -> rate.val_real_avg
            else -> null
        }
        return RateCardState(
            sourceType = source.type,
            valueType = valueType,
            title = when (valueType) {
                ValueType.SELL -> "${source.name} $sellLabel"
                ValueType.BUY -> "${source.name} $buyLabel"
                else -> source.name
            },
            value = if (rate != null && value != null) rate.getFormatted(value) else "",
        )
    }

    private companion object {
        /** The rows in screen order: rate type, icon, and whether the icon is inset. */
        val ROWS = listOf(
            Triple(IRate.USD, R.drawable.ic_dollar, true),
            Triple(IRate.EUR, R.drawable.ic_euro, true),
            Triple(IRate.ONS_TRY, R.drawable.ic_gold, false),
            Triple(IRate.EUR_USD, R.drawable.ic_exchange_eur_usd, false),
            Triple(IRate.ONS, R.drawable.ic_gold, false),
        )
    }
}
