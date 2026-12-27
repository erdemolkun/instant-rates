package dynoapps.exchange_rates.alarm

import co.touchlab.kermit.Logger
import dynoapps.exchange_rates.AppInfo
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.util.launchLogging
import kotlinx.coroutines.CoroutineScope
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter

/** [AlarmNotifier] that shows a notification. iOS shows nothing if the user didn't allow it. */
internal class IosAlarmNotifier(
    private val sourcesRepository: SourcesRepository,
    private val appInfo: AppInfo,
    private val scope: CoroutineScope,
) : AlarmNotifier {

    override fun notify(triggered: TriggeredAlarm) {
        scope.launchLogging(TAG, "Showing an alarm failed") {
            val content = UNMutableNotificationContent()
            content.setTitle(appInfo.name)
            content.setBody(triggered.message(sourcesRepository.source(triggered.alarm.source)?.name.orEmpty()))
            content.setSound(UNNotificationSound.defaultSound)
            // One notification per alarm and direction; a newer one replaces it.
            val id = "${if (triggered.crossedAbove) "increasing" else "decreasing"}-${triggered.alarm.notificationId}"
            UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(
                UNNotificationRequest.requestWithIdentifier(id, content, trigger = null),
            ) { error ->
                if (error != null) Logger.withTag(TAG).e { "Showing an alarm failed: ${error.localizedDescription}" }
            }
        }
    }

    private companion object {
        const val TAG = "AlarmNotifier"
    }
}
