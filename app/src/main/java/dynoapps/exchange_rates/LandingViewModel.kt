package dynoapps.exchange_rates

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.interfaces.ValueType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BaseRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.time.PollingIntervals
import dynoapps.exchange_rates.util.RateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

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

/** Everything the main screen shows, including what its pickers need. */
data class LandingUiState(
    val rows: List<RateRowState>,
    /** The polling interval, such as "10 secs". */
    val intervalSelection: String,
    /** Every source, for the source picker. */
    val sources: List<CurrencySource>,
    /** The index of the selected interval in [LandingViewModel.intervalOptions]. */
    val selectedIntervalIndex: Int,
)

/**
 * State of the main screen: a row per rate type with a card per enabled source that provides it,
 * built from [ratesRepository] and [sourcesRepository]. Polling is the repository's job, so this
 * only shows its results.
 *
 * [formatValue] is replaced in tests, which run without Android resources.
 */
class LandingViewModel(
    private val ratesRepository: RatesRepository,
    private val sourcesRepository: SourcesRepository,
    private val intervals: PollingIntervals,
    /** The words added to buy/sell card titles, such as "Altın.in Sell". */
    private val sellLabel: String,
    private val buyLabel: String,
    private val formatValue: (value: Float, rateType: Int) -> String = RateUtils::valueToUI,
) : ViewModel() {

    val uiState: StateFlow<LandingUiState> = combine(
        sourcesRepository.sources,
        ratesRepository.latestRates,
        intervals.selection,
        intervals.selectedIndex,
        ::toUiState,
    ).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        toUiState(
            sourcesRepository.sources.value,
            ratesRepository.latestRates.value,
            intervals.selection.value,
            intervals.selectedIndex.value,
        ),
    )

    /** The intervals the user can pick from. */
    val intervalOptions: List<String> get() = intervals.options

    fun setEnabledSources(types: Set<Int>) {
        sourcesRepository.setEnabled(types)
    }

    fun selectInterval(index: Int) {
        intervals.select(index)
    }

    /** The latest rate of [rateType] from [sourceType], to prefill the add-alarm dialog. */
    fun latestRate(sourceType: Int, rateType: Int): BaseRate? =
        RateUtils.getRate(ratesRepository.latestRates.value[sourceType]?.rates, rateType)

    private fun toUiState(
        sources: List<CurrencySource>,
        latestRates: Map<Int, RatesEvent<*>>,
        intervalSelection: String,
        selectedIntervalIndex: Int,
    ) = LandingUiState(
        rows = buildRows(sources, latestRates),
        intervalSelection = intervalSelection,
        sources = sources,
        selectedIntervalIndex = selectedIntervalIndex,
    )

    private fun buildRows(sources: List<CurrencySource>, latestRates: Map<Int, RatesEvent<*>>): List<RateRowState> =
        ROWS.map { (rateType, icon, insetIcon) ->
            val cards = sources
                .filter { it.isEnabled && it.isRateSupported(rateType) }
                .flatMap { source ->
                    val valueTypes = if (source.isAverage) listOf(ValueType.AVG) else listOf(ValueType.BUY, ValueType.SELL)
                    valueTypes.map { valueType -> card(source, valueType, rateType, latestRates) }
                }
            RateRowState(rateType, icon, insetIcon, cards)
        }

    private fun card(
        source: CurrencySource,
        valueType: Int,
        rateType: Int,
        latestRates: Map<Int, RatesEvent<*>>,
    ): RateCardState {
        val rate = RateUtils.getRate(latestRates[source.type]?.rates, rateType)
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
            value = if (rate != null && value != null) formatValue(value, rate.rateType) else "",
        )
    }

    private companion object {
        /** Keeps the flows running across a configuration change. */
        const val STOP_TIMEOUT_MILLIS = 5_000L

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
