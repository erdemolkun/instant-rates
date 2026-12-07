package dynoapps.exchange_rates.alarm

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dynoapps.exchange_rates.AppDatabase
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.settings.RatesServerSetting
import dynoapps.exchange_rates.settings.SettingsRepository
import dynoapps.exchange_rates.settings.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Room code KSP generates, against the device's SQLite, on an in-memory database so the app's
 * own alarms are never touched.
 */
@RunWith(AndroidJUnit4::class)
class AlarmDatabaseTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: AlarmDao
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dao = database.alarm()
    }

    @After
    fun tearDown() {
        scope.cancel()
        database.close()
    }

    private val alarm = Alarm(value = 41.5f, isAbove = true, source = SourceType.TRUNCGIL, rateType = RateType.USD, valueType = ValueType.SELL)

    @Test
    fun dao_insertReadUpdateDelete() = runBlocking {
        val id = dao.insert(alarm.toEntity())

        val stored = dao.observeAll().first().single()
        assertEquals(alarm.copy(id = id), stored.toAlarm())

        assertEquals(1, dao.setEnabled(id, false))
        assertFalse(dao.observeAll().first().single().isEnabled)

        assertEquals(1, dao.deleteById(id))
        assertTrue(dao.observeAll().first().isEmpty())
    }

    @Test
    fun repository_followsTheTable_andLeavesOutRemovedSources() = runBlocking {
        val repository = RoomAlarmsRepository(dao, Sources, Settings, scope)
        val added = repository.add(alarm)
        // An alarm stored by an older version for Enpara (2), a source that no longer exists.
        dao.insert(alarm.toEntity().apply { sourceType = 2 })

        val alarms = withTimeout(5_000) { repository.alarms.first { it.isNotEmpty() } }
        assertEquals(listOf(added), alarms)

        repository.setEnabled(added.id, false)
        withTimeout(5_000) { repository.alarms.first { list -> list.none { it.isEnabled } } }
        assertFalse(repository.hasAnyActive())
    }

    private object Sources : SourcesRepository {
        override val sources = MutableStateFlow(
            listOf(CurrencySource("Truncgil", SourceType.TRUNCGIL, 0, true, listOf(RateType.USD))),
        )
        override fun setEnabled(types: Set<SourceType>) = Unit
    }

    private object Settings : SettingsRepository {
        override val isLoaded = true
        override suspend fun awaitLoaded() = Unit
        override val sources = MutableStateFlow<String?>(null)
        override val pollingIntervalMillis = MutableStateFlow<Long?>(null)
        override val alarmsEnabled = MutableStateFlow(true)
        override val themeMode = MutableStateFlow(ThemeMode.SYSTEM)
        override fun setSources(sources: String) = Unit
        override fun setPollingIntervalMillis(millis: Long) = Unit
        override fun setAlarmsEnabled(enabled: Boolean) = Unit
        override fun setThemeMode(mode: ThemeMode) = Unit
        override val ratesServer = MutableStateFlow(RatesServerSetting(enabled = false, url = ""))
        override fun setRatesServer(setting: RatesServerSetting) = Unit
    }
}
