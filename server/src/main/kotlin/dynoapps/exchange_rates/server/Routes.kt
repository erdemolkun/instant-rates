package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.api.RatesJson
import dynoapps.exchange_rates.api.RatesResponse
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
import kotlinx.serialization.Serializable

/** The time clients and caches may reuse a response before asking again. */
private const val MAX_AGE_SECONDS = 5

/**
 * Requests a minute per client address. The app polls at most every 3 s, about 20 a minute; phones
 * on mobile data often share an address, so this leaves room for several.
 */
const val DEFAULT_REQUESTS_PER_MINUTE = 120

@Serializable
data class SourceHealth(val source: String, val ageSeconds: Long?, val lastError: String?)

@Serializable
data class Health(val ok: Boolean, val sources: List<SourceHealth>)

/**
 * The client address behind Cloud Run. Cloud Run appends its client and proxy addresses after
 * any values supplied by the caller, so the client address is the second-to-last entry.
 */
fun ApplicationCall.clientAddress(): String {
    val forwarded = request.headers[HttpHeaders.XForwardedFor]
        ?.split(',')
        ?.map(String::trim)
        ?.filter(String::isNotEmpty)
    val cloudRunClient = forwarded?.let { values ->
        if (values.size >= 2) values[values.size - 2] else null
    }
    return cloudRunClient ?: request.local.remoteAddress
}

/**
 * The HTTP API over [rates]. [clock] gives the time for the health check's ages. Each client
 * address may make [requestsPerMinute] requests a minute; beyond that it gets 429 Too Many
 * Requests with a Retry-After header.
 */
fun Application.ratesApi(
    rates: RatesCache,
    clock: () -> Long = System::currentTimeMillis,
    requestsPerMinute: Int = DEFAULT_REQUESTS_PER_MINUTE,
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
        // The latest rates of every source, refreshing the ones that are due. Clients send back
        // the ETag in If-None-Match and get a body-less 304 while nothing changed; Cache-Control
        // lets a CDN serve it for a few seconds.
        get("/v1/rates") {
            val latest = rates.latest()
            val response = RatesResponse(latest.events.values.sortedBy { it.source.id }.map { it.toDto() })
            val body = RatesJson.encodeToString(RatesResponse.serializer(), response)
            val digest = MessageDigest.getInstance("SHA-256").digest(body.toByteArray(Charsets.UTF_8))
            val etag = "\"${Base64.getUrlEncoder().withoutPadding().encodeToString(digest)}\""
            call.response.header(HttpHeaders.ETag, etag)
            call.response.header(HttpHeaders.CacheControl, "public, max-age=$MAX_AGE_SECONDS")
            if (call.request.header(HttpHeaders.IfNoneMatch) == etag) {
                call.respond(HttpStatusCode.NotModified)
            } else {
                call.respondText(body, ContentType.Application.Json)
            }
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
            call.respond(if (ok) HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable, Health(ok, sources))
        }
    }
}
