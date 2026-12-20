package dynoapps.exchange_rates.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.provider.RateSource
import dynoapps.exchange_rates.provider.ServerRateSource
import dynoapps.exchange_rates.settings.SettingsRepository

/**
 * Every rate source the app can poll, collected into a `Set<RateSource>`. Each one gets its rates
 * from the rates server; only the server fetches the sources' sites. A new source needs a
 * [SourceType], an entry in [dynoapps.exchange_rates.data.DefaultSourcesRepository], and its
 * fetching in the server.
 */
@Module
@InstallIn(SingletonComponent::class)
object RateSourcesModule {

    @Provides
    @ElementsIntoSet
    fun rateSources(settings: SettingsRepository, server: RatesServerClient): Set<RateSource> =
        SourceType.entries.mapTo(LinkedHashSet()) { ServerRateSource(it, settings, server) }
}
