package dynoapps.exchange_rates.settings

/**
 * Where the app gets its rates: from each source's site, or, when [enabled], from the rates server
 * at [url], which polls the sources for every client. [url] is kept while disabled.
 */
data class RatesServerSetting(val enabled: Boolean, val url: String)
