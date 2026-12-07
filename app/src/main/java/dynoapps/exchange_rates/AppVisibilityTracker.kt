package dynoapps.exchange_rates

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.content.ContextCompat
import dynoapps.exchange_rates.alarm.AlarmNotificationAccess
import dynoapps.exchange_rates.alarm.AlarmsRepository
import dynoapps.exchange_rates.data.PollingMode
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.service.RatePollingService
import dynoapps.exchange_rates.time.PollingIntervalManager
import javax.inject.Inject
import timber.log.Timber

/**
 * Tracks whether any activity of the app is visible and switches rate polling between UI mode and
 * background alarm mode.
 *
 * Going to the background is handled in the `onStop` of the last visible activity. That is the
 * visible-to-background transition during which Android 12+ still allows starting a foreground
 * service. It also covers pressing back on the root activity, which on Android 12+ moves the task
 * to the back instead of destroying the activity.
 */
class AppVisibilityTracker @Inject constructor(
    private val ratesRepository: RatesRepository,
    private val alarmsRepository: AlarmsRepository,
    private val notificationAccess: AlarmNotificationAccess,
    private val intervals: PollingIntervalManager,
) : Application.ActivityLifecycleCallbacks {

    private var startedActivities = 0

    override fun onActivityStarted(activity: Activity) {
        startedActivities++
        if (startedActivities == 1) onAppForeground(activity)
    }

    override fun onActivityStopped(activity: Activity) {
        startedActivities = maxOf(0, startedActivities - 1)
        if (startedActivities == 0 && !activity.isChangingConfigurations) onAppBackground(activity)
    }

    private fun onAppForeground(context: Context) {
        context.stopService(Intent(context, RatePollingService::class.java))
        intervals.setAlarmMode(false)
        ratesRepository.setPollingMode(PollingMode.Foreground)
    }

    private fun onAppBackground(context: Context) {
        if (!alarmsRepository.hasAnyActive()) {
            ratesRepository.setPollingMode(PollingMode.Stopped)
            return
        }
        // A fired alarm couldn't alert the user, so background polling would be for nothing. The
        // alarms screen tells the user why.
        if (!notificationAccess.canNotify()) {
            Timber.tag(TAG).i("Alarm notifications are off: not polling in the background")
            ratesRepository.setPollingMode(PollingMode.Stopped)
            return
        }

        intervals.setAlarmMode(true)
        ratesRepository.setPollingMode(PollingMode.AlarmsOnly)
        try {
            ContextCompat.startForegroundService(context, Intent(context, RatePollingService::class.java))
        } catch (e: IllegalStateException) {
            // ForegroundServiceStartNotAllowedException on Android 12+ if the system no longer
            // considers the app as leaving a visible state. Alarms then only fire while open.
            Timber.tag(TAG).e(e, "Starting the polling service failed")
            ratesRepository.setPollingMode(PollingMode.Stopped)
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit

    private companion object {
        const val TAG = "AppVisibilityTracker"
    }
}
