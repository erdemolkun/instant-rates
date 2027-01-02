package com.dynoapps.currencies.alarm

import android.app.Application
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.dynoapps.currencies.notification.NotificationChannels
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** When the alarms screen has to say that alarms can't alert the user. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class DefaultAlarmNotificationAccessTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val access = DefaultAlarmNotificationAccess(app)

    @Test
    fun canNotify_untilTheUserTurnsNotificationsOff() {
        assertTrue(access.canNotify.value)

        shadowOf(manager).setNotificationsEnabled(false)
        // Only a refresh looks again, such as when the user comes back from the system's settings.
        assertTrue(access.canNotify.value)
        access.refresh()
        assertFalse(access.canNotify.value)
    }

    @Test
    fun cannotNotify_whenOnlyTheAlarmChannelIsOff() {
        NotificationChannels.create(app)
        access.refresh()
        assertTrue(access.canNotify.value)

        manager.getNotificationChannel(NotificationChannels.ALARM).importance = NotificationManager.IMPORTANCE_NONE
        access.refresh()
        assertFalse(access.canNotify.value)
    }
}
