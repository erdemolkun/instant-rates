package dynoapps.exchange_rates.server

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.provider.RateSource
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory

/** A source's latest failed fetch: what went wrong and when (epoch milliseconds). */
data class SourceFailure(val message: String, val at: Long)

/**
 * The latest rates of every source, and [version], which changes only when a source's rates do.
 * An event's fetch time is when its rates were first fetched, so a fetch that returns the same
 * rates changes nothing and clients asking with the current version get a 304.
 */
data class LatestRates(val events: Map<SourceType, RatesEvent>, val version: Long)

/**
 * Polls every source in [sources] on its own loop, every [interval] of it, and keeps its latest
 * rates in [latest]. After a failure a source waits twice as long each time, up to [maxBackoff],
 * and its last error is in [failures]; its previous rates stay in [latest].
 */
class RatesPoller(
    private val sources: List<RateSource>,
    private val interval: (SourceType) -> Duration,
    private val maxBackoff: Duration = 5.minutes,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _latest = MutableStateFlow(LatestRates(emptyMap(), version = 0))
    val latest: StateFlow<LatestRates> = _latest.asStateFlow()

    private val _failures = MutableStateFlow<Map<SourceType, SourceFailure>>(emptyMap())
    val failures: StateFlow<Map<SourceType, SourceFailure>> = _failures.asStateFlow()

    private val _lastSuccess = MutableStateFlow<Map<SourceType, Long>>(emptyMap())

    /** When each source last fetched successfully (epoch milliseconds), changed rates or not. */
    val lastSuccess: StateFlow<Map<SourceType, Long>> = _lastSuccess.asStateFlow()

    /** The sources this poller polls. */
    val sourceTypes: List<SourceType> get() = sources.map { it.source }

    /** Starts one polling loop per source in [scope]; cancelling the scope stops them. */
    fun start(scope: CoroutineScope): List<Job> = sources.map { source -> scope.launch { poll(source) } }

    private suspend fun poll(source: RateSource) {
        var failuresInARow = 0
        while (true) {
            val next = try {
                val rates = source.fetch()
                val now = clock()
                _latest.update {
                    if (it.events[source.source]?.rates == rates) it
                    else LatestRates(it.events + (source.source to RatesEvent(rates, source.source, now)), it.version + 1)
                }
                _lastSuccess.update { it + (source.source to now) }
                _failures.update { it - source.source }
                failuresInARow = 0
                interval(source.source)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failuresInARow++
                log.warn("Fetching {} failed ({} in a row): {}", source.source, failuresInARow, e.toString())
                _failures.update { it + (source.source to SourceFailure(e.toString(), clock())) }
                backoff(interval(source.source), failuresInARow)
            }
            delay(next)
        }
    }

    private fun backoff(base: Duration, failuresInARow: Int): Duration {
        var wait = base
        repeat(failuresInARow.coerceAtMost(16)) { wait *= 2 }
        return wait.coerceAtMost(maxOf(maxBackoff, base))
    }

    private companion object {
        val log = LoggerFactory.getLogger(RatesPoller::class.java)
    }
}
