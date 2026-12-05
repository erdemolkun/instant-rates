package dynoapps.exchange_rates.time

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.settings.SettingsRepository
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The polling interval: the one the user picked while the UI is visible, and a slower one (at
 * least [INTERVAL_SERVICE_INDEX]) in alarm mode while the app is in the background. The user's
 * choice is saved in [settings].
 */
@Singleton
class PollingIntervalManager internal constructor(
    private val settings: SettingsRepository,
    scope: CoroutineScope,
    label: (TimeInterval) -> String,
) : PollingIntervals {

    @Inject
    constructor(
        settings: SettingsRepository,
        @ApplicationScope scope: CoroutineScope,
        @ApplicationContext context: Context,
    ) : this(settings, scope, { it.label(context.resources) })

    /** The index in [intervals] the user picked, or -1 if they never picked one. */
    private var userIndex: Int = savedIndex()

    private var isAlarmMode = false

    override val options: List<String> = intervals.map(label)

    private val _selectedIndex = MutableStateFlow(effectiveIndex())
    override val selectedIndex: StateFlow<Int> = _selectedIndex.asStateFlow()

    private val _selection = MutableStateFlow(options[effectiveIndex()])
    override val selection: StateFlow<String> = _selection.asStateFlow()

    // No replay, and nothing is kept without collectors.
    private val _intervalUpdates = MutableSharedFlow<Boolean>(extraBufferCapacity = 8)
    override val intervalUpdates: SharedFlow<Boolean> = _intervalUpdates.asSharedFlow()

    init {
        // The saved interval may load after this manager is created.
        scope.launch {
            settings.awaitLoaded()
            if (userIndex < 0) {
                userIndex = savedIndex()
                publishSelection()
                _intervalUpdates.tryEmit(false)
            }
        }
    }

    /** The saved interval's index in [intervals], or -1. */
    private fun savedIndex(): Int = settings.pollingIntervalMillis.value
        ?.let { saved -> intervals.indexOfFirst { it.to(TimeUnit.MILLISECONDS) == saved } }
        ?: -1

    /** Switches to the slower background interval while [enabled], and re-applies the interval. */
    fun setAlarmMode(enabled: Boolean) {
        isAlarmMode = enabled
        publishSelection()
        _intervalUpdates.tryEmit(true)
    }

    override fun select(index: Int) {
        if (index == effectiveIndex()) return
        userIndex = index.coerceIn(0, intervals.lastIndex)
        settings.setPollingIntervalMillis(intervals[userIndex].to(TimeUnit.MILLISECONDS))
        publishSelection()
        _intervalUpdates.tryEmit(false)
    }

    override fun getPollingInterval(): Long = intervals[effectiveIndex()].to(TimeUnit.MILLISECONDS)

    private fun publishSelection() {
        val index = effectiveIndex()
        _selectedIndex.value = index
        _selection.value = options[index]
    }

    private fun effectiveIndex(): Int = when {
        isAlarmMode -> maxOf(userIndex, INTERVAL_SERVICE_INDEX)
        userIndex < 0 -> DEFAULT_INTERVAL_INDEX
        else -> userIndex
    }

    private companion object {
        const val DEFAULT_INTERVAL_INDEX = 2
        const val INTERVAL_SERVICE_INDEX = 4

        val intervals = listOf(
            TimeInterval(3, TimeUnit.SECONDS),
            TimeInterval(5, TimeUnit.SECONDS),
            TimeInterval(10, TimeUnit.SECONDS),
            TimeInterval(15, TimeUnit.SECONDS),
            TimeInterval(20, TimeUnit.SECONDS),
            TimeInterval(30, TimeUnit.SECONDS),
            TimeInterval(1, TimeUnit.MINUTES),
        )
    }
}
