package dynoapps.exchange_rates.settings

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Settings saved by older versions in SharedPreferences are taken over by the DataStore, using the
 * same migration as the app (on a separate file, so the app's own settings stay untouched).
 */
@RunWith(AndroidJUnit4::class)
class SettingsMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dataStoreJob = Job()
    private lateinit var file: File

    @Before
    fun setUp() {
        file = File(context.filesDir, "datastore/$PREFS_NAME.preferences_pb").apply { delete() }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit(commit = true) {
            clear()
            putString("SOURCES", "2;5;")
            putLong("INTERVAL", 30_000)
            putBoolean("ALARM_ENABLED", false)
            putString("THEME_MODE", "DARK")
        }
    }

    @After
    fun tearDown() = runBlocking {
        dataStoreJob.cancelAndJoin()
        file.delete()
        context.deleteSharedPreferences(PREFS_NAME)
        Unit
    }

    @Test
    fun savedSharedPreferences_areReadThroughTheRepository() {
        val dataStore = PreferenceDataStoreFactory.create(
            migrations = listOf(SharedPreferencesMigration(context, PREFS_NAME)),
            scope = CoroutineScope(Dispatchers.IO + dataStoreJob),
            produceFile = { file },
        )
        val settings = DataStoreSettingsRepository(dataStore, CoroutineScope(Dispatchers.Unconfined))
        runBlocking { settings.awaitLoaded() }

        assertEquals("2;5;", settings.sources.value)
        assertEquals(30_000L, settings.pollingIntervalMillis.value)
        assertFalse(settings.alarmsEnabled.value)
        assertEquals(ThemeMode.DARK, settings.themeMode.value)
        assertEquals(
            "The migration deletes the old values",
            0,
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).all.size,
        )
    }

    private companion object {
        const val PREFS_NAME = "settings_migration_test"
    }
}
