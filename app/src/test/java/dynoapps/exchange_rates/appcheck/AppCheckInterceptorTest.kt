package dynoapps.exchange_rates.appcheck

import dynoapps.exchange_rates.api.APP_CHECK_HEADER
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppCheckInterceptorTest {

    /** Sends one request through the interceptor with [tokens] and returns it as the server got it. */
    private fun send(tokens: AppCheckTokens): Request {
        var received: Request? = null
        val client = OkHttpClient.Builder()
            .addInterceptor(AppCheckInterceptor { tokens })
            .addInterceptor { chain ->
                received = chain.request()
                Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("")
                    .body("".toResponseBody())
                    .build()
            }
            .build()
        client.newCall(Request.Builder().url("https://rates.example.com/v1/rates").build()).execute().close()
        return received!!
    }

    @Test
    fun aToken_isSentInTheAppCheckHeader() {
        assertEquals("token-123", send { "token-123" }.header(APP_CHECK_HEADER))
    }

    @Test
    fun withoutAToken_theRequestGoesUnchanged() {
        assertNull(send(AppCheckTokens.NONE).header(APP_CHECK_HEADER))
        assertNull(send { "" }.header(APP_CHECK_HEADER))
    }

    @Test
    fun aFailingTokenSource_doesNotStopTheRequest() {
        assertNull(send { throw IllegalStateException("Play Integrity unavailable") }.header(APP_CHECK_HEADER))
    }
}
