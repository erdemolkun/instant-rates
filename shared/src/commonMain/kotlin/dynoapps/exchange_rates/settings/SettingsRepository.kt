package dynoapps.exchange_rates.settings

import kotlinx.coroutines.flow.StateFlow

/**
 * The user's choices, and the server's last source list and rates, which outlive the app process. The saved values
 * load in the background from creation; until [isLoaded], each value is its default. Each setter updates its value at once
 * and saves it in the background.
 */
interface SettingsRepository {

    /** Whether the saved values have been loaded. */
    val isLoaded: Boolean

    /** Returns once the saved values have been loaded. */
    suspend fun awaitLoaded()

    /** The enabled source types as saved, such as "1;3;", or null if the user never chose. */
    val sources: StateFlow<String?>

    /** The rates server's last source list, as JSON, or null before the first one. */
    val sourceList: StateFlow<String?>

    /** The rates the app showed last, as JSON, or null before the first ones. */
    val lastRates: StateFlow<String?>

    /** The polling interval the user picked, in milliseconds, or null if they never picked one. */
    val pollingIntervalMillis: StateFlow<Long?>

    /** The master switch for alarms. */
    val alarmsEnabled: StateFlow<Boolean>

    val themeMode: StateFlow<ThemeMode>

    fun setSources(sources: String)

    fun setSourceList(json: String)

    fun setLastRates(json: String)

    fun setPollingIntervalMillis(millis: Long)

    fun setAlarmsEnabled(enabled: Boolean)

    fun setThemeMode(mode: ThemeMode)

}
