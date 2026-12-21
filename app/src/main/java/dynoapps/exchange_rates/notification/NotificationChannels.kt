package dynoapps.exchange_rates.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import dynoapps.exchange_rates.R

/** The app's notification channels. [create] makes sure they exist; the app calls it at start. */
object NotificationChannels {
    /** The removed background polling service's channel, deleted on phones that still have it. */
    internal const val REMOVED_CONNECTION = "connection"

    /** Alarms that fired. */
    const val ALARM = "alarm"

    /** The group of [ALARM]; it must exist before the channel is created. */
    private const val ALARM_GROUP = "alarms"

    fun create(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        // Creating an existing group or channel only updates its name and description.
        manager.createNotificationChannelGroup(NotificationChannelGroup(ALARM_GROUP, context.getString(R.string.alarms)))
        manager.createNotificationChannel(alarmChannel(context))
        manager.deleteNotificationChannel(REMOVED_CONNECTION)
    }

    private fun alarmChannel(context: Context) = NotificationChannel(
        ALARM,
        context.getString(R.string.alarms),
        NotificationManager.IMPORTANCE_HIGH,
    ).apply {
        description = context.getString(R.string.alarm_notifications)
        enableLights(true)
        enableVibration(true)
        setShowBadge(true)
        setSound(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
            AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .build(),
        )
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        group = ALARM_GROUP
    }
}
