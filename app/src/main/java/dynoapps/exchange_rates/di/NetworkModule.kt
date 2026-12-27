package dynoapps.exchange_rates.di

import dynoapps.exchange_rates.appcheck.AppCheckTokens
import dynoapps.exchange_rates.appcheck.appCheckPlugin
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlin.time.Duration.Companion.seconds
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * The HTTP client for the rates server, and its App Check tokens. The app talks only to the rates
 * server; the sources' sites are fetched by the server.
 */
val networkModule = module {

    // Started on the first rates server request, off the main thread, not at app start.
    single<AppCheckTokens> { AppCheckTokens.install(androidContext()) }

    // Ktor on top of OkHttp, with the App Check token on every request.
    single<HttpClient> {
        val appCheck by inject<AppCheckTokens>()
        HttpClient(OkHttp) {
            engine {
                config {
                    // Short: the server is polled again soon.
                    connectTimeout(8.seconds)
                    readTimeout(8.seconds)
                }
            }
            install(appCheckPlugin { appCheck })
        }
    }
}
