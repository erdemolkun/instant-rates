package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.alarm.Alarm
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.provider.PollingProvider
import dynoapps.exchange_rates.provider.RateSource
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
 * [RatesRepository] that owns the rate providers. It starts and stops them whenever the polling
 * mode, the enabled sources or the alarms change, and re-applies the polling interval when it
 * changes. Everything runs in [scope], on the main thread, as the providers expect.
 */
@Singleton
class PollingRatesRepository @Inject constructor(
    sourcesRepository: SourcesRepository,
    alarmsRepository: AlarmsRepository,
    private val intervals: PollingIntervals,
    rateSources: Set<@JvmSuppressWildcards RateSource>,
    settings: SettingsRepository,
    @ApplicationScope scope: CoroutineScope,
) : RatesRepository {

    private val _latestRates = MutableStateFlow<Map<SourceType, RatesEvent>>(emptyMap())
    override val latestRates: StateFlow<Map<SourceType, RatesEvent>> = _latestRates.asStateFlow()

    private val _rateEvents = MutableSharedFlow<RatesEvent>(extraBufferCapacity = 16)
    override val rateEvents: SharedFlow<RatesEvent> = _rateEvents.asSharedFlow()

    private val _pollingMode = MutableStateFlow(PollingMode.Stopped)
    override val pollingMode: StateFlow<PollingMode> = _pollingMode.asStateFlow()

    private val providers: List<PollingProvider> = rateSources.sortedBy { it.source.id }.map { source ->
        PollingProvider(source, scope, intervals::getPollingInterval, ::onResult)
    }

    /** The source types whose providers are running. */
    private var polling: Set<SourceType> = emptySet()

    init {
        scope.launch {
            // The enabled sources and the alarm switch come from the settings, which load in the
            // background: don't poll by their defaults first.
            settings.awaitLoaded()
            combine(
                _pollingMode,
                sourcesRepository.sources,
                alarmsRepository.alarms,
                alarmsRepository.alarmsEnabled,
                ::activeSourceTypes,
            ).distinctUntilChanged().collect(::pollOnly)
        }
        scope.launch {
            intervals.intervalUpdates.collect { immediate ->
                providers.filter { it.source in polling }.forEach { it.refreshIntervals(immediate) }
            }
        }
    }

    override fun setPollingMode(mode: PollingMode) {
        _pollingMode.value = mode
    }

    override fun refresh() {
        providers.filter { it.source in polling }.forEach { it.oneShot() }
    }

    private fun pollOnly(types: Set<SourceType>) {
        Timber.tag(TAG).i("Polling $types in ${_pollingMode.value}")
        polling = types
        providers.forEach { if (it.source in types) it.start() else it.stop() }
    }

    private fun onResult(rates: List<Rate>, source: SourceType) {
        val event = RatesEvent(rates, source, System.currentTimeMillis())
        _latestRates.update { it + (source to event) }
        _rateEvents.tryEmit(event)
    }

    companion object {
        private const val TAG = "RatesRepository"

        /** The source types that poll in [mode]. */
        internal fun activeSourceTypes(
            mode: PollingMode,
            sources: List<CurrencySource>,
            alarms: List<Alarm>,
            alarmsEnabled: Boolean,
        ): Set<SourceType> {
            val enabled = sources.filter { it.isEnabled }.map { it.type }.toSet()
            return when (mode) {
                PollingMode.Stopped -> emptySet()
                PollingMode.Foreground -> enabled
                PollingMode.AlarmsOnly ->
                    if (!alarmsEnabled) {
                        emptySet()
                    } else {
                        alarms.filter { it.isEnabled && it.source in enabled }.map { it.source }.toSet()
                    }
            }
        }
    }
}
