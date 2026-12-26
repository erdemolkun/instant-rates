package dynoapps.exchange_rates.data

import kotlinx.coroutines.flow.StateFlow

/**
 * The rate sources and which of them the user enabled. The rates server says which sources exist;
 * the app has no list of its own.
 */
interface SourcesRepository {

    /**
     * Every source in display order, updated when the user changes the selection or the server
     * its list. Empty until the app has got the list for the first time.
     */
    val sources: StateFlow<List<CurrencySource>>

    /** Whether the last try to get the list failed. */
    val loadFailed: StateFlow<Boolean>

    /** The source of [type]. */
    fun source(type: SourceType): CurrencySource? = sources.value.firstOrNull { it.type == type }

    /** Enables exactly the sources in [types] and saves the selection. Empty selections are ignored. */
    fun setEnabled(types: Set<SourceType>)

    /** Keeps the list up to date while [updating], which the app does only while on screen. */
    fun setUpdating(updating: Boolean)
}
