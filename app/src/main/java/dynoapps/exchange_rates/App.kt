package dynoapps.exchange_rates

import android.app.Application
import android.content.Context
import dagger.hilt.android.HiltAndroidApp
import dynoapps.exchange_rates.alarm.AlarmChecker
import dynoapps.exchange_rates.data.RatesRepository
import javax.inject.Inject
import timber.log.Timber

@HiltAndroidApp
class App : Application() {

    @Inject lateinit var alarmChecker: AlarmChecker

    @Inject lateinit var ratesRepository: RatesRepository

    @Inject lateinit var visibilityTracker: AppVisibilityTracker

    override fun onCreate() {
        // Set before Hilt injects: some singletons read settings through context() as they're built.
        instance = this
        // Release builds plant no tree, so they log nothing.
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        super.onCreate()
        // Injecting the checker also creates the alarms repository, which starts observing the
        // alarms now, so their list is current before the app can first go to the background and
        // decide whether to start the polling service. The checker must see every fetch, so it
        // starts before any screen can start polling.
        alarmChecker.start(ratesRepository.rateEvents)
        registerActivityLifecycleCallbacks(visibilityTracker)
    }

    companion object {
        private lateinit var instance: App

        // TODO: remove once settings move to DataStore; the formatting and settings helpers still
        //  use it.
        fun context(): Context = instance.applicationContext
    }
}
