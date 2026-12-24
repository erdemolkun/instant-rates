package dynoapps.exchange_rates

import android.app.Application
import android.os.StrictMode
import dynoapps.exchange_rates.alarm.AlarmChecker
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.di.appModules
import dynoapps.exchange_rates.notification.NotificationChannels
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import timber.log.Timber

class App : Application() {

    override fun onCreate() {
        if (BuildConfig.DEBUG) {
            // Release builds plant no tree, so they log nothing.
            Timber.plant(Timber.DebugTree())
            // Logs disk and network access on the main thread, leaked closeables and the like.
            StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
            StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build())
        }
        super.onCreate()
        val koin = startKoin {
            androidContext(this@App)
            modules(appModules)
        }.koin
        NotificationChannels.create(this)
        // The checker must see every fetch, so it starts before any screen can start polling.
        koin.get<AlarmChecker>().start(koin.get<RatesRepository>().rateEvents)
        registerActivityLifecycleCallbacks(koin.get<ResumedPollingTracker>())
    }
}
