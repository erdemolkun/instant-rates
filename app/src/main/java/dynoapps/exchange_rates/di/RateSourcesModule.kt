package dynoapps.exchange_rates.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.provider.BigparaRateSource
import dynoapps.exchange_rates.provider.BloombergRateSource
import dynoapps.exchange_rates.provider.RateSource
import dynoapps.exchange_rates.provider.ServerOrSiteRateSource
import dynoapps.exchange_rates.provider.TcmbRateSource
import dynoapps.exchange_rates.provider.TruncgilRateSource
import dynoapps.exchange_rates.provider.YapiKrediRateSource
import dynoapps.exchange_rates.provider.YorumlarRateSource
import dynoapps.exchange_rates.settings.SettingsRepository

/**
 * Every rate source the app can poll, collected into a `Set<RateSource>`. Each one fetches from
 * the rates server instead while that setting is on. A new source needs its class here and an
 * entry in [dynoapps.exchange_rates.data.DefaultSourcesRepository].
 */
@Module
@InstallIn(SingletonComponent::class)
object RateSourcesModule {

    @Provides
    @IntoSet
    fun yorumlar(site: YorumlarRateSource, settings: SettingsRepository, server: RatesServerClient): RateSource =
        ServerOrSiteRateSource(site, settings, server)

    @Provides
    @IntoSet
    fun bigpara(site: BigparaRateSource, settings: SettingsRepository, server: RatesServerClient): RateSource =
        ServerOrSiteRateSource(site, settings, server)

    @Provides
    @IntoSet
    fun yapiKredi(site: YapiKrediRateSource, settings: SettingsRepository, server: RatesServerClient): RateSource =
        ServerOrSiteRateSource(site, settings, server)

    @Provides
    @IntoSet
    fun bloomberg(site: BloombergRateSource, settings: SettingsRepository, server: RatesServerClient): RateSource =
        ServerOrSiteRateSource(site, settings, server)

    @Provides
    @IntoSet
    fun truncgil(site: TruncgilRateSource, settings: SettingsRepository, server: RatesServerClient): RateSource =
        ServerOrSiteRateSource(site, settings, server)

    @Provides
    @IntoSet
    fun tcmb(site: TcmbRateSource, settings: SettingsRepository, server: RatesServerClient): RateSource =
        ServerOrSiteRateSource(site, settings, server)
}
