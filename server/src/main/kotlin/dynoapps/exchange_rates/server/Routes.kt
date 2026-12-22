package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.api.RatesJson
import dynoapps.exchange_rates.api.RatesResponse
import dynoapps.exchange_rates.api.SourcesResponse
import dynoapps.exchange_rates.api.toDto
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.ratelimit.RateLimit
import io.ktor.server.request.header
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import java.security.MessageDigest
import java.util.Base64
import kotlin.time.Duration.Companion.minutes
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.Serializable

/** The time clients and caches may reuse the rates before asking again. */
private const val RATES_MAX_AGE_SECONDS = 5

/** The same for the source list, which only changes with a deploy. */
private const val SOURCES_MAX_AGE_SECONDS = 300

/**
 * Requests a minute per client address. The app polls at most every 3 s, about 20 a minute; phones
 * on mobile data often share an address, so this leaves room for several.
 */
const val DEFAULT_REQUESTS_PER_MINUTE = 120

@Serializable
data class SourceHealth(val source: String, val ageSeconds: Long?, val lastError: String?)

@Serializable
data class Health(val ok: Boolean, val sources: List<SourceHealth>, val appCheck: AppCheckStats)

/**
 * The address a request came from. Behind Cloud Run's front end that is the last entry of
 * `X-Forwarded-For`, which the front end appends; earlier entries come from the client and could
 * be made up. Without the header (locally, in tests), the connection's address.
 */
fun ApplicationCall.clientAddress(): String =
    request.headers[HttpHeaders.XForwardedFor]?.substringAfterLast(',')?.trim()?.takeIf { it.isNotEmpty() }
        ?: request.local.remoteAddress

/**
 * The HTTP API over [rates]. [clock] gives the time for the health check's ages. Each client
 * address may make [requestsPerMinute] requests a minute; beyond that it gets 429 Too Many
 * Requests with a Retry-After header. The website is served at `/`. [appCheck] decides which `/v1/rates` requests to answer.
 */
fun Application.ratesApi(
    rates: RatesCache,
    clock: () -> Long = System::currentTimeMillis,
    requestsPerMinute: Int = DEFAULT_REQUESTS_PER_MINUTE,
    appCheck: AppCheck = AppCheck.OFF,
) {
    install(ContentNegotiation) { json(RatesJson) }
    install(CallLogging)
    // Caps what one address can cost: the cache already keeps the sources' sites from being
    // called more than every few seconds, however many requests arrive.
    install(RateLimit) {
        global {
            rateLimiter(limit = requestsPerMinute, refillPeriod = 1.minutes)
            requestKey { call -> call.clientAddress() }
        }
    }

    routing {
        website()

        // The latest rates of every source, refreshing the ones that are due. Clients send back
        // the ETag in If-None-Match and get a body-less 304 while nothing changed; Cache-Control
        // lets a CDN serve it for a few seconds.
        get("/v1/rates") {
            if (!appCheck.allows(call.request.header(AppCheck.HEADER))) {
                call.respond(HttpStatusCode.Unauthorized)
                return@get
            }
            val latest = rates.latest()
            val response = RatesResponse(latest.events.values.sortedBy { it.source.id }.map { it.toDto() })
            call.respondCacheable(RatesResponse.serializer(), response, RATES_MAX_AGE_SECONDS)
        }

        // The sources and how to show them. Clients ask for it first and keep no list of their own,
        // so a new source needs no new app. Only the ones this server has rates for. It needs no App
        // Check token: it is fixed text, and costs no fetch.
        get("/v1/sources") {
            val served = rates.sourceTypes.map { it.name }.toSet()
            val response = SourcesResponse(SOURCE_CATALOG.filter { it.source in served })
            call.respondCacheable(SourcesResponse.serializer(), response, SOURCES_MAX_AGE_SECONDS)
        }

        // Refreshes the sources that are due, like a client, so it checks they can be reached.
        // Healthy while at least one source has rates; each source's age and last error show what
        // is failing.
        get("/health") {
            val events = rates.latest().events
            // After the fetch, so a source fetched for this request is 0 s old, not -1.
            val now = clock()
            val lastSuccess = rates.lastSuccess.value
            val failures = rates.failures.value
            val sources = rates.sourceTypes.map { source ->
                SourceHealth(
                    source = source.name,
                    ageSeconds = lastSuccess[source]?.let { (now - it) / 1000 },
                    lastError = failures[source]?.message,
                )
            }
            val ok = events.isNotEmpty()
            call.respond(if (ok) HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable, Health(ok, sources, appCheck.stats))
        }
    }
}

/** Answers with [value] as JSON and its ETag, or a body-less 304 if the client already has it. */
private suspend fun <T> ApplicationCall.respondCacheable(serializer: SerializationStrategy<T>, value: T, maxAgeSeconds: Int) {
    val body = RatesJson.encodeToString(serializer, value)
    // A hash of the body, not the cache's version: the version restarts with each new instance, so
    // an old ETag could match different rates after Cloud Run restarts.
    val etag = "\"${sha256(body)}\""
    response.header(HttpHeaders.ETag, etag)
    response.header(HttpHeaders.CacheControl, "public, max-age=$maxAgeSeconds")
    if (request.header(HttpHeaders.IfNoneMatch) == etag) {
        respond(HttpStatusCode.NotModified)
    } else {
        respondText(body, ContentType.Application.Json)
    }
}

/** [text]'s SHA-256, base64url without padding. */
private fun sha256(text: String): String =
    Base64.getUrlEncoder().withoutPadding()
        .encodeToString(MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8)))
