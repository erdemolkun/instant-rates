package dynoapps.exchange_rates.di

import android.content.Context
import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.appcheck.AppCheckInterceptor
import dynoapps.exchange_rates.appcheck.AppCheckTokens
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient

/**
 * The HTTP client, the rates server client and its App Check tokens. The app talks only to the
 * rates server; the sources' sites are fetched by the server.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun okHttpClient(): OkHttpClient = OkHttpClient.Builder()
        // Short: the server is polled again soon.
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    // The client is built on the first request rather than at app start: creating it loads the TLS
    // trust store, which isn't free on the main thread.
    // Started on the first rates server request, off the main thread, not at app start.
    @Provides
    @Singleton
    fun appCheckTokens(@ApplicationContext context: Context): AppCheckTokens = AppCheckTokens.install(context)

    // Its own client, sharing the connection pool, with the App Check token on every request.
    @Provides
    @Singleton
    fun ratesServerClient(client: Lazy<OkHttpClient>, appCheck: Lazy<AppCheckTokens>): RatesServerClient {
        val serverClient by lazy {
            client.get().newBuilder().addInterceptor(AppCheckInterceptor { appCheck.get() }).build()
        }
        return RatesServerClient({ request -> serverClient.newCall(request) })
    }
}
