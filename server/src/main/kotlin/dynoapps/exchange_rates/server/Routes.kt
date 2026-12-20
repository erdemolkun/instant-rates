package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.api.RatesJson
import dynoapps.exchange_rates.api.RatesResponse
import dynoapps.exchange_rates.api.toDto
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.header
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable

/** The time clients and caches may reuse a response before asking again. */
private const val MAX_AGE_SECONDS = 5

@Serializable
data class SourceHealth(val source: String, val ageSeconds: Long?, val lastError: String?)

@Serializable
data class Health(val ok: Boolean, val sources: List<SourceHealth>)

/** The HTTP API over [rates]. [clock] gives the time for the health check's ages. */
fun Application.ratesApi(rates: RatesCache, clock: () -> Long = System::currentTimeMillis) {
    install(ContentNegotiation) { json(RatesJson) }
    install(CallLogging)

    routing {
        // The latest rates of every source, refreshing the ones that are due. Clients send back the ETag in If-None-Match and get a
        // body-less 304 while nothing changed; Cache-Control lets a CDN serve it for a few seconds.
        get("/v1/rates") {
            val latest = rates.latest()
            val etag = "\"${latest.version}\""
            call.response.header(HttpHeaders.ETag, etag)
            call.response.header(HttpHeaders.CacheControl, "public, max-age=$MAX_AGE_SECONDS")
            if (call.request.header(HttpHeaders.IfNoneMatch) == etag) {
                call.respond(HttpStatusCode.NotModified)
            } else {
                call.respond(RatesResponse(latest.events.values.sortedBy { it.source.id }.map { it.toDto() }))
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
