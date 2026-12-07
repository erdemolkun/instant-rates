package dynoapps.exchange_rates.alarm

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dynoapps.exchange_rates.notification.NotificationChannels
import javax.inject.Inject

/** Whether a fired alarm can show its notification. */
fun interface AlarmNotificationAccess {
    fun canNotify(): Boolean
}

/**
 * Alarms can notify when the app's notifications are on, which needs the notification permission,
 * and the user hasn't turned off the alarm channel.
 */
class DefaultAlarmNotificationAccess @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlarmNotificationAccess {
    override fun canNotify(): Boolean {
        val notifications = NotificationManagerCompat.from(context)
        if (!notifications.areNotificationsEnabled()) return false
        val channel = notifications.getNotificationChannel(NotificationChannels.ALARM) ?: return true
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }
}
