package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.provider.RateSource
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.slf4j.LoggerFactory

/** A source's latest failed fetch: what went wrong and when (epoch milliseconds). */
data class SourceFailure(val message: String, val at: Long)

/**
 * The latest rates of every source, and [version], which changes only when a source's rates do.
 * An event's fetch time is when its rates were first fetched, so a fetch that returns the same
 * rates changes nothing, and the response, whose hash is its ETag, stays the same.
 */
data class LatestRates(val events: Map<SourceType, RatesEvent>, val version: Long)

/**
 * The latest rates of [sources], fetched when a client asks rather than on a timer, so an idle
 * server does no work and can be shut down between requests (as Cloud Run does).
 *
 * [latest] refetches every source whose rates are older than its [freshFor], and waits for those
 * fetches up to [waitAtMost]; a slower source answers with its previous rates and catches up for a
 * later request. Requests arriving together share one fetch per source. After a failure a source
 * is not tried again for twice its [freshFor], doubling with each failure in a row up to
 * [maxBackoff]; its previous rates stay, and its last error is in [failures]. Fetches run in
 * [scope], so one outlives the request that started it.
 */
class RatesCache(
    private val sources: List<RateSource>,
    private val freshFor: (SourceType) -> Duration,
    private val scope: CoroutineScope,
    private val waitAtMost: Duration = 4.seconds,
    private val maxBackoff: Duration = 5.minutes,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private class State {
        var nextFetchAt = 0L
        var failuresInARow = 0
        var inFlight: Deferred<Unit>? = null
    }

    private val mutex = Mutex()
    private val states = sources.associate { it.source to State() }

    private val _latest = MutableStateFlow(LatestRates(emptyMap(), version = 0))

    /** The rates as they are, without fetching. */
    val current: StateFlow<LatestRates> = _latest.asStateFlow()

    private val _failures = MutableStateFlow<Map<SourceType, SourceFailure>>(emptyMap())
    val failures: StateFlow<Map<SourceType, SourceFailure>> = _failures.asStateFlow()

    private val _lastSuccess = MutableStateFlow<Map<SourceType, Long>>(emptyMap())

    /** When each source last fetched successfully (epoch milliseconds), changed rates or not. */
    val lastSuccess: StateFlow<Map<SourceType, Long>> = _lastSuccess.asStateFlow()

    /** The sources this cache serves. */
    val sourceTypes: List<SourceType> get() = sources.map { it.source }

    /** The rates, after refreshing the sources that are due, for at most [waitAtMost]. */
    suspend fun latest(): LatestRates {
        val pending = mutex.withLock { sources.mapNotNull(::fetchIfDue) }
        // joinAll, unlike awaitAll, never throws for a failed fetch: each source stands alone.
        if (pending.isNotEmpty()) withTimeoutOrNull(waitAtMost) { pending.joinAll() }
        return _latest.value
    }

    /** The source's running fetch, a new one if it is due, or null. Called with [mutex] held. */
    private fun fetchIfDue(source: RateSource): Deferred<Unit>? {
        val state = states.getValue(source.source)
        state.inFlight?.let { return it }
        if (clock() < state.nextFetchAt) return null
        return scope.async { fetch(source, state) }.also { state.inFlight = it }
    }

    private suspend fun fetch(source: RateSource, state: State) {
        val type = source.source
        val result = try {
            Result.success(source.fetch())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // Throwable, not Exception: even an Error in one source's code (a missing class, a
            // stack overflow) must only fail that source.
            Result.failure(e)
        }
        val now = clock()
        mutex.withLock {
            result.onSuccess { rates ->
                _latest.update {
                    if (it.events[type]?.rates == rates) it
                    else LatestRates(it.events + (type to RatesEvent(rates, type, now)), it.version + 1)
                }
                _lastSuccess.update { it + (type to now) }
                _failures.update { it - type }
                state.failuresInARow = 0
                state.nextFetchAt = now + freshFor(type).inWholeMilliseconds
            }.onFailure { e ->
                state.failuresInARow++
                log.warn("Fetching {} failed ({} in a row): {}", type, state.failuresInARow, e.toString())
                _failures.update { it + (type to SourceFailure(e.toString(), now)) }
                state.nextFetchAt = now + backoff(freshFor(type), state.failuresInARow).inWholeMilliseconds
            }
            state.inFlight = null
        }
    }

    private fun backoff(base: Duration, failuresInARow: Int): Duration {
        var wait = base
        repeat(failuresInARow.coerceAtMost(16)) { wait *= 2 }
        return wait.coerceAtMost(maxOf(maxBackoff, base))
    }

    private companion object {
        val log = LoggerFactory.getLogger(RatesCache::class.java)
    }
}
