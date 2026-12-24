package dynoapps.exchange_rates.appcheck

import dynoapps.exchange_rates.api.APP_CHECK_HEADER
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.header

/**
 * A Ktor plugin that adds the App Check token from [tokens] to each request. Without a token the
 * request goes unchanged: the server decides whether to answer it. Getting the token blocks, so make
 * requests off the main thread, as [dynoapps.exchange_rates.api.RatesServerClient] does.
 */
fun appCheckPlugin(tokens: () -> AppCheckTokens): ClientPlugin<Unit> = createClientPlugin("AppCheck") {
    onRequest { request, _ ->
        val token = runCatching { tokens().token() }.getOrNull()
        if (!token.isNullOrEmpty()) request.header(APP_CHECK_HEADER, token)
    }
}
