package dynoapps.exchange_rates.appcheck

import dynoapps.exchange_rates.api.APP_CHECK_HEADER
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.get
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppCheckPluginTest {

    /** Sends one request with the plugin and [tokens], and returns its token as the server got it. */
    private fun sentToken(tokens: AppCheckTokens): String? = runBlocking {
        val server = MockEngine { respondOk() }
        HttpClient(server) { install(appCheckPlugin { tokens }) }.get("https://rates.example.com/v1/rates")
        server.requestHistory.single().headers[APP_CHECK_HEADER]
    }

    @Test
    fun aToken_isSentInTheAppCheckHeader() {
        assertEquals("token-123", sentToken { "token-123" })
    }

    @Test
    fun withoutAToken_theRequestGoesUnchanged() {
        assertNull(sentToken(AppCheckTokens.NONE))
        assertNull(sentToken { "" })
    }

    @Test
    fun aFailingTokenSource_doesNotStopTheRequest() {
        assertNull(sentToken { throw IllegalStateException("Play Integrity unavailable") })
    }
}
