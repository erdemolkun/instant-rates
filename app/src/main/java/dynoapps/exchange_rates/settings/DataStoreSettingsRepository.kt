package dynoapps.exchange_rates.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dynoapps.exchange_rates.BuildConfig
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
import timber.log.Timber

/**
 * [SettingsRepository] saved in a Preferences [DataStore].
 *
 * The saved values are read on an IO thread from creation, at app start, so no process start waits
 * for the disk; screens hold their first frame until [isLoaded] (see `MainActivity`). Writes are
 * asynchronous too.
 */
@Singleton
class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @ApplicationScope private val scope: CoroutineScope,
) : SettingsRepository {

    private val _sources = MutableStateFlow<String?>(null)
    override val sources: StateFlow<String?> = _sources.asStateFlow()

    private val _pollingIntervalMillis = MutableStateFlow<Long?>(null)
    override val pollingIntervalMillis: StateFlow<Long?> = _pollingIntervalMillis.asStateFlow()

    private val _alarmsEnabled = MutableStateFlow(DEFAULT_ALARMS_ENABLED)
    override val alarmsEnabled: StateFlow<Boolean> = _alarmsEnabled.asStateFlow()

    private val _themeMode = MutableStateFlow(DEFAULT_THEME_MODE)
    override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _ratesServer = MutableStateFlow(DEFAULT_RATES_SERVER)
    override val ratesServer: StateFlow<RatesServerSetting> = _ratesServer.asStateFlow()

    private val loaded = MutableStateFlow(false)

    override val isLoaded: Boolean
        get() = loaded.value

    init {
        scope.launch(Dispatchers.IO) {
            val saved = try {
                dataStore.data.first()
            } catch (e: IOException) {
                Timber.tag(TAG).e(e, "Reading settings failed")
                emptyPreferences()
            }
            // A setter called before the values loaded wins over the saved value.
            _sources.compareAndSet(null, saved[SOURCES])
            _pollingIntervalMillis.compareAndSet(null, saved[INTERVAL]?.takeIf { it > 0 })
            _alarmsEnabled.compareAndSet(DEFAULT_ALARMS_ENABLED, saved[ALARMS_ENABLED] ?: DEFAULT_ALARMS_ENABLED)
            _themeMode.compareAndSet(
                DEFAULT_THEME_MODE,
                saved[THEME_MODE]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: DEFAULT_THEME_MODE,
            )
            _ratesServer.compareAndSet(
                DEFAULT_RATES_SERVER,
                RatesServerSetting(
                    enabled = saved[RATES_SERVER_ENABLED] ?: DEFAULT_RATES_SERVER.enabled,
                    url = saved[RATES_SERVER_URL] ?: DEFAULT_RATES_SERVER.url,
                ),
            )
            loaded.value = true
        }
    }

    override suspend fun awaitLoaded() {
        loaded.first { it }
    }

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

    override fun setRatesServer(setting: RatesServerSetting) {
        _ratesServer.value = setting
        save(RATES_SERVER_ENABLED, setting.enabled)
        save(RATES_SERVER_URL, setting.url)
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
        private const val DEFAULT_ALARMS_ENABLED = true
        private val DEFAULT_THEME_MODE = ThemeMode.SYSTEM

        /** Off, with the build's server: the computer running the emulator in debug builds. */
        private val DEFAULT_RATES_SERVER = RatesServerSetting(enabled = false, url = BuildConfig.RATES_SERVER_URL)

        /** The SharedPreferences keys, which the DataStore migration keeps. */
        val SOURCES = stringPreferencesKey("SOURCES")
        val INTERVAL = longPreferencesKey("INTERVAL")
        val ALARMS_ENABLED = booleanPreferencesKey("ALARM_ENABLED")
        val THEME_MODE = stringPreferencesKey("THEME_MODE")
        val RATES_SERVER_ENABLED = booleanPreferencesKey("RATES_SERVER_ENABLED")
        val RATES_SERVER_URL = stringPreferencesKey("RATES_SERVER_URL")
    }
}
