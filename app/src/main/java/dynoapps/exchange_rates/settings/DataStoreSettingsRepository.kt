package dynoapps.exchange_rates.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dynoapps.exchange_rates.di.ApplicationScope
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import timber.log.Timber

/**
 * [SettingsRepository] saved in a Preferences [DataStore].
 *
 * The saved values are read once, blocking, when the repository is created at app start. The theme
 * is needed for the first frame and the sources for the first poll, which is why the
 * SharedPreferences this replaces were also read synchronously. Writes are asynchronous.
 */
@Singleton
class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @ApplicationScope private val scope: CoroutineScope,
) : SettingsRepository {

    private val saved: Preferences = runBlocking(Dispatchers.IO) {
        try {
            dataStore.data.first()
        } catch (e: IOException) {
            Timber.tag(TAG).e(e, "Reading settings failed")
            emptyPreferences()
        }
    }

    private val _sources = MutableStateFlow(saved[SOURCES])
    override val sources: StateFlow<String?> = _sources.asStateFlow()

    private val _pollingIntervalMillis = MutableStateFlow(saved[INTERVAL]?.takeIf { it > 0 })
    override val pollingIntervalMillis: StateFlow<Long?> = _pollingIntervalMillis.asStateFlow()

    private val _alarmsEnabled = MutableStateFlow(saved[ALARMS_ENABLED] ?: true)
    override val alarmsEnabled: StateFlow<Boolean> = _alarmsEnabled.asStateFlow()

    private val _themeMode = MutableStateFlow(
        saved[THEME_MODE]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.SYSTEM,
    )
    override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    override fun setSources(sources: String) {
        _sources.value = sources
        save(SOURCES, sources)
    }

    override fun setPollingIntervalMillis(millis: Long) {
        _pollingIntervalMillis.value = millis
        save(INTERVAL, millis)
    }

    override fun setAlarmsEnabled(enabled: Boolean) {
        _alarmsEnabled.value = enabled
        save(ALARMS_ENABLED, enabled)
    }

    override fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        save(THEME_MODE, mode.name)
    }

    private fun <T> save(key: Preferences.Key<T>, value: T) {
        // Undispatched, so edits reach the DataStore in the order the setters were called.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                dataStore.edit { it[key] = value }
            } catch (e: IOException) {
                Timber.tag(TAG).e(e, "Saving ${key.name} failed")
            }
        }
    }

    internal companion object {
        private const val TAG = "Settings"

        /** The SharedPreferences keys, which the DataStore migration keeps. */
        val SOURCES = stringPreferencesKey("SOURCES")
        val INTERVAL = longPreferencesKey("INTERVAL")
        val ALARMS_ENABLED = booleanPreferencesKey("ALARM_ENABLED")
        val THEME_MODE = stringPreferencesKey("THEME_MODE")
    }
}
