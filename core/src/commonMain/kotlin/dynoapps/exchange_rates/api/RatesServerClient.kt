package dynoapps.exchange_rates.api

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import io.ktor.http.isSuccess
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.IOException

/**
 * Reads the rates server's `GET /v1/sources` and `GET /v1/rates`. All sources poll through one
 * client: a rates response is reused for [reuseForMillis], so sources polling together make one
 * request, and the next request sends the response's ETag, so an unchanged answer is a body-less 304.
 *
 * [http] is called on an IO thread for each request, so it can make its client on the first one.
 */
class RatesServerClient(
    private val http: () -> HttpClient,
    private val reuseForMillis: Long = 2_000,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private class Cached(val url: String, val etag: String?, val response: RatesResponse, val at: Long)

    private val mutex = Mutex()
    private var cached: Cached? = null

    /** The rates of [source] from the server at [baseUrl]. Throws if the server has none. Main-safe. */
    suspend fun rates(baseUrl: String, source: SourceType): List<Rate> =
        latest(baseUrl).sources.firstOrNull { it.source == source.name }?.toRates()
            ?: throw IOException("The rates server has no rates for $source")

    /** The latest rates of every source from the server at [baseUrl]. Main-safe. */
    suspend fun latest(baseUrl: String): RatesResponse = mutex.withLock {
        val url = ratesUrl(baseUrl)
        val previous = cached?.takeIf { it.url == url }
        if (previous != null && clock() - previous.at < reuseForMillis) return previous.response

        val fetched = get(url, previous?.etag) { response ->
            when {
                response.status == HttpStatusCode.NotModified && previous != null -> Cached(url, previous.etag, previous.response, clock())
                response.status.isSuccess() -> Cached(
                    url = url,
                    etag = response.headers[HttpHeaders.ETag],
                    response = RatesJson.decodeFromString(RatesResponse.serializer(), response.bodyAsText()),
                    at = clock(),
                )
                else -> throw IOException("The rates server answered ${response.status.value}")
            }
        }
        cached = fetched
        fetched.response
    }

    /** The sources the server at [baseUrl] has rates for. Main-safe. */
    suspend fun sources(baseUrl: String): SourcesResponse = get(endpoint(baseUrl, "v1/sources")) { response ->
        if (!response.status.isSuccess()) throw IOException("The rates server answered ${response.status.value}")
        SourcesResponse.fromJson(response.bodyAsText())
    }

    /** Requests [url], with [etag] if the last answer had one, and returns what [read] makes of the answer. */
    private suspend fun <T> get(url: String, etag: String? = null, read: suspend (HttpResponse) -> T): T =
        withContext(Dispatchers.IO) {
            http().prepareGet(url) { etag?.let { header(HttpHeaders.IfNoneMatch, it) } }.execute(read)
        }

    companion object {
        /** The rates endpoint of the server at [baseUrl]. Throws [IllegalArgumentException] if it isn't an http(s) URL. */
        fun ratesUrl(baseUrl: String): String = endpoint(baseUrl, "v1/rates")

        private fun endpoint(baseUrl: String, path: String): String {
            val base = baseUrl.trim()
            // Ktor takes an address without a scheme or host for one on localhost.
            require(HTTP_URL.containsMatchIn(base)) { "Not an http(s) URL: $baseUrl" }
            // Added to the base URL's path, so a server under a path prefix works too.
            return URLBuilder(base).appendPathSegments(path.split('/')).buildString()
        }

        private val HTTP_URL = Regex("^https?://[^/]", RegexOption.IGNORE_CASE)

        /** Whether [baseUrl] is an http(s) URL the client can use. */
        fun isValidBaseUrl(baseUrl: String): Boolean = runCatching { ratesUrl(baseUrl) }.isSuccess
    }
}
