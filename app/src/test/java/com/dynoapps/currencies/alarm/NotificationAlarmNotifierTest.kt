package com.dynoapps.currencies.alarm

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import androidx.test.core.app.ApplicationProvider
import com.dynoapps.currencies.MainActivity
import com.dynoapps.currencies.TestData
import com.dynoapps.currencies.TestSources
import com.dynoapps.currencies.data.SourceType
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.notification.NotificationChannels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What the user sees when an alarm fires, and what tapping it does. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class NotificationAlarmNotifierTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val notifier = NotificationAlarmNotifier(app, TestData.FakeSourcesRepository(listOf(TestData.altinIn, TestData.yapiKredi)))

    @Before
    fun setUp() {
        NotificationChannels.create(app)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun fire(source: SourceType = TestSources.ALTININ, rateType: RateType = RateType.USD, value: Float = 50f, isAbove: Boolean = true) {
        val alarm = TestData.alarm(1, source, rateType, value, isAbove)
        notifier.notify(TriggeredAlarm(alarm, crossedAbove = isAbove))
    }

    private fun shown(): List<Notification> = manager.activeNotifications.map { it.notification }

    private val Notification.text: String get() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    @Test
    fun theNotification_saysWhichRateCrossedWhichValue_andInWhichDirection() {
        fire(value = 50.5f, isAbove = true)
        val above = shown().single().text
        manager.cancelAll()
        fire(value = 50.5f, isAbove = false)
        val below = shown().single().text

        for (text in listOf(above, below)) {
            assertTrue(text, "Altın.in USD" in text)
            assertTrue(text, Regex("50[.,]5") in text)
        }
        assertNotEquals(above, below)
    }

    @Test
    fun theNotification_usesTheAlarmChannel_andGoesAwayWhenTapped() {
        fire()

        val notification = shown().single()
        assertEquals(NotificationChannels.ALARM, notification.channelId)
        assertTrue(notification.flags and Notification.FLAG_AUTO_CANCEL != 0)
    }

    @Test
    fun tappingIt_opensTheAlarms() {
        fire()

        val tap = shadowOf(shown().single().contentIntent)
        assertTrue(tap.isActivity)
        assertEquals(MainActivity.ACTION_OPEN_ALARMS, tap.savedIntent.action)
        assertEquals(MainActivity::class.java.name, tap.savedIntent.component?.className)
        // Other apps must not be able to change where it leads.
        assertTrue(tap.flags and PendingIntent.FLAG_IMMUTABLE != 0)
    }

    @Test
    fun differentSourcesRatesAndDirections_haveNotificationsOfTheirOwn() {
        fire()
        fire(source = TestSources.YAPIKREDI)
        fire(rateType = RateType.EUR)
        fire(isAbove = false)

        assertEquals(4, shown().size)
    }

    @Test
    fun theSameRateCrossingAgain_replacesItsNotification() {
        fire(value = 50f)
        fire(value = 51f)

        assertTrue("51" in shown().single().text)
    }

    @Test
    fun aSourceTheServerNoLongerLists_stillGetsANotification() {
        fire(source = TestSources.TCMB)

        assertTrue("USD" in shown().single().text)
    }

    @Test
    fun withoutPermission_nothingIsShown() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        fire()

        assertTrue(shown().isEmpty())
    }
}
