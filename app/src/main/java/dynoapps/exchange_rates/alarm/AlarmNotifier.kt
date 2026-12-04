package dynoapps.exchange_rates.alarm

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dynoapps.exchange_rates.LandingActivity
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.model.rates.rateName
import dynoapps.exchange_rates.notification.NotificationChannels
import dynoapps.exchange_rates.util.Formatter
import java.util.Locale
import javax.inject.Inject

/** Tells the user an alarm fired. */
fun interface AlarmNotifier {
    fun notify(triggered: TriggeredAlarm)
}

/**
 * [AlarmNotifier] that shows a system notification, which opens the app. Shows nothing if the
 * notification permission was denied.
 */
class NotificationAlarmNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sourcesRepository: SourcesRepository,
) : AlarmNotifier {

    override fun notify(triggered: TriggeredAlarm) {
        val alarm = triggered.alarm
        val value = alarm.value ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val message = context.getString(
            if (triggered.crossedAbove) R.string.is_above_val else R.string.is_below_value,
            sourcesRepository.source(alarm.sourceType)?.name.orEmpty(),
            rateName(alarm.rateType),
            alarmValueText(value, alarm.rateType),
        )
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, LandingActivity::class.java).setFlags(Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.ALARM)
            .setSmallIcon(R.drawable.ic_add_alarm_white_24dp)
            .setLargeIcon(BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher))
            .setContentTitle(context.getString(R.string.app_name))
            .setDefaults(Notification.DEFAULT_SOUND or Notification.DEFAULT_VIBRATE or Notification.DEFAULT_LIGHTS)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setColor(ContextCompat.getColor(context, R.color.colorPrimary))
            .setContentIntent(openApp)
            .setContentText(message)
            .setAutoCancel(true)
            .build()
        // One notification per alarm and direction; a newer one replaces it.
        val tag = if (triggered.crossedAbove) "increasing" else "decreasing"
        NotificationManagerCompat.from(context).notify(tag, Alarm.getPushId(alarm), notification)
    }

    internal companion object {
        /** The alarm's value as the notification shows it: ounce gold to 3 decimals, others to 5. */
        fun alarmValueText(value: Float, rateType: Int, locale: Locale = Locale.getDefault()): String =
            if (rateType == IRate.ONS) {
                Formatter(3, 0, locale).format(value)
            } else {
                Formatter(5, 1, locale).format(value)
            }
    }
}
