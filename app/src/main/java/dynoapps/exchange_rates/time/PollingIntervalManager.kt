package dynoapps.exchange_rates.time

import android.content.Context
import dynoapps.exchange_rates.settings.SettingsRepository
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The polling interval the user picked, saved in [settings]. The app only polls while it is on
 * screen.
 */
class PollingIntervalManager internal constructor(
    private val settings: SettingsRepository,
    scope: CoroutineScope,
    label: (Duration) -> String,
) : PollingIntervals {

    constructor(
        settings: SettingsRepository,
        scope: CoroutineScope,
        context: Context,
    ) : this(settings, scope, { it.intervalLabel(context.resources) })

    /** The index in [intervals] the user picked, or -1 if they never picked one. */
    private var userIndex: Int = savedIndex()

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
        ?.let { saved -> intervals.indexOfFirst { it.inWholeMilliseconds == saved } }
        ?: -1

    override fun select(index: Int) {
        if (index == effectiveIndex()) return
        userIndex = index.coerceIn(0, intervals.lastIndex)
        settings.setPollingIntervalMillis(intervals[userIndex].inWholeMilliseconds)
        publishSelection()
        _intervalUpdates.tryEmit(false)
    }

    override fun getPollingInterval(): Long = intervals[effectiveIndex()].inWholeMilliseconds

    private fun publishSelection() {
        val index = effectiveIndex()
        _selectedIndex.value = index
        _selection.value = options[index]
    }

    private fun effectiveIndex(): Int = when {
        userIndex < 0 -> DEFAULT_INTERVAL_INDEX
        else -> userIndex
    }

    private companion object {
        const val DEFAULT_INTERVAL_INDEX = 2

        val intervals = listOf(3.seconds, 5.seconds, 10.seconds, 15.seconds, 20.seconds, 30.seconds, 1.minutes)
    }
}
