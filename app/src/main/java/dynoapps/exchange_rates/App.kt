package dynoapps.exchange_rates

import android.app.Application
import android.content.Context
import timber.log.Timber

class App : Application() {

    /** The app's long-lived objects. Set first thing in [onCreate]. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer(this)
        // Release builds plant no tree, so they log nothing.
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        // Start observing the alarms now, so their list is current before the app can first go to
        // the background and decide whether to start the polling service. Starting the alarm
        // checker also creates the rates repository, so the checker sees every fetch.
        container.alarmsRepository
        container.alarmChecker
        registerActivityLifecycleCallbacks(AppVisibilityTracker(container))
    }

    companion object {
        private lateinit var instance: App

        fun context(): Context = instance.applicationContext
    }
}

/**
 * The app's [AppContainer], for entry points the system creates (activities, services), which hand
 * its objects to everything else through constructors.
 */
val Context.appContainer: AppContainer
    get() = (applicationContext as App).container
