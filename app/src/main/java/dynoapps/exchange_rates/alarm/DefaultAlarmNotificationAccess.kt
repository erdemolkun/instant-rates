package dynoapps.exchange_rates.alarm

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import dynoapps.exchange_rates.notification.NotificationChannels
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Alarms can notify when the app's notifications are on, which needs the notification permission,
 * and the user hasn't turned off the alarm channel.
 */
class DefaultAlarmNotificationAccess(
    private val context: Context,
) : AlarmNotificationAccess {

    private val _canNotify = MutableStateFlow(check())
    override val canNotify: StateFlow<Boolean> = _canNotify.asStateFlow()

    override fun refresh() {
        _canNotify.value = check()
    }

    private fun check(): Boolean {
        val notifications = NotificationManagerCompat.from(context)
        if (!notifications.areNotificationsEnabled()) return false
        val channel = notifications.getNotificationChannel(NotificationChannels.ALARM) ?: return true
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }
}
