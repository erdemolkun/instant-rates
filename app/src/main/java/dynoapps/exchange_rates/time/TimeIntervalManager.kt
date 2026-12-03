package dynoapps.exchange_rates.time

import dynoapps.exchange_rates.App
import dynoapps.exchange_rates.Prefs
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The polling interval: the one the user picked while the UI is visible, and a slower one (at
 * least [INTERVAL_SERVICE_INDEX]) in alarm mode while the app is in the background.
 */
object TimeIntervalManager {
    private const val DEFAULT_INTERVAL_INDEX = 2
    private const val INTERVAL_SERVICE_INDEX = 4

    private val intervals = listOf(
        TimeInterval(3, TimeUnit.SECONDS),
        TimeInterval(5, TimeUnit.SECONDS),
        TimeInterval(10, TimeUnit.SECONDS),
        TimeInterval(15, TimeUnit.SECONDS),
        TimeInterval(20, TimeUnit.SECONDS),
        TimeInterval(30, TimeUnit.SECONDS),
        TimeInterval(1, TimeUnit.MINUTES),
    )

    private val prefIntervalMillis: Long = Prefs.getInterval(App.context())

    private var selectedIntervalIndexUser: Int = selectedIndexFromPrefs()

    private var isAlarmMode = false

    /** The intervals the user can pick from, such as "10 secs". */
    val options: List<String> by lazy { intervals.map { it.toString() } }

    private val _selectedIndex = MutableStateFlow(getSelectedIndex())

    /** The index in [options] of the interval in effect. */
    val selectedIndex: StateFlow<Int> = _selectedIndex.asStateFlow()

    private val _selection = MutableStateFlow(intervals[getSelectedIndex()].toString())

    /** The interval in effect, such as "10 secs". */
    val selection: StateFlow<String> = _selection.asStateFlow()

    // Like the RxJava PublishSubject it replaces: no replay, and nothing is kept without collectors.
    private val _intervalUpdates = MutableSharedFlow<Boolean>(extraBufferCapacity = 8)

    /**
     * Emits when the polling interval should be re-applied. The value is true when providers
     * should fetch immediately.
     */
    val intervalUpdates: SharedFlow<Boolean> = _intervalUpdates.asSharedFlow()

    fun setAlarmMode(enabled: Boolean) {
        isAlarmMode = enabled
        publishSelection()
        updateIntervalsToUIMode()
    }

    fun updateIntervalsToUIMode() {
        _intervalUpdates.tryEmit(true)
    }

    /** Makes the interval at [index] in [options] the user's choice. */
    fun select(index: Int) {
        if (index == getSelectedIndex()) return
        selectedIntervalIndexUser = index.coerceIn(0, intervals.lastIndex)
        Prefs.saveInterval(App.context(), intervals[selectedIntervalIndexUser].to(TimeUnit.MILLISECONDS))
        publishSelection()
        _intervalUpdates.tryEmit(false)
    }

    private fun publishSelection() {
        val index = getSelectedIndex()
        _selectedIndex.value = index
        _selection.value = intervals[index].toString()
    }

    private fun selectedIndexFromPrefs(): Int {
        val saved = Prefs.getInterval(App.context())
        if (saved < 0) return -1
        return intervals.indexOfFirst { it.to(TimeUnit.MILLISECONDS) == saved }
    }

    private fun getSelectedIndex(): Int = if (!isAlarmMode) {
        if (selectedIntervalIndexUser < 0) DEFAULT_INTERVAL_INDEX else selectedIntervalIndexUser
    } else {
        maxOf(selectedIntervalIndexUser, INTERVAL_SERVICE_INDEX)
    }

    fun getPollingInterval(): Long =
        if (!isAlarmMode && selectedIntervalIndexUser < 0) {
            if (prefIntervalMillis < 0) {
                intervals[DEFAULT_INTERVAL_INDEX].to(TimeUnit.MILLISECONDS)
            } else {
                prefIntervalMillis
            }
        } else {
            intervals[getSelectedIndex()].to(TimeUnit.MILLISECONDS)
        }
}
