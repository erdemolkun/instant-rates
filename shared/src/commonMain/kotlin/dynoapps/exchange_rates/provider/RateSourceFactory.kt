package dynoapps.exchange_rates.provider

import dynoapps.exchange_rates.data.SourceType

/** Makes what fetches the rates of a source, for whichever sources the server lists. */
fun interface RateSourceFactory {
    fun create(source: SourceType): RateSource
}
