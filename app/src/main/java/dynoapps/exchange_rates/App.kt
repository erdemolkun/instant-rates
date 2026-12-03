package dynoapps.exchange_rates

import android.app.Application
import android.content.Context
import dynoapps.exchange_rates.alarm.AlarmsRepository
import timber.log.Timber

class App : Application() {

    /** The app's long-lived objects. Set first thing in [onCreate]. */
    lateinit var container: AppContainer
        private set

    // TODO(part 4 of docs/plans/repositories-and-stateflow.md): remove once every caller gets the
    //  repository through its constructor.
    fun provideAlarmsRepository(): AlarmsRepository = container.alarmsRepository

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer(this)
        // Release builds plant no tree, so they log nothing.
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        // Start observing the alarms now, so their list is current before the app can first go to
        // the background and decide whether to start the polling service.
        container.alarmsRepository
        registerActivityLifecycleCallbacks(AppVisibilityTracker())
    }

    companion object {
        private lateinit var instance: App

        fun getInstance(): App = instance

        fun context(): Context = instance.applicationContext
    }
}
