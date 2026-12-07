package dynoapps.exchange_rates.data

import kotlinx.coroutines.flow.StateFlow

/** The rate sources the app knows about and which of them the user enabled. */
interface SourcesRepository {

    /** Every source in display order, updated when the user changes the selection. */
    val sources: StateFlow<List<CurrencySource>>

    /** The source of [type]. */
    fun source(type: SourceType): CurrencySource? = sources.value.firstOrNull { it.type == type }

    /** Enables exactly the sources in [types] and saves the selection. Empty selections are ignored. */
    fun setEnabled(types: Set<SourceType>)
}
