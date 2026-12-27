package dynoapps.exchange_rates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.model.rates.rateOf
import dynoapps.exchange_rates.time.PollingIntervals
import dynoapps.exchange_rates.util.RateFormatter
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** One card on the main screen: a source's buy, sell or average value for a rate type. */
data class RateCardState(
    val source: SourceType,
    val valueType: ValueType,
    val title: String,
    /** The formatted value, or empty before the source's first result. */
    val value: String,
    /** Whether [value] is from the last time the app was open, because the source hasn't answered yet. */
    val isSaved: Boolean = false,
)

/** One row on the main screen. No cards means no enabled source provides [rateType]. */
data class RateRowState(
    val rateType: RateType,
    val cards: List<RateCardState>,
)

/** Whether the main screen has sources to show; the server lists them. */
enum class SourcesStatus { LOADING, FAILED, READY }

/** Everything the main screen shows, including what its pickers need. */
data class LandingUiState(
    val sourcesStatus: SourcesStatus,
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
 */
class LandingViewModel(
    private val ratesRepository: RatesRepository,
    private val sourcesRepository: SourcesRepository,
    private val intervals: PollingIntervals,
    private val labels: ValueLabels,
    private val formatter: RateFormatter,
) : ViewModel() {

    val uiState: StateFlow<LandingUiState> = combine(
        sourcesRepository.sources,
        combine(ratesRepository.latestRates, ratesRepository.savedRates, ::ShownRates),
        intervals.selection,
        intervals.selectedIndex,
        sourcesRepository.loadFailed,
        ::toUiState,
    ).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        toUiState(
            sourcesRepository.sources.value,
            ShownRates(ratesRepository.latestRates.value, ratesRepository.savedRates.value),
            intervals.selection.value,
            intervals.selectedIndex.value,
            sourcesRepository.loadFailed.value,
        ),
    )

    /** The intervals the user can pick from. */
    val intervalOptions: List<String> get() = intervals.options

    fun setEnabledSources(types: Set<SourceType>) {
        sourcesRepository.setEnabled(types)
    }

    fun selectInterval(index: Int) {
        intervals.select(index)
    }

    /** The latest rate of [rateType] from [source], to prefill the add-alarm dialog. */
    fun latestRate(source: SourceType, rateType: RateType): Rate? =
        ratesRepository.latestRates.value[source]?.rates.rateOf(rateType)

    private fun toUiState(
        sources: List<CurrencySource>,
        rates: ShownRates,
        intervalSelection: String,
        selectedIntervalIndex: Int,
        loadFailed: Boolean,
    ) = LandingUiState(
        sourcesStatus = when {
            sources.isNotEmpty() -> SourcesStatus.READY
            loadFailed -> SourcesStatus.FAILED
            else -> SourcesStatus.LOADING
        },
        rows = buildRows(sources, rates),
        intervalSelection = intervalSelection,
        sources = sources,
        selectedIntervalIndex = selectedIntervalIndex,
    )

    private fun buildRows(sources: List<CurrencySource>, rates: ShownRates): List<RateRowState> =
        ROWS.map { rateType ->
            val cards = sources
                .filter { it.isEnabled && it.isRateSupported(rateType) }
                .flatMap { source ->
                    val valueTypes = if (source.isAverage) listOf(ValueType.AVG) else listOf(ValueType.BUY, ValueType.SELL)
                    valueTypes.map { valueType -> card(source, valueType, rateType, rates) }
                }
            RateRowState(rateType, cards)
        }

    private fun card(
        source: CurrencySource,
        valueType: ValueType,
        rateType: RateType,
        rates: ShownRates,
    ): RateCardState {
        val latest = rates.latest[source.type]?.rates.rateOf(rateType)
        val rate = latest ?: rates.saved[source.type.name].rateOf(rateType)
        return RateCardState(
            source = source.type,
            valueType = valueType,
            title = when (valueType) {
                ValueType.SELL -> "${source.name} ${labels.sell}"
                ValueType.BUY -> "${source.name} ${labels.buy}"
                ValueType.AVG -> source.name
            },
            value = rate?.let { formatter.format(it.value(valueType), it.type) }.orEmpty(),
            isSaved = latest == null && rate != null,
        )
    }

    /** The sources' [latest] rates, and the [saved] ones by source name, which stand in for those that are missing. */
    private class ShownRates(val latest: Map<SourceType, RatesEvent>, val saved: Map<String, List<Rate>>)

    private companion object {
        /** Keeps the flows running across a configuration change. */
        const val STOP_TIMEOUT_MILLIS = 5_000L

        /** The rows in screen order. */
        val ROWS = listOf(RateType.USD, RateType.EUR, RateType.ONS_TRY, RateType.EUR_USD, RateType.ONS)
    }
}
