package dynoapps.exchange_rates

import android.app.Activity
import android.app.Application
import android.os.Bundle
import dynoapps.exchange_rates.data.RatesRepository
import javax.inject.Inject

/**
 * Polls the rate sources only while one of the app's activities is resumed: polling starts when
 * the first one resumes and stops when the last one pauses. Nothing polls in the background;
 * alarms are checked against the rates fetched while the app is open.
 *
 * A configuration change pauses and recreates the activity, so polling keeps running through it.
 */
class ResumedPollingTracker @Inject constructor(
    private val ratesRepository: RatesRepository,
) : Application.ActivityLifecycleCallbacks {

    private var resumedActivities = 0

    override fun onActivityResumed(activity: Activity) {
        resumedActivities++
        ratesRepository.setPolling(true)
    }

    override fun onActivityPaused(activity: Activity) {
        resumedActivities = maxOf(0, resumedActivities - 1)
        if (resumedActivities == 0 && !activity.isChangingConfigurations) ratesRepository.setPolling(false)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}
