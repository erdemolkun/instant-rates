package com.dynoapps.currencies.alarm

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dynoapps.currencies.AppDatabase
import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.model.rates.ValueType
import com.dynoapps.currencies.settings.SettingsRepository
import com.dynoapps.currencies.settings.ThemeMode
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

    private val alarm = Alarm(value = 41.5f, isAbove = true, source = SourceType(5, "YAPIKREDI"), rateType = RateType.USD, valueType = ValueType.SELL)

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
    fun repository_followsTheTable_andLeavesOutUnknownRateTypes() = runBlocking {
        val repository = RoomAlarmsRepository(dao, Settings, scope)
        val added = repository.add(alarm)
        dao.insert(alarm.toEntity().apply { rateType = 0 })

        val alarms = withTimeout(5_000) { repository.alarms.first { it.isNotEmpty() } }
        assertEquals(listOf(added), alarms)

        repository.setEnabled(added.id, false)
        withTimeout(5_000) { repository.alarms.first { list -> list.none { it.isEnabled } } }
        Unit
    }


    private object Settings : SettingsRepository {
        override val isLoaded = true
        override suspend fun awaitLoaded() = Unit
        override val sources = MutableStateFlow<String?>(null)
        override val sourceList = MutableStateFlow<String?>(null)
        override val lastRates = MutableStateFlow<String?>(null)
        override val pollingIntervalMillis = MutableStateFlow<Long?>(null)
        override val alarmsEnabled = MutableStateFlow(true)
        override val themeMode = MutableStateFlow(ThemeMode.SYSTEM)
        override fun setSources(sources: String) = Unit
        override fun setSourceList(json: String) = Unit
        override fun setLastRates(json: String) = Unit
        override fun setPollingIntervalMillis(millis: Long) = Unit
        override fun setAlarmsEnabled(enabled: Boolean) = Unit
        override fun setThemeMode(mode: ThemeMode) = Unit
    }
}
