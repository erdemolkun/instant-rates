package dynoapps.exchange_rates.settings

import kotlinx.coroutines.flow.StateFlow

/**
 * The user's choices that outlive the app process. Each value is current from creation, and each
 * setter updates it at once and saves it in the background.
 */
interface SettingsRepository {

    /** The enabled source types as saved, such as "1;3;", or null if the user never chose. */
    val sources: StateFlow<String?>

    /** The polling interval the user picked, in milliseconds, or null if they never picked one. */
    val pollingIntervalMillis: StateFlow<Long?>

    /** The master switch for alarms. */
    val alarmsEnabled: StateFlow<Boolean>

    val themeMode: StateFlow<ThemeMode>

    fun setSources(sources: String)

    fun setPollingIntervalMillis(millis: Long)

    fun setAlarmsEnabled(enabled: Boolean)

    fun setThemeMode(mode: ThemeMode)
}
