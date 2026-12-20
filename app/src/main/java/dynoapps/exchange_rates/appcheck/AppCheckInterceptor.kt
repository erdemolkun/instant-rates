package dynoapps.exchange_rates.appcheck

import dynoapps.exchange_rates.api.APP_CHECK_HEADER
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the App Check token from [tokens] to each request. Without a token the request goes
 * unchanged: the server decides whether to answer it.
 */
class AppCheckInterceptor(private val tokens: () -> AppCheckTokens) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = runCatching { tokens().token() }.getOrNull()
        val request = if (token.isNullOrEmpty()) {
            chain.request()
        } else {
            chain.request().newBuilder().header(APP_CHECK_HEADER, token).build()
        }
        return chain.proceed(request)
    }
}
