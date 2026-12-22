package dynoapps.exchange_rates

import android.app.Activity
import android.app.Application
import android.os.Bundle
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.data.SourcesRepository
import javax.inject.Inject

/**
 * Polls the rate sources, and keeps their list up to date, only while one of the app's activities is resumed: polling starts when
 * the first one resumes and stops when the last one pauses. Nothing polls in the background;
 * alarms are checked against the rates fetched while the app is open.
 *
 * A configuration change pauses and recreates the activity, so polling keeps running through it.
 */
class ResumedPollingTracker @Inject constructor(
    private val ratesRepository: RatesRepository,
    private val sourcesRepository: SourcesRepository,
) : Application.ActivityLifecycleCallbacks {

    private var resumedActivities = 0

    override fun onActivityResumed(activity: Activity) {
        resumedActivities++
        // The list of sources first: without it there is nothing to poll.
        sourcesRepository.setUpdating(true)
        ratesRepository.setPolling(true)
    }

    override fun onActivityPaused(activity: Activity) {
        resumedActivities = maxOf(0, resumedActivities - 1)
        if (resumedActivities == 0 && !activity.isChangingConfigurations) {
            sourcesRepository.setUpdating(false)
            ratesRepository.setPolling(false)
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}
