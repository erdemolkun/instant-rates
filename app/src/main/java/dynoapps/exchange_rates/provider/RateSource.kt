package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.model.rates.BaseRate

/** Fetches the rates of one source. [PollingProvider] decides when. */
interface RateSource<T : BaseRate> {

    /** One of [dynoapps.exchange_rates.data.CurrencyType]'s constants. */
    val sourceType: Int

    /** Fetches the rates once. Main-safe. */
    suspend fun fetch(): List<T>
}
