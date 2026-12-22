package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.provider.PollingProvider
import dynoapps.exchange_rates.provider.RateSourceFactory
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.time.PollingIntervals
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * [RatesRepository] that owns the rate providers. It starts and stops them whenever polling is
 * switched on or off or the enabled sources change, and re-applies the polling interval when it
 * changes. Nothing polls in the background. Everything runs in [scope], on the main thread, as the providers expect.
 */
@Singleton
class PollingRatesRepository @Inject constructor(
    sourcesRepository: SourcesRepository,
    private val intervals: PollingIntervals,
    rateSources: RateSourceFactory,
    settings: SettingsRepository,
    @ApplicationScope scope: CoroutineScope,
) : RatesRepository {

    private val _latestRates = MutableStateFlow<Map<SourceType, RatesEvent>>(emptyMap())
    override val latestRates: StateFlow<Map<SourceType, RatesEvent>> = _latestRates.asStateFlow()

    private val _rateEvents = MutableSharedFlow<RatesEvent>(extraBufferCapacity = 16)
    override val rateEvents: SharedFlow<RatesEvent> = _rateEvents.asSharedFlow()

    private val _isPolling = MutableStateFlow(false)
    override val isPolling: StateFlow<Boolean> = _isPolling.asStateFlow()

    /** A provider per source that has been polled, made when it first is: the server lists the sources. */
    private val providers = LinkedHashMap<SourceType, PollingProvider>()

    private val newProvider: (SourceType) -> PollingProvider = { type ->
        PollingProvider(rateSources.create(type), scope, intervals::getPollingInterval, ::onResult)
    }

    /** The source types whose providers are running. */
    private var polling: Set<SourceType> = emptySet()

    init {
        scope.launch {
            // The enabled sources come from the settings, which load in the background: don't poll
            // the server's defaults first.
            settings.awaitLoaded()
            combine(_isPolling, sourcesRepository.sources, ::activeSourceTypes)
                .distinctUntilChanged()
                .collect(::pollOnly)
        }
        scope.launch {
            intervals.intervalUpdates.collect { immediate ->
                polling.mapNotNull { providers[it] }.forEach { it.refreshIntervals(immediate) }
            }
        }
    }

    override fun setPolling(polling: Boolean) {
        _isPolling.value = polling
    }

    override fun refresh() {
        polling.mapNotNull { providers[it] }.forEach { it.oneShot() }
    }

    private fun pollOnly(types: Set<SourceType>) {
        Timber.tag(TAG).i("Polling $types")
        polling = types
        providers.forEach { (type, provider) -> if (type !in types) provider.stop() }
        types.forEach { providers.getOrPut(it) { newProvider(it) }.start() }
    }

    private fun onResult(rates: List<Rate>, source: SourceType) {
        val event = RatesEvent(rates, source, System.currentTimeMillis())
        _latestRates.update { it + (source to event) }
        _rateEvents.tryEmit(event)
    }

    companion object {
        private const val TAG = "RatesRepository"

        /** The source types that poll: the enabled ones while [polling], else none. */
        internal fun activeSourceTypes(polling: Boolean, sources: List<CurrencySource>): Set<SourceType> =
            if (polling) sources.filter { it.isEnabled }.map { it.type }.toSet() else emptySet()
    }
}
