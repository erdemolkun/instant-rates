package dynoapps.exchange_rates.notification

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** The app creates its channels at start; a mistake there would crash every launch. */
@RunWith(AndroidJUnit4::class)
class NotificationChannelsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Test
    fun createsTheChannels_andCanRunAgain() {
        NotificationChannels.create(context)
        NotificationChannels.create(context)

        assertNull(manager.getNotificationChannel(NotificationChannels.REMOVED_CONNECTION))
        val alarm = manager.getNotificationChannel(NotificationChannels.ALARM)
        assertNotNull(alarm)
        assertNotNull("The alarm channel's group exists", manager.getNotificationChannelGroup(alarm.group))
        assertEquals(NotificationManager.IMPORTANCE_HIGH, alarm.importance)
    }
}
