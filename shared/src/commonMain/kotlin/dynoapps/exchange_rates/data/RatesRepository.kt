package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.event.RatesEvent
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/** Live rates from the enabled sources, polled while the app is on screen. */
interface RatesRepository {

    /** The latest successful fetch per source type. */
    val latestRates: StateFlow<Map<SourceType, RatesEvent>>

    /** Every successful fetch, as it arrives. No replay. */
    val rateEvents: SharedFlow<RatesEvent>

    /** Whether the enabled sources poll: only while one of the app's screens is resumed. */
    val isPolling: StateFlow<Boolean>

    fun setPolling(polling: Boolean)

    /** Asks every polling source for new rates now. */
    fun refresh()
}
