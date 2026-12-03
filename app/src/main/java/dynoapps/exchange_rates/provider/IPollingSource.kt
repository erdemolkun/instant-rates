package dynoapps.exchange_rates.provider

/** A rate source that polls on its own once started. [RatesRepository] decides which ones run. */
interface IPollingSource {

    /** One of [dynoapps.exchange_rates.data.CurrencyType]'s constants. */
    val sourceType: Int

    /** Fetches once now, without changing whether the source polls. */
    fun oneShot()

    /** Starts polling; does nothing if already started. */
    fun start()

    fun stop()

    /** Re-applies the polling interval to a started source, fetching now if [immediateShort]. */
    fun refreshIntervals(immediateShort: Boolean)
}
