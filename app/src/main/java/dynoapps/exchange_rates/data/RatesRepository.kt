package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.event.RatesEvent
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/** Which sources poll. Set by the app's visibility and the background polling service. */
enum class PollingMode {
    /** Nothing polls. */
    Stopped,

    /** A screen is visible: every enabled source polls. */
    Foreground,

    /** The app is in the background: only enabled sources with an enabled alarm poll. */
    AlarmsOnly,
}

/** Live rates from the sources the current [PollingMode] runs. */
interface RatesRepository {

    /** The latest successful fetch per source type. */
    val latestRates: StateFlow<Map<SourceType, RatesEvent>>

    /** Every successful fetch, as it arrives. No replay. */
    val rateEvents: SharedFlow<RatesEvent>

    val pollingMode: StateFlow<PollingMode>

    fun setPollingMode(mode: PollingMode)

    /** Asks every polling source for new rates now. */
    fun refresh()
}
