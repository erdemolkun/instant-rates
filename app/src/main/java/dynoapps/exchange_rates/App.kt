package dynoapps.exchange_rates

import android.app.Application
import android.os.StrictMode
import dagger.hilt.android.HiltAndroidApp
import dynoapps.exchange_rates.alarm.AlarmChecker
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.notification.NotificationChannels
import javax.inject.Inject
import timber.log.Timber

@HiltAndroidApp
class App : Application() {

    @Inject lateinit var alarmChecker: AlarmChecker

    @Inject lateinit var ratesRepository: RatesRepository

    @Inject lateinit var visibilityTracker: AppVisibilityTracker

    override fun onCreate() {
        if (BuildConfig.DEBUG) {
            // Release builds plant no tree, so they log nothing.
            Timber.plant(Timber.DebugTree())
            // Logs disk and network access on the main thread, leaked closeables and the like.
            StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
            StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build())
        }
        super.onCreate()
        NotificationChannels.create(this)
        // Injecting the checker also creates the alarms repository, which starts observing the
        // alarms now, so their list is current before the app can first go to the background and
        // decide whether to start the polling service. The checker must see every fetch, so it
        // starts before any screen can start polling.
        alarmChecker.start(ratesRepository.rateEvents)
        registerActivityLifecycleCallbacks(visibilityTracker)
    }
}
