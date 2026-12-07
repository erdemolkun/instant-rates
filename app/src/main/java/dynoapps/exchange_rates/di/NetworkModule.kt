package dynoapps.exchange_rates.di

import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.network.BigparaService
import dynoapps.exchange_rates.network.BloombergService
import dynoapps.exchange_rates.network.RateServiceFactory
import dynoapps.exchange_rates.network.TcmbService
import dynoapps.exchange_rates.network.TruncgilService
import dynoapps.exchange_rates.network.YapiKrediService
import dynoapps.exchange_rates.network.YorumlarService
import javax.inject.Singleton
import okhttp3.OkHttpClient

/**
 * The HTTP client, one Retrofit service per rate source, made by the shared [RateServiceFactory], and
 * the rates server client.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun okHttpClient(): OkHttpClient = RateServiceFactory.httpClient()

    // The client is built on the first request rather than at app start: creating it loads the TLS
    // trust store, which isn't free on the main thread.
    @Provides
    @Singleton
    fun rateServiceFactory(client: Lazy<OkHttpClient>): RateServiceFactory =
        RateServiceFactory { request -> client.get().newCall(request) }

    @Provides
    @Singleton
    fun ratesServerClient(client: Lazy<OkHttpClient>): RatesServerClient =
        RatesServerClient({ request -> client.get().newCall(request) })

    @Provides
    @Singleton
    fun yorumlarService(factory: RateServiceFactory): YorumlarService = factory.yorumlar()

    @Provides
    @Singleton
    fun bigparaService(factory: RateServiceFactory): BigparaService = factory.bigpara()

    @Provides
    @Singleton
    fun bloombergService(factory: RateServiceFactory): BloombergService = factory.bloomberg()

    @Provides
    @Singleton
    fun yapiKrediService(factory: RateServiceFactory): YapiKrediService = factory.yapiKredi()

    @Provides
    @Singleton
    fun truncgilService(factory: RateServiceFactory): TruncgilService = factory.truncgil()

    @Provides
    @Singleton
    fun tcmbService(factory: RateServiceFactory): TcmbService = factory.tcmb()
}
