package dynoapps.exchange_rates.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dynoapps.exchange_rates.BuildConfig
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.provider.RateSourceFactory
import dynoapps.exchange_rates.provider.ServerRateSource

/**
 * How the app polls a source: from the rates server, whose address is the build's
 * `RATES_SERVER_URL`. Only the server fetches the sources' sites, and it also says which sources
 * there are (see [dynoapps.exchange_rates.data.DefaultSourcesRepository]).
 */
@Module
@InstallIn(SingletonComponent::class)
object RateSourcesModule {

    @Provides
    fun rateSourceFactory(server: RatesServerClient): RateSourceFactory =
        RateSourceFactory { ServerRateSource(it, BuildConfig.RATES_SERVER_URL, server) }
}
