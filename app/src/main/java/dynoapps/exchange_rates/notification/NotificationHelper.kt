package dynoapps.exchange_rates.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dynoapps.exchange_rates.LandingActivity
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.alarm.Alarm
import dynoapps.exchange_rates.alarm.TriggeredAlarm
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.util.Formatter
import dynoapps.exchange_rates.util.RateUtils

object NotificationHelper {
    const val CHANNEL_ID_CONNECTION = "connection"
    const val CHANNEL_ID_ALARM = "alarm"

    fun createConnectionChannelIfNotExists(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID_CONNECTION) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID_CONNECTION,
            context.getString(R.string.connection),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.connection)
            setShowBadge(false)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun createAlarmChannelIfNotExists(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID_ALARM) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID_ALARM,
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
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
                    .build(),
            )
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            group = "alarms"
        }
        manager.createNotificationChannel(channel)
    }

    /** Shows an alarm notification; does nothing if the notification permission was denied. */
    private val onsFormatter = Formatter(3, 0)
    private val rateFormatter = Formatter(5, 1)

    /** Shows the notification for an alarm that fired; [sourceName] is the alarm's source. */
    fun showTriggeredAlarm(context: Context, triggered: TriggeredAlarm, sourceName: String) {
        val alarm = triggered.alarm
        val value = alarm.value ?: return
        val formattedValue = if (alarm.rateType == IRate.ONS) onsFormatter.format(value) else rateFormatter.format(value)
        val message = context.getString(
            if (triggered.crossedAbove) R.string.is_above_val else R.string.is_below_value,
            sourceName,
            RateUtils.rateName(alarm.rateType),
            formattedValue,
        )
        showAlarmNotification(
            context,
            message,
            if (triggered.crossedAbove) "increasing" else "decreasing",
            Alarm.getPushId(alarm),
        )
    }

    fun showAlarmNotification(context: Context, message: String, category: String, id: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        createAlarmChannelIfNotExists(context)

        val pushIntent = Intent(context, LandingActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            pushIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_ALARM)
            .setSmallIcon(R.drawable.ic_add_alarm_white_24dp)
            .setLargeIcon(BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher))
            .setContentTitle(context.getString(R.string.app_name))
            .setDefaults(Notification.DEFAULT_SOUND or Notification.DEFAULT_VIBRATE or Notification.DEFAULT_LIGHTS)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setColor(ContextCompat.getColor(context, R.color.colorPrimary))
            .setContentIntent(pendingIntent)
            .setContentText(message)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(category, id, notification)
    }
}
