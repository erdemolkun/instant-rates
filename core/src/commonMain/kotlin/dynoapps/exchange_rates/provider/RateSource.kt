package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate

/** Fetches the rates of one source. [PollingProvider] decides when. */
interface RateSource {

    val source: SourceType

    /** Fetches the rates once. Main-safe. */
    suspend fun fetch(): List<Rate>
}
