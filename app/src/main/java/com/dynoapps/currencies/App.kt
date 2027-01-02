package com.dynoapps.currencies

import android.app.Application
import android.os.StrictMode
import co.touchlab.kermit.Logger
import com.dynoapps.currencies.alarm.AlarmChecker
import com.dynoapps.currencies.data.RatesRepository
import com.dynoapps.currencies.di.appModules
import com.dynoapps.currencies.notification.NotificationChannels
import com.dynoapps.currencies.ui.resources.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class App : Application() {

    override fun onCreate() {
        if (BuildConfig.DEBUG) {
            // Logs disk and network access on the main thread, leaked closeables and the like.
            StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
            StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build())
        } else {
            // Kermit logs to Logcat by itself; release builds log nothing.
            Logger.setLogWriters(emptyList())
        }
        super.onCreate()
        // The first text a screen shows loads all that texts and icons need. Off the main thread, that
        // is usually done by the time the first screen draws.
        CoroutineScope(Dispatchers.Default).launch { getString(Res.string.sources_loading) }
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
