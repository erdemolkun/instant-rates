package dynoapps.exchange_rates.server

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebsiteTest {

    private val rates = RatesCache(emptyList(), freshFor = { 60.seconds }, scope = CoroutineScope(Job()))

    @Test
    fun theRootIsThePage_andItsFilesAreServed() = testApplication {
        application { ratesApi(rates) }

        val page = client.get("/")
        assertEquals(HttpStatusCode.OK, page.status)
        assertTrue(page.contentType()!!.match(ContentType.Text.Html))
        assertTrue(page.headers["Content-Security-Policy"]!!.contains("default-src 'none'"))

        // Browsers refuse modules and stylesheets with the wrong type.
        val files = Regex("""(?:src|href)="([\w.]+)"""").findAll(page.bodyAsText()).map { it.groupValues[1] }.toSet()
        assertEquals(setOf("icon.png", "theme.js", "style.css", "app.js"), files)
        val types = mapOf("js" to "text/javascript", "css" to "text/css", "png" to "image/png")
        for (file in files) {
            val response = client.get("/$file")
            assertEquals(file, HttpStatusCode.OK, response.status)
            assertEquals(file, types[file.substringAfterLast('.')], response.contentType()?.withoutParameters()?.toString())
        }
    }

    @Test
    fun anUnchangedFileIsNotSentAgain() = testApplication {
        application { ratesApi(rates) }

        val etag = client.get("/app.js").headers[HttpHeaders.ETag]
        assertNotNull(etag)
        val again = client.get("/app.js") { header(HttpHeaders.IfNoneMatch, etag!!) }

        assertEquals(HttpStatusCode.NotModified, again.status)
        assertEquals("no-cache", again.headers[HttpHeaders.CacheControl])
    }

    @Test
    fun otherPathsAreNotFound_andTheApiStillAnswers() = testApplication {
        application { ratesApi(rates) }

        assertEquals(HttpStatusCode.NotFound, client.get("/missing.js").status)
        assertEquals(HttpStatusCode.BadRequest, client.get("/../logback.xml").status)
        assertEquals(HttpStatusCode.OK, client.get("/v1/rates").status)
    }
}
