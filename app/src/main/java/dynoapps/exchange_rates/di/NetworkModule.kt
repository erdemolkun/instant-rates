package dynoapps.exchange_rates.di

import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.appcheck.AppCheckInterceptor
import dynoapps.exchange_rates.appcheck.AppCheckTokens
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * The HTTP client, the rates server client and its App Check tokens. The app talks only to the
 * rates server; the sources' sites are fetched by the server.
 */
val networkModule = module {

    single<OkHttpClient> {
        OkHttpClient.Builder()
            // Short: the server is polled again soon.
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    // Started on the first rates server request, off the main thread, not at app start.
    single<AppCheckTokens> { AppCheckTokens.install(androidContext()) }

    // Its own client, sharing the connection pool, with the App Check token on every request.
    single<RatesServerClient> {
        // The client is built on the first request rather than at app start: creating it loads the
        // TLS trust store, which isn't free on the main thread.
        val client by inject<OkHttpClient>()
        val appCheck by inject<AppCheckTokens>()
        val serverClient by lazy { client.newBuilder().addInterceptor(AppCheckInterceptor { appCheck }).build() }
        RatesServerClient({ request -> serverClient.newCall(request) })
    }
}
