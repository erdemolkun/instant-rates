package dynoapps.exchange_rates

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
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
import javax.inject.Inject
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
)

/** One row on the main screen. No cards means no enabled source provides [rateType]. */
data class RateRowState(
    val rateType: RateType,
    @DrawableRes val icon: Int,
    /** Whether the icon is drawn smaller, as the dollar and euro icons are. */
    val insetIcon: Boolean,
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
 *
 */
@HiltViewModel
class LandingViewModel @Inject constructor(
    private val ratesRepository: RatesRepository,
    private val sourcesRepository: SourcesRepository,
    private val intervals: PollingIntervals,
    private val labels: ValueLabels,
    private val formatter: RateFormatter,
) : ViewModel() {

    val uiState: StateFlow<LandingUiState> = combine(
        sourcesRepository.sources,
        ratesRepository.latestRates,
        intervals.selection,
        intervals.selectedIndex,
        sourcesRepository.loadFailed,
        ::toUiState,
    ).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        toUiState(
            sourcesRepository.sources.value,
            ratesRepository.latestRates.value,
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
        latestRates: Map<SourceType, RatesEvent>,
        intervalSelection: String,
        selectedIntervalIndex: Int,
        loadFailed: Boolean,
    ) = LandingUiState(
        sourcesStatus = when {
            sources.isNotEmpty() -> SourcesStatus.READY
            loadFailed -> SourcesStatus.FAILED
            else -> SourcesStatus.LOADING
        },
        rows = buildRows(sources, latestRates),
        intervalSelection = intervalSelection,
        sources = sources,
        selectedIntervalIndex = selectedIntervalIndex,
    )

    private fun buildRows(sources: List<CurrencySource>, latestRates: Map<SourceType, RatesEvent>): List<RateRowState> =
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
        valueType: ValueType,
        rateType: RateType,
        latestRates: Map<SourceType, RatesEvent>,
    ): RateCardState {
        val rate = latestRates[source.type]?.rates.rateOf(rateType)
        return RateCardState(
            source = source.type,
            valueType = valueType,
            title = when (valueType) {
                ValueType.SELL -> "${source.name} ${labels.sell}"
                ValueType.BUY -> "${source.name} ${labels.buy}"
                ValueType.AVG -> source.name
            },
            value = rate?.let { formatter.format(it.value(valueType), it.type) }.orEmpty(),
        )
    }

    private companion object {
        /** Keeps the flows running across a configuration change. */
        const val STOP_TIMEOUT_MILLIS = 5_000L

        /** The rows in screen order: rate type, icon, and whether the icon is inset. */
        val ROWS = listOf(
            Triple(RateType.USD, R.drawable.ic_dollar, true),
            Triple(RateType.EUR, R.drawable.ic_euro, true),
            Triple(RateType.ONS_TRY, R.drawable.ic_gold, false),
            Triple(RateType.EUR_USD, R.drawable.ic_exchange_eur_usd, false),
            Triple(RateType.ONS, R.drawable.ic_gold, false),
        )
    }
}
