package dynoapps.exchange_rates.server

import io.ktor.http.CacheControl
import io.ktor.server.application.install
import io.ktor.server.http.content.ETagProvider
import io.ktor.server.http.content.staticResources
import io.ktor.server.plugins.conditionalheaders.ConditionalHeaders
import io.ktor.server.response.header
import io.ktor.server.routing.Route
import io.ktor.server.routing.route

/** The page only loads its own files and only calls this server. */
private const val CONTENT_SECURITY_POLICY =
    "default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; connect-src 'self'; " +
        "base-uri 'none'; form-action 'self'; frame-ancestors 'none'"

/**
 * The website at `/`: the files of `web/public`, packed into the server's resources. Browsers keep
 * them but ask each time whether they changed, so a deploy shows up at once and an unchanged file
 * costs an empty 304.
 */
fun Route.website() {
    route("/") {
        install(ConditionalHeaders)
        staticResources("/", "web") {
            etag(ETagProvider.StrongSha256)
            cacheControl { listOf(CacheControl.NoCache(null)) }
            modify { _, call ->
                call.response.header("Content-Security-Policy", CONTENT_SECURITY_POLICY)
                call.response.header("X-Content-Type-Options", "nosniff")
                call.response.header("Referrer-Policy", "no-referrer")
            }
        }
    }
}
