package dynoapps.exchange_rates.notification

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** The app creates its channels at start; a mistake there would crash every launch. */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 28)
class NotificationChannelsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Test
    fun createsTheChannels_andCanRunAgain() {
        NotificationChannels.create(context)
        NotificationChannels.create(context)

        assertNotNull(manager.getNotificationChannel(NotificationChannels.CONNECTION))
        val alarm = manager.getNotificationChannel(NotificationChannels.ALARM)
        assertNotNull(alarm)
        assertNotNull("The alarm channel's group exists", manager.getNotificationChannelGroup(alarm.group))
        assertEquals(NotificationManager.IMPORTANCE_HIGH, alarm.importance)
    }
}
