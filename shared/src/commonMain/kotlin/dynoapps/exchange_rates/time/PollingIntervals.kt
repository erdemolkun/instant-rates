package dynoapps.exchange_rates.time

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/** The polling interval the user can pick, as screens and the rates repository see it. */
interface PollingIntervals {

    /** The intervals the user can pick from, such as "10 secs". */
    val options: List<String>

    /** The index in [options] of the interval in effect. */
    val selectedIndex: StateFlow<Int>

    /** The interval in effect, such as "10 secs". */
    val selection: StateFlow<String>

    /**
     * Emits when the polling interval should be re-applied. The value is true when providers
     * should fetch immediately.
     */
    val intervalUpdates: SharedFlow<Boolean>

    /** Makes the interval at [index] in [options] the user's choice. */
    fun select(index: Int)

    /** The interval in effect, in milliseconds. */
    fun getPollingInterval(): Long
}
