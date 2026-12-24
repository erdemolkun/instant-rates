package dynoapps.exchange_rates.di

import dynoapps.exchange_rates.BuildConfig
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.provider.RateSourceFactory
import dynoapps.exchange_rates.provider.ServerRateSource
import org.koin.dsl.module

/**
 * How the app polls a source: from the rates server, whose address is the build's
 * `RATES_SERVER_URL`. Only the server fetches the sources' sites, and it also says which sources
 * there are (see [dynoapps.exchange_rates.data.DefaultSourcesRepository]).
 */
val rateSourcesModule = module {
    factory<RateSourceFactory> {
        val server = get<RatesServerClient>()
        RateSourceFactory { ServerRateSource(it, BuildConfig.RATES_SERVER_URL, server) }
    }
}
