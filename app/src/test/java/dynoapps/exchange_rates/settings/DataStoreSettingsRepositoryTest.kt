package dynoapps.exchange_rates.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import dynoapps.exchange_rates.BuildConfig
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var file: File
    private var dataStoreJob: Job? = null

    /** Where the repository launches its writes, so tests can wait for them. */
    private val writes = CoroutineScope(Dispatchers.Unconfined + Job())

    @Before
    fun setUp() {
        file = File(folder.root, "settings.preferences_pb")
    }

    @After
    fun tearDown() = runBlocking {
        writes.coroutineContext.job.cancelAndJoin()
        dataStoreJob?.cancelAndJoin()
        Unit
    }

    /** A DataStore on [file]. Only one may be open per file, so this closes the previous one. */
    private fun openDataStore(): DataStore<Preferences> = runBlocking {
        dataStoreJob?.cancelAndJoin()
        val job = Job().also { dataStoreJob = it }
        PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job), produceFile = { file })
    }

    /** A repository on [dataStore], once its saved values have loaded. */
    private fun repository(dataStore: DataStore<Preferences> = openDataStore()) =
        DataStoreSettingsRepository(dataStore, writes).also { runBlocking { it.awaitLoaded() } }

    private fun awaitWrites() = runBlocking {
        writes.coroutineContext.job.children.forEach { it.join() }
    }

    @Test
    fun loadsInTheBackground_withDefaultsUntilThen() {
        val settings = DataStoreSettingsRepository(openDataStore(), writes)
        runBlocking { settings.awaitLoaded() }
        assertTrue(settings.isLoaded)
    }

    @Test
    fun aSetterCalledBeforeLoading_winsOverTheSavedValue() {
        repository().setThemeMode(ThemeMode.DARK)
        awaitWrites()

        val settings = DataStoreSettingsRepository(openDataStore(), writes)
        settings.setThemeMode(ThemeMode.LIGHT)
        runBlocking { settings.awaitLoaded() }
        assertEquals(ThemeMode.LIGHT, settings.themeMode.value)
    }

    @Test
    fun defaults_whenNothingIsSaved() {
        val settings = repository()

        assertNull(settings.sources.value)
        assertNull(settings.pollingIntervalMillis.value)
        assertTrue(settings.alarmsEnabled.value)
        assertEquals(ThemeMode.SYSTEM, settings.themeMode.value)
        assertEquals(RatesServerSetting(enabled = false, url = BuildConfig.RATES_SERVER_URL), settings.ratesServer.value)
    }

    @Test
    fun theRatesServerSetting_survivesARestart() {
        val server = RatesServerSetting(enabled = true, url = "https://rates.example.com/")
        repository().setRatesServer(server)
        awaitWrites()

        assertEquals(server, repository().ratesServer.value)
    }

    @Test
    fun settersUpdateAtOnce_andValuesSurviveARestart() {
        val settings = repository()
        settings.setSources("1;3;")
        settings.setPollingIntervalMillis(15_000)
        settings.setAlarmsEnabled(false)
        settings.setThemeMode(ThemeMode.DARK)

        assertEquals("1;3;", settings.sources.value)
        assertEquals(ThemeMode.DARK, settings.themeMode.value)
        awaitWrites()

        val reopened = repository()
        assertEquals("1;3;", reopened.sources.value)
        assertEquals(15_000L, reopened.pollingIntervalMillis.value)
        assertEquals(false, reopened.alarmsEnabled.value)
        assertEquals(ThemeMode.DARK, reopened.themeMode.value)
    }

    @Test
    fun lastWriteWins_whenTheSameSettingChangesQuickly() {
        val settings = repository()
        ThemeMode.entries.forEach(settings::setThemeMode)
        settings.setThemeMode(ThemeMode.LIGHT)
        awaitWrites()

        assertEquals(ThemeMode.LIGHT, repository().themeMode.value)
    }

    @Test
    fun legacyValues_unknownThemeAndUnsetIntervalFallBackToDefaults() {
        val dataStore = openDataStore()
        runBlocking {
            dataStore.edit {
                it[DataStoreSettingsRepository.THEME_MODE] = "SEPIA"
                // SharedPreferences callers used -1 for "never picked".
                it[DataStoreSettingsRepository.INTERVAL] = -1
            }
        }

        val settings = repository(dataStore)
        assertEquals(ThemeMode.SYSTEM, settings.themeMode.value)
        assertNull(settings.pollingIntervalMillis.value)
    }
}
