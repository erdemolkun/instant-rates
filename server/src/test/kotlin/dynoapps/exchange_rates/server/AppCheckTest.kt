package dynoapps.exchange_rates.server

import com.nimbusds.jose.JOSEObjectType
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.provider.RateSource
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import java.util.Date
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCheckTest {

    private val firebaseKey: RSAKey = RSAKeyGenerator(2048).keyID("firebase").generate()
    private val otherKey: RSAKey = RSAKeyGenerator(2048).keyID("firebase").generate()
    private val verifier = AppCheckVerifier("123", ImmutableJWKSet<SecurityContext>(JWKSet(firebaseKey.toPublicJWK())))

    /** A token like Firebase's: RS256, typ JWT, for project 123, valid for an hour. */
    private fun token(
        key: RSAKey = firebaseKey,
        issuer: String = "https://firebaseappcheck.googleapis.com/123",
        audience: List<String> = listOf("projects/123", "projects/instant-rates"),
        expires: Date = Date(System.currentTimeMillis() + 3_600_000),
    ): String {
        val claims = JWTClaimsSet.Builder()
            .subject("1:123:android:abc")
            .issuer(issuer)
            .audience(audience)
            .expirationTime(expires)
            .build()
        val header = JWSHeader.Builder(JWSAlgorithm.RS256).type(JOSEObjectType.JWT).keyID(key.keyID).build()
        return SignedJWT(header, claims).apply { sign(RSASSASigner(key)) }.serialize()
    }

    @Test
    fun aFirebaseToken_forThisProject_isValid() {
        assertTrue(verifier.isValid(token()))
    }

    @Test
    fun otherTokens_areInvalid() {
        assertFalse("signed by another key", verifier.isValid(token(key = otherKey)))
        assertFalse("expired", verifier.isValid(token(expires = Date(System.currentTimeMillis() - 120_000))))
        assertFalse("another project", verifier.isValid(token(audience = listOf("projects/999"))))
        assertFalse("another issuer", verifier.isValid(token(issuer = "https://example.com/123")))
        assertFalse("not a JWT", verifier.isValid("not-a-token"))
    }

    @Test
    fun monitor_answersEveryone_andCounts() = runTest {
        val appCheck = AppCheck(AppCheckMode.MONITOR, verifier)

        assertTrue(appCheck.allows(token()))
        assertTrue(appCheck.allows(token(key = otherKey)))
        assertTrue(appCheck.allows(null))

        assertEquals(AppCheckStats("monitor", valid = 1, invalid = 1, missing = 1), appCheck.stats)
    }

    @Test
    fun enforce_answersOnlyValidTokens() = runTest {
        val appCheck = AppCheck(AppCheckMode.ENFORCE, verifier)

        assertTrue(appCheck.allows(token()))
        assertFalse(appCheck.allows(token(key = otherKey)))
        assertFalse(appCheck.allows(""))
        assertFalse(appCheck.allows(null))
    }

    @Test
    fun off_answersEveryone_andChecksNothing() = runTest {
        assertTrue(AppCheck.OFF.allows(null))
        assertEquals(AppCheckStats("off", 0, 0, 0), AppCheck.OFF.stats)
    }

    private class StaticSource : RateSource {
        override val source = SourceType.ALTININ
        override suspend fun fetch(): List<Rate> = listOf(AvgRate(RateType.USD, 41.5f))
    }

    private val scope = CoroutineScope(Job() + Dispatchers.Default)

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun rates_whenEnforced_needAValidToken_andHealthShowsTheCounts() = testApplication {
        val rates = RatesCache(listOf(StaticSource()), freshFor = { 60.seconds }, scope = scope)
        application { ratesApi(rates, appCheck = AppCheck(AppCheckMode.ENFORCE, verifier)) }

        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/rates").status)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/rates") { header(AppCheck.HEADER, token(key = otherKey)) }.status)
        assertEquals(HttpStatusCode.OK, client.get("/v1/rates") { header(AppCheck.HEADER, token()) }.status)

        val health = client.get("/health")
        assertEquals(HttpStatusCode.OK, health.status)
        val body = health.bodyAsText()
        assertTrue(body, body.contains("\"appCheck\":{\"mode\":\"enforce\",\"valid\":1,\"invalid\":1,\"missing\":1}"))
    }
}
