package dynoapps.exchange_rates.data

import dynoapps.exchange_rates.alarm.Alarm
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.BaseRate
import dynoapps.exchange_rates.provider.BasePoolingProvider
import dynoapps.exchange_rates.provider.BigparaRateProvider
import dynoapps.exchange_rates.provider.BloombergRateProvider
import dynoapps.exchange_rates.provider.TcmbRateProvider
import dynoapps.exchange_rates.provider.TruncgilRateProvider
import dynoapps.exchange_rates.provider.YapıKrediRateProvider
import dynoapps.exchange_rates.provider.YorumlarRateProvider
import dynoapps.exchange_rates.time.PollingIntervals
import timber.log.Timber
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
    @ApplicationScope scope: CoroutineScope,
) : RatesRepository {

    private val _latestRates = MutableStateFlow<Map<Int, RatesEvent<*>>>(emptyMap())
    override val latestRates: StateFlow<Map<Int, RatesEvent<*>>> = _latestRates.asStateFlow()

    private val _rateEvents = MutableSharedFlow<RatesEvent<*>>(extraBufferCapacity = 16)
    override val rateEvents: SharedFlow<RatesEvent<*>> = _rateEvents.asSharedFlow()

    private val _pollingMode = MutableStateFlow(PollingMode.Stopped)
    override val pollingMode: StateFlow<PollingMode> = _pollingMode.asStateFlow()

    private val providers: List<BasePoolingProvider<out BaseRate>> = run {
        val onResult: (List<BaseRate>, Int) -> Unit = ::onResult
        listOf(
            YorumlarRateProvider(scope, intervals::getPollingInterval, onResult),
            BigparaRateProvider(scope, intervals::getPollingInterval, onResult),
            YapıKrediRateProvider(scope, intervals::getPollingInterval, onResult),
            BloombergRateProvider(scope, intervals::getPollingInterval, onResult),
            TruncgilRateProvider(scope, intervals::getPollingInterval, onResult),
            TcmbRateProvider(scope, intervals::getPollingInterval, onResult),
        )
    }

    /** The source types whose providers are running. */
    private var polling: Set<Int> = emptySet()

    init {
        scope.launch {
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
                providers.filter { it.sourceType in polling }.forEach { it.refreshIntervals(immediate) }
            }
        }
    }

    override fun setPollingMode(mode: PollingMode) {
        _pollingMode.value = mode
    }

    override fun refresh() {
        providers.filter { it.sourceType in polling }.forEach { it.oneShot() }
    }

    private fun pollOnly(types: Set<Int>) {
        Timber.tag(TAG).i("Polling ${types.sorted()} in ${_pollingMode.value}")
        polling = types
        providers.forEach { if (it.sourceType in types) it.start() else it.stop() }
    }

    private fun onResult(rates: List<BaseRate>, sourceType: Int) {
        val event = RatesEvent(rates, sourceType, System.currentTimeMillis())
        _latestRates.update { it + (sourceType to event) }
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
        ): Set<Int> {
            val enabled = sources.filter { it.isEnabled }.map { it.type }.toSet()
            return when (mode) {
                PollingMode.Stopped -> emptySet()
                PollingMode.Foreground -> enabled
                PollingMode.AlarmsOnly ->
                    if (!alarmsEnabled) {
                        emptySet()
                    } else {
                        alarms.filter { it.isEnabled && it.sourceType in enabled }.map { it.sourceType }.toSet()
                    }
            }
        }
    }
}
