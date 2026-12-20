package dynoapps.exchange_rates.di

import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.network.RateServiceFactory
import javax.inject.Singleton
import okhttp3.OkHttpClient

/**
 * The HTTP client and the rates server client. The app talks only to the rates server; the
 * sources' sites are fetched by the server.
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
    fun ratesServerClient(client: Lazy<OkHttpClient>): RatesServerClient =
        RatesServerClient({ request -> client.get().newCall(request) })
}
