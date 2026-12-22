package dynoapps.exchange_rates.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dynoapps.exchange_rates.BuildConfig
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.provider.RateSource
import dynoapps.exchange_rates.provider.ServerRateSource

/**
 * Every rate source the app can poll, collected into a `Set<RateSource>`. Each one gets its rates
 * from the rates server; only the server fetches the sources' sites. A new source needs a
 * [SourceType], an entry in [dynoapps.exchange_rates.data.DefaultSourcesRepository], and its
 * fetching in the server. The server's address is the build's `RATES_SERVER_URL`.
 */
@Module
@InstallIn(SingletonComponent::class)
object RateSourcesModule {

    @Provides
    @ElementsIntoSet
    fun rateSources(server: RatesServerClient): Set<RateSource> =
        SourceType.entries.mapTo(LinkedHashSet()) { ServerRateSource(it, BuildConfig.RATES_SERVER_URL, server) }
}
