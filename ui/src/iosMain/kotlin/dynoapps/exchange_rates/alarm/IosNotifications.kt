package dynoapps.exchange_rates.alarm

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** The permission to show alarm notifications, and what happens when one shows or is tapped. */
internal object IosNotifications : AlarmNotificationAccess {

    private val center = UNUserNotificationCenter.currentNotificationCenter()

    // iOS answers later. Until then, don't claim that notifications are off.
    private val _canNotify = MutableStateFlow(true)
    override val canNotify: StateFlow<Boolean> = _canNotify.asStateFlow()

    private val _tapped = MutableStateFlow(false)

    /** Whether the user tapped a notification, until [onTapHandled]. */
    val tapped: StateFlow<Boolean> = _tapped.asStateFlow()

    // The center doesn't keep its delegate alive.
    private val delegate = object : NSObject(), UNUserNotificationCenterDelegateProtocol {

        // Alarms only fire while the app is open, when iOS doesn't show notifications unless asked to.
        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            willPresentNotification: UNNotification,
            withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
        ) {
            withCompletionHandler(
                UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound,
            )
        }

        override fun userNotificationCenter(
            center: UNUserNotificationCenter,
            didReceiveNotificationResponse: UNNotificationResponse,
            withCompletionHandler: () -> Unit,
        ) {
            _tapped.value = true
            withCompletionHandler()
        }
    }

    /** Call it at app start: a tap may have started the app. */
    fun start() {
        center.delegate = delegate
        refresh()
    }

    fun onTapHandled() {
        _tapped.value = false
    }

    override fun refresh() {
        center.getNotificationSettingsWithCompletionHandler { settings ->
            _canNotify.value = settings?.authorizationStatus == UNAuthorizationStatusAuthorized
        }
    }

    /** Asks for the permission. iOS asks the user only the first time. */
    fun request() {
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { _, _ -> refresh() }
    }

    /** Asks for the permission, or opens the app's notification settings if the user was asked before. */
    fun turnOn() {
        center.getNotificationSettingsWithCompletionHandler { settings ->
            if (settings?.authorizationStatus == UNAuthorizationStatusNotDetermined) {
                request()
            } else {
                dispatch_async(dispatch_get_main_queue()) {
                    val url = NSURL.URLWithString(UIApplicationOpenNotificationSettingsURLString) ?: return@dispatch_async
                    UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
                }
            }
        }
    }
}
