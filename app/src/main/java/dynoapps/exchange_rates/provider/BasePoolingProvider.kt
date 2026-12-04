package dynoapps.exchange_rates.provider

import androidx.annotation.VisibleForTesting
import dynoapps.exchange_rates.model.rates.BaseRate
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.ln
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import timber.log.Timber

/**
 * Polls one rate source every [pollingInterval] milliseconds while started and reports each
 * successful fetch to [onResult]. After a failed fetch it retries after [errorRetryDelay].
 *
 * The polling runs in [scope]; the methods are meant to be called on that scope's thread (the main
 * thread in the app).
 */
abstract class BasePoolingProvider<T : BaseRate>(
    scope: CoroutineScope,
    private val pollingInterval: () -> Long,
    private val onResult: (rates: List<T>, sourceType: Int) -> Unit,
) : IPollingSource {

    /** This provider's work, cancelled by [stop] without affecting [scope]. */
    private val providerScope = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]))

    /** The polling loop, while started. */
    private var pollJob: Job? = null

    private val isStarted: Boolean
        get() = pollJob?.isActive == true

    private var errorCount = 0
    private var successCount = 0

    /** Log tag: the concrete provider's class name. */
    private val tag: String = javaClass.simpleName

    /** Fetches the rates once. Main-safe. */
    protected abstract suspend fun fetch(): List<T>

    /** Fetches once, blocking the calling thread. Used by device tests to check each source. */
    @VisibleForTesting
    fun fetchBlocking(): List<T> = runBlocking { fetch() }

    override fun start() {
        if (isStarted) return
        Timber.tag(tag).i("Started")
        startPolling(firstDelayMillis = 0)
    }

    override fun stop() {
        if (pollJob == null) return
        Timber.tag(tag).i("Stopped")
        pollJob = null
        providerScope.coroutineContext.cancelChildren()
    }

    override fun refreshIntervals(immediateShort: Boolean) {
        // Stopped providers (e.g. non-alarm sources in the background) must stay stopped.
        if (!isStarted) return
        pollJob?.cancel()
        startPolling(firstDelayMillis = if (immediateShort) 0 else pollingInterval())
    }

    override fun oneShot() {
        // Results only count while started, so a stopped provider has nothing to fetch for.
        if (!isStarted) return
        providerScope.launch { fetchAndReport() }
    }

    private fun startPolling(firstDelayMillis: Long) {
        pollJob = providerScope.launch {
            delay(firstDelayMillis)
            while (true) {
                val succeeded = fetchAndReport()
                delay(if (succeeded) pollingInterval() else errorRetryDelay(errorCount, successCount))
            }
        }
    }

    /** Fetches once and reports the rates. Returns whether the fetch succeeded. */
    private suspend fun fetchAndReport(): Boolean {
        val rates = try {
            fetch()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorCount++
            Timber.tag(tag).e("Fetch failed: $e")
            return false
        }
        successCount++
        onResult(rates, sourceType)
        return true
    }

    companion object {
        private const val NEXT_FETCH_ON_ERROR = 4000L
        private const val MAX_FETCH_ON_ERROR = 60000L

        /**
         * Delay before retrying after a failed fetch. Starts at [NEXT_FETCH_ON_ERROR] and grows
         * logarithmically with the share of failed fetches, capped at [MAX_FETCH_ON_ERROR]. A
         * previously healthy source never retries faster than the base delay.
         */
        internal fun errorRetryDelay(errorCount: Int, successCount: Int): Long {
            val ratio = errorCount / maxOf(1, successCount).toFloat()
            val growth = maxOf(0.0, ln(maxOf(1f, ratio).toDouble()))
            val delay = (NEXT_FETCH_ON_ERROR + growth * NEXT_FETCH_ON_ERROR).toLong()
            return minOf(delay, MAX_FETCH_ON_ERROR)
        }
    }
}
