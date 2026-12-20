package dynoapps.exchange_rates.server

import com.nimbusds.jose.JOSEObjectType
import dynoapps.exchange_rates.api.APP_CHECK_HEADER
import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.jwk.source.JWKSourceBuilder
import com.nimbusds.jose.proc.DefaultJOSEObjectTypeVerifier
import com.nimbusds.jose.proc.JWSVerificationKeySelector
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier
import com.nimbusds.jwt.proc.DefaultJWTProcessor
import java.net.URI
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.slf4j.LoggerFactory

/** What the server does with Firebase App Check tokens. */
enum class AppCheckMode {
    /** Ignores them. */
    OFF,

    /** Checks and counts them, but answers every request: for the rollout. */
    MONITOR,

    /** Answers only requests with a valid token; others get 401. */
    ENFORCE,
}

/**
 * Checks Firebase App Check tokens: RS256 JWTs signed by one of Firebase's App Check keys, issued
 * for the Firebase project numbered [projectNumber], and not expired. [keys] are Firebase's public
 * keys; [firebaseKeys] fetches and caches them.
 */
class AppCheckVerifier(projectNumber: String, keys: JWKSource<SecurityContext> = firebaseKeys()) {

    private val processor = DefaultJWTProcessor<SecurityContext>().apply {
        jwsTypeVerifier = DefaultJOSEObjectTypeVerifier(JOSEObjectType.JWT)
        jwsKeySelector = JWSVerificationKeySelector(JWSAlgorithm.RS256, keys)
        jwtClaimsSetVerifier = DefaultJWTClaimsVerifier(
            // The token's audience lists the project's number and ID; the number is enough.
            setOf("projects/$projectNumber"),
            JWTClaimsSet.Builder().issuer("$ISSUER/$projectNumber").build(),
            setOf("sub", "exp"),
            null,
        )
    }

    /** Whether [token] is valid. Blocking: it may fetch Firebase's keys. */
    fun isValid(token: String): Boolean = try {
        processor.process(token, null)
        true
    } catch (e: Exception) {
        log.info("Invalid App Check token: {}", e.message?.take(120))
        false
    }

    companion object {
        private val log = LoggerFactory.getLogger(AppCheckVerifier::class.java)
        private const val ISSUER = "https://firebaseappcheck.googleapis.com"
        private const val KEYS_URL = "https://firebaseappcheck.googleapis.com/v1/jwks"

        /** Firebase's App Check public keys, cached for 6 hours as Firebase recommends. */
        fun firebaseKeys(): JWKSource<SecurityContext> =
            JWKSourceBuilder.create<SecurityContext>(URI(KEYS_URL).toURL())
                .cache(TimeUnit.HOURS.toMillis(6), TimeUnit.SECONDS.toMillis(15))
                .retrying(true)
                .build()
    }
}

/** How many requests came with a valid, invalid or no App Check token since the server started. */
@Serializable
data class AppCheckStats(val mode: String, val valid: Long, val invalid: Long, val missing: Long)

/**
 * The server's App Check policy: in [mode], checks each request's token with [verifier] (needed
 * unless [mode] is [AppCheckMode.OFF]) and counts the results for `/health`.
 */
class AppCheck(val mode: AppCheckMode, private val verifier: AppCheckVerifier?) {

    init {
        require(mode == AppCheckMode.OFF || verifier != null) { "App Check $mode needs a verifier" }
    }

    private val valid = AtomicLong()
    private val invalid = AtomicLong()
    private val missing = AtomicLong()

    /** Whether to answer a request carrying [token] (null when it has none). */
    suspend fun allows(token: String?): Boolean {
        if (mode == AppCheckMode.OFF) return true
        val result = when {
            token.isNullOrBlank() -> missing
            withContext(Dispatchers.IO) { verifier!!.isValid(token) } -> valid
            else -> invalid
        }
        result.incrementAndGet()
        return mode == AppCheckMode.MONITOR || result === valid
    }

    val stats: AppCheckStats
        get() = AppCheckStats(mode.name.lowercase(), valid.get(), invalid.get(), missing.get())

    companion object {
        /** The header the app sends its token in. */
        const val HEADER = APP_CHECK_HEADER

        val OFF = AppCheck(AppCheckMode.OFF, null)
    }
}
