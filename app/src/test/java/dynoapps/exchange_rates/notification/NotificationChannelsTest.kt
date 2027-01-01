package dynoapps.exchange_rates.notification

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class NotificationChannelsTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val manager = app.getSystemService(NotificationManager::class.java)

    @Test
    fun alarmsInterruptTheUser_withSoundAndVibration() {
        NotificationChannels.create(app)

        val channel = manager.getNotificationChannel(NotificationChannels.ALARM)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertNotNull(channel.sound)
        assertTrue(channel.shouldVibrate())
    }

    @Test
    fun theRemovedServicesChannel_isDeleted() {
        manager.createNotificationChannel(NotificationChannel(NotificationChannels.REMOVED_CONNECTION, "Old", NotificationManager.IMPORTANCE_LOW))

        NotificationChannels.create(app)

        assertEquals(listOf(NotificationChannels.ALARM), manager.notificationChannels.map { it.id })
    }
}
