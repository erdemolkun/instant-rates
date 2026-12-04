package dynoapps.exchange_rates.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dynoapps.exchange_rates.provider.BigparaRateSource
import dynoapps.exchange_rates.provider.BloombergRateSource
import dynoapps.exchange_rates.provider.RateSource
import dynoapps.exchange_rates.provider.TcmbRateSource
import dynoapps.exchange_rates.provider.TruncgilRateSource
import dynoapps.exchange_rates.provider.YapiKrediRateSource
import dynoapps.exchange_rates.provider.YorumlarRateSource

/**
 * Every rate source the app can poll, collected into a `Set<RateSource<*>>`. A new source needs
 * its class here and an entry in [dynoapps.exchange_rates.data.DefaultSourcesRepository].
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RateSourcesModule {

    @Binds
    @IntoSet
    abstract fun yorumlar(source: YorumlarRateSource): RateSource<*>

    @Binds
    @IntoSet
    abstract fun bigpara(source: BigparaRateSource): RateSource<*>

    @Binds
    @IntoSet
    abstract fun yapiKredi(source: YapiKrediRateSource): RateSource<*>

    @Binds
    @IntoSet
    abstract fun bloomberg(source: BloombergRateSource): RateSource<*>

    @Binds
    @IntoSet
    abstract fun truncgil(source: TruncgilRateSource): RateSource<*>

    @Binds
    @IntoSet
    abstract fun tcmb(source: TcmbRateSource): RateSource<*>
}
