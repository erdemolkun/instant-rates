package dynoapps.exchange_rates.api

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request

/**
 * Reads the rates server's `GET /v1/rates`. All sources poll through one client: a response is
 * reused for [reuseForMillis], so sources polling together make one request, and the next request
 * sends the response's ETag, so an unchanged answer is a body-less 304.
 */
class RatesServerClient(
    private val callFactory: Call.Factory,
    private val reuseForMillis: Long = 2_000,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private class Cached(val url: String, val etag: String?, val response: RatesResponse, val at: Long)

    private val mutex = Mutex()
    private var cached: Cached? = null

    /** The rates of [source] from the server at [baseUrl]. Throws if the server has none. Main-safe. */
    suspend fun rates(baseUrl: String, source: SourceType): List<Rate> =
        latest(baseUrl).sources.firstOrNull { it.source == source.name }?.toEvent()?.rates
            ?: throw IOException("The rates server has no rates for $source")

    /** The latest rates of every source from the server at [baseUrl]. Main-safe. */
    suspend fun latest(baseUrl: String): RatesResponse = mutex.withLock {
        val url = ratesUrl(baseUrl)
        val previous = cached?.takeIf { it.url == url }
        if (previous != null && clock() - previous.at < reuseForMillis) return previous.response

        val request = Request.Builder().url(url)
            .apply { previous?.etag?.let { header("If-None-Match", it) } }
            .build()
        val fetched = withContext(Dispatchers.IO) {
            val call = callFactory.newCall(request)
            val cancelOnCancel = coroutineContext.job.invokeOnCompletion { call.cancel() }
            try {
                call.execute().use { response ->
                    when {
                        response.code == 304 && previous != null ->
                            Cached(url, previous.etag, previous.response, clock())
                        response.isSuccessful -> Cached(
                            url = url,
                            etag = response.header("ETag"),
                            response = RatesJson.decodeFromString(RatesResponse.serializer(), response.body.string()),
                            at = clock(),
                        )
                        else -> throw IOException("The rates server answered ${response.code}")
                    }
                }
            } finally {
                cancelOnCancel.dispose()
            }
        }
        cached = fetched
        fetched.response
    }

    companion object {
        /** The rates endpoint of the server at [baseUrl]. Throws [IllegalArgumentException] if it isn't an http(s) URL. */
        fun ratesUrl(baseUrl: String): String {
            // Relative to the base URL's path, so a server under a path prefix works too.
            val base = baseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }.toHttpUrl()
            return base.resolve("v1/rates").toString()
        }

        /** Whether [baseUrl] is an http(s) URL the client can use. */
        fun isValidBaseUrl(baseUrl: String): Boolean = runCatching { ratesUrl(baseUrl) }.isSuccess
    }
}
