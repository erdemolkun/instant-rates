package dynoapps.exchange_rates.data

import android.graphics.Color
import android.os.SystemClock
import dynoapps.exchange_rates.BuildConfig
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.api.SourcesResponse
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.settings.SettingsRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * [SourcesRepository] with the rates server's list. The last list is saved in [settings] with the
 * user's selection, so the app starts with it and also works when the server can't be reached.
 * [fetch] gets the list, and [clock] gives the milliseconds since some fixed time.
 */
@Singleton
class DefaultSourcesRepository internal constructor(
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
    private val fetch: suspend () -> SourcesResponse,
    private val clock: () -> Long,
) : SourcesRepository {

    @Inject
    constructor(
        settings: SettingsRepository,
        @ApplicationScope scope: CoroutineScope,
        server: RatesServerClient,
    ) : this(settings, scope, { server.sources(BuildConfig.RATES_SERVER_URL) }, SystemClock::elapsedRealtime)

    private val _sources = MutableStateFlow(savedSources())
    override val sources: StateFlow<List<CurrencySource>> = _sources.asStateFlow()

    private val _loadFailed = MutableStateFlow(false)
    override val loadFailed: StateFlow<Boolean> = _loadFailed.asStateFlow()

    private var updates: Job? = null
    private var updatedAt: Long? = null

    init {
        // The saved list and selection may load after this repository is created.
        scope.launch {
            settings.awaitLoaded()
            if (_sources.value.isEmpty()) _sources.value = savedSources()
        }
    }

    override fun setEnabled(types: Set<SourceType>) {
        // Every screen needs at least one source.
        if (_sources.value.none { it.type in types }) return
        _sources.update { sources -> sources.map { it.copy(isEnabled = it.type in types) } }
        settings.setSources(_sources.value.filter { it.isEnabled }.joinToString(separator = "") { "${it.type.id};" })
    }

    override fun setUpdating(updating: Boolean) {
        if (!updating) {
            updates?.cancel()
            updates = null
        } else if (updates?.isActive != true) {
            updates = scope.launch { keepUpdated() }
        }
    }

    /** Gets the list now, unless it is recent, and again every [UPDATE_EVERY]. Failures are retried sooner. */
    private suspend fun keepUpdated() {
        // The saved selection must be known before a new list is shown.
        settings.awaitLoaded()
        updatedAt?.let { delay(it + UPDATE_EVERY - clock()) }
        var retryDelay = FIRST_RETRY
        while (true) {
            if (update()) {
                retryDelay = FIRST_RETRY
                delay(UPDATE_EVERY)
            } else {
                delay(retryDelay)
                retryDelay = (retryDelay * 2).coerceAtMost(MAX_RETRY)
            }
        }
    }

    /** Gets the list once. Returns whether that worked; the previous list stays if it didn't. */
    private suspend fun update(): Boolean {
        try {
            val response = fetch()
            val listed = response.toCurrencySources()
            if (listed.isEmpty()) throw IOException("The rates server listed no sources")
            settings.setSourceList(response.toJson())
            _sources.value = applySavedSelection(listed, settings.sources.value)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).e("Getting the source list failed: $e")
            _loadFailed.value = true
            return false
        }
        _loadFailed.value = false
        updatedAt = clock()
        return true
    }

    /** The last list the server sent with the saved selection; empty if there is none. */
    private fun savedSources(): List<CurrencySource> {
        val saved = settings.sourceList.value ?: return emptyList()
        return try {
            applySavedSelection(SourcesResponse.fromJson(saved).toCurrencySources(), settings.sources.value)
        } catch (e: IllegalArgumentException) {
            Timber.tag(TAG).e(e, "Reading the saved source list failed")
            emptyList()
        }
    }

    internal companion object {
        private const val TAG = "SourcesRepository"

        /** The list changes only when the server is updated. */
        const val UPDATE_EVERY = 60 * 60 * 1000L
        const val FIRST_RETRY = 4_000L
        const val MAX_RETRY = 60_000L

        /** The listed sources, without those that only have rate types this version doesn't know. */
        fun SourcesResponse.toCurrencySources(): List<CurrencySource> {
            // Average sources take one chart line, buy/sell sources take two.
            var chartIndex = 0
            return sources.distinctBy { it.id }.mapNotNull { info ->
                val rates = info.rates.mapNotNull { name -> RateType.entries.firstOrNull { it.name == name } }
                if (rates.isEmpty()) return@mapNotNull null
                CurrencySource(
                    name = info.name,
                    type = SourceType(info.id, info.source),
                    color = SourceColor(light = parseColor(info.color.light), dark = parseColor(info.color.dark)),
                    isEnabled = info.enabledByDefault,
                    supportedRates = rates,
                    isAverage = info.average,
                    chartIndex = chartIndex,
                    // It is opened in the browser, so nothing but a web address.
                    website = info.website?.takeIf { it.startsWith("https://") },
                ).also { chartIndex += if (it.isAverage) 1 else 2 }
            }
        }

        private fun parseColor(color: String): Int = try {
            Color.parseColor(color)
        } catch (_: IllegalArgumentException) {
            Color.GRAY
        }

        /** [sources] with exactly the [saved] ones enabled, such as "1;5;". */
        fun applySavedSelection(sources: List<CurrencySource>, saved: String?): List<CurrencySource> {
            val enabled = saved.orEmpty().split(";").mapNotNull { id -> id.toIntOrNull()?.let { SourceType(it) } }.toSet()
            return when {
                // Ids of removed sources match nothing.
                sources.any { it.type in enabled } -> sources.map { it.copy(isEnabled = it.type in enabled) }
                // Nothing saved, or only removed sources: the server's defaults.
                sources.any { it.isEnabled } -> sources
                // Every screen needs at least one source.
                else -> sources.mapIndexed { index, source -> source.copy(isEnabled = index == 0) }
            }
        }
    }
}
