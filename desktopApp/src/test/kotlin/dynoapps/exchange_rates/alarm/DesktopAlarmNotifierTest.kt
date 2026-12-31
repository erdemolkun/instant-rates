package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.AppInfo
import dynoapps.exchange_rates.TestData
import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.model.rates.RateType
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking

class DesktopAlarmNotifierTest {

    @Test
    fun aFiredAlarm_showsItsSourceAndValue() {
        val commands = mutableListOf<List<String>>()
        val scope = CoroutineScope(Dispatchers.Unconfined + Job())
        val notifier = DesktopAlarmNotifier(
            TestData.FakeSourcesRepository(listOf(TestData.altinIn)), AppInfo("Rates", "1", ""), scope, "Linux", commands::add,
        )
        val alarm = TestData.alarm(1, TestSources.ALTININ, RateType.USD, 50f, isAbove = true)

        notifier.notify(TriggeredAlarm(alarm, crossedAbove = true))
        runBlocking { scope.coroutineContext.job.children.forEach { it.join() } }

        val (command, title, message) = commands.single()
        assertEquals(listOf("notify-send", "Rates"), listOf(command, title))
        assertContains(message, "Altın.in USD")
    }

    @Test
    fun onAMac_theTextsAreArguments_notPartOfTheScript() {
        val text = "\" & (do shell script \"id\") & \""
        val command = DesktopAlarmNotifier.notificationCommand("Mac OS X", title = "Rates", message = text)

        assertEquals("osascript", command.first())
        assertEquals(listOf(text, "Rates"), command.takeLast(2))
        assertEquals(1, command.count { "do shell script" in it })
    }
}
