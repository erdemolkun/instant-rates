package dynoapps.exchange_rates

import dynoapps.exchange_rates.TestData.FakeSettingsRepository
import dynoapps.exchange_rates.alarm.RoomAlarmsRepository
import dynoapps.exchange_rates.alarm.toAlarm
import dynoapps.exchange_rates.alarm.toEntity
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import okio.SYSTEM

/** The database on iOS and the desktop, in a real file. The app's AlarmDatabaseTest does the same on Android. */
class AppDatabaseTest {

    private val folder = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "database-test-${Random.nextLong()}"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val alarm = TestData.alarm(0, TestSources.YAPIKREDI, RateType.USD, 41.5f, isAbove = true, valueType = ValueType.SELL)

    private fun open() = openAppDatabase((folder / "alarms").toString())

    @BeforeTest
    fun setUp() = FileSystem.SYSTEM.createDirectories(folder)

    @AfterTest
    fun tearDown() {
        scope.cancel()
        FileSystem.SYSTEM.deleteRecursively(folder)
    }

    @Test
    fun alarmsAreThereAfterOpeningTheDatabaseAgain() = runBlocking {
        val first = open()
        val id = first.alarm().insert(alarm.toEntity())
        first.close()

        val second = open()
        assertEquals(alarm.copy(id = id), second.alarm().observeAll().first().single().toAlarm())
        assertEquals(1, second.alarm().deleteById(id))
        assertTrue(second.alarm().observeAll().first().isEmpty())
        second.close()
    }

    @Test
    fun theRepositoryFollowsTheTable_andLeavesOutUnknownRateTypes() = runBlocking {
        val database = open()
        val repository = RoomAlarmsRepository(database.alarm(), FakeSettingsRepository(), scope)
        val added = repository.add(alarm)
        database.alarm().insert(alarm.toEntity().apply { rateType = 0 })

        assertEquals(listOf(added), withTimeout(5.seconds) { repository.alarms.first { it.isNotEmpty() } })

        repository.setEnabled(added.id, false)
        withTimeout(5.seconds) { repository.alarms.first { list -> list.none { it.isEnabled } } }
        scope.cancel()
        database.close()
    }

    @Test
    fun turningOffOrDeletingAnAlarm_leavesTheOthersAlone() = runBlocking {
        val database = open()
        val repository = RoomAlarmsRepository(database.alarm(), FakeSettingsRepository(), scope)
        val kept = repository.add(alarm)
        val changed = repository.add(alarm.copy(value = 42f, isAbove = false))

        repository.setEnabled(changed.id, false)
        withTimeout(5.seconds) { repository.alarms.first { it == listOf(kept, changed.copy(isEnabled = false)) } }
        repository.delete(changed.id)
        withTimeout(5.seconds) { repository.alarms.first { it == listOf(kept) } }
        scope.cancel()
        database.close()
    }

    @Test
    fun theMasterSwitch_isASetting_andKeepsTheAlarms() = runBlocking {
        val database = open()
        val settings = FakeSettingsRepository()
        val repository = RoomAlarmsRepository(database.alarm(), settings, scope)
        val added = repository.add(alarm)

        repository.setAlarmsEnabled(false)

        assertFalse(repository.alarmsEnabled.value)
        assertFalse(settings.alarmsEnabled.value)
        withTimeout(5.seconds) { repository.alarms.first { it == listOf(added) } }
        scope.cancel()
        database.close()
    }
}
