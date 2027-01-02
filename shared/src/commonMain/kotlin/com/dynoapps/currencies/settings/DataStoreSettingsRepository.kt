package com.dynoapps.currencies.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.io.IOException

/**
 * [SettingsRepository] saved in a Preferences [DataStore].
 *
 * The saved values are read on an IO thread from creation, at app start, so no process start waits
 * for the disk; screens hold their first frame until [isLoaded] (see `MainActivity`). Writes are
 * asynchronous too.
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val scope: CoroutineScope,
) : SettingsRepository {

    private val _sources = MutableStateFlow<String?>(null)
    override val sources: StateFlow<String?> = _sources.asStateFlow()

    private val _sourceList = MutableStateFlow<String?>(null)
    override val sourceList: StateFlow<String?> = _sourceList.asStateFlow()

    private val _lastRates = MutableStateFlow<String?>(null)
    override val lastRates: StateFlow<String?> = _lastRates.asStateFlow()

    private val _pollingIntervalMillis = MutableStateFlow<Long?>(null)
    override val pollingIntervalMillis: StateFlow<Long?> = _pollingIntervalMillis.asStateFlow()

    private val _alarmsEnabled = MutableStateFlow(DEFAULT_ALARMS_ENABLED)
    override val alarmsEnabled: StateFlow<Boolean> = _alarmsEnabled.asStateFlow()

    private val _themeMode = MutableStateFlow(DEFAULT_THEME_MODE)
    override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val loaded = MutableStateFlow(false)

    override val isLoaded: Boolean
        get() = loaded.value

    init {
        scope.launch(Dispatchers.IO) {
            val saved = try {
                dataStore.data.first()
            } catch (e: IOException) {
                Logger.withTag(TAG).e(e) { "Reading settings failed" }
                emptyPreferences()
            }
            // A setter called before the values loaded wins over the saved value.
            _sources.compareAndSet(null, saved[SOURCES])
            _sourceList.compareAndSet(null, saved[SOURCE_LIST])
            _lastRates.compareAndSet(null, saved[LAST_RATES])
            _pollingIntervalMillis.compareAndSet(null, saved[INTERVAL]?.takeIf { it > 0 })
            _alarmsEnabled.compareAndSet(DEFAULT_ALARMS_ENABLED, saved[ALARMS_ENABLED] ?: DEFAULT_ALARMS_ENABLED)
            _themeMode.compareAndSet(
                DEFAULT_THEME_MODE,
                saved[THEME_MODE]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: DEFAULT_THEME_MODE,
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

    override fun setSourceList(json: String) {
        if (json == _sourceList.value) return
        _sourceList.value = json
        save(SOURCE_LIST, json)
    }

    override fun setLastRates(json: String) {
        if (json == _lastRates.value) return
        _lastRates.value = json
        save(LAST_RATES, json)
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
                Logger.withTag(TAG).e(e) { "Saving ${key.name} failed" }
            }
        }
    }

    internal companion object {
        private const val TAG = "Settings"
        private const val DEFAULT_ALARMS_ENABLED = true
        private val DEFAULT_THEME_MODE = ThemeMode.SYSTEM


        /** The SharedPreferences keys, which the DataStore migration keeps. */
        val SOURCES = stringPreferencesKey("SOURCES")
        val INTERVAL = longPreferencesKey("INTERVAL")
        val ALARMS_ENABLED = booleanPreferencesKey("ALARM_ENABLED")
        val THEME_MODE = stringPreferencesKey("THEME_MODE")

        val SOURCE_LIST = stringPreferencesKey("SOURCE_LIST")
        val LAST_RATES = stringPreferencesKey("LAST_RATES")
    }
}
