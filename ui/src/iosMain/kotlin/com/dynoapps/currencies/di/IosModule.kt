package com.dynoapps.currencies.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.dynoapps.currencies.AppDatabase
import com.dynoapps.currencies.AppInfo
import com.dynoapps.currencies.alarm.AlarmNotificationAccess
import com.dynoapps.currencies.alarm.AlarmNotifier
import com.dynoapps.currencies.alarm.IosAlarmNotifier
import com.dynoapps.currencies.alarm.IosNotifications
import com.dynoapps.currencies.openAppDatabase
import com.dynoapps.currencies.time.intervalLabel
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.posix.CLOCK_MONOTONIC
import platform.posix.clock_gettime_nsec_np

/** The whole dependency graph of the iOS app. */
internal val iosModules: List<Module>
    get() = commonModules + iosModule

/** What [commonModules] need from iOS. */
private val iosModule = module {

    // From Info.plist, where the name is in the device's language.
    single<AppInfo> {
        fun info(key: String) = NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String ?: ""
        AppInfo(
            name = info("CFBundleDisplayName"),
            version = info("CFBundleShortVersionString"),
            ratesServerUrl = info("RatesServerUrl"),
        )
    }

    single<AppDatabase> { openAppDatabase("${appFolder()}/alarms.db") }

    single<DataStore<Preferences>> {
        PreferenceDataStoreFactory.createWithPath { "${appFolder()}/settings.preferences_pb".toPath() }
    }

    // Apple's own networking.
    single<HttpClient> {
        HttpClient(Darwin) {
            engine {
                // Short: the server is polled again soon.
                configureRequest { setTimeoutInterval(8.0) }
            }
        }
    }

    // Apple's monotonic clock counts while the phone sleeps.
    single<ElapsedTime> {
        @OptIn(ExperimentalForeignApi::class)
        ElapsedTime { (clock_gettime_nsec_np(CLOCK_MONOTONIC.toUInt()) / 1_000_000u).toLong() }
    }

    single<IntervalLabels> { IntervalLabels { it.intervalLabel() } }

    factory<AlarmNotifier> { IosAlarmNotifier(get(), get(), get(ApplicationScope)) }

    single<AlarmNotificationAccess> { IosNotifications }
}

/** Where the app keeps its files; the user doesn't see them, and they are backed up. */
@OptIn(ExperimentalForeignApi::class)
private fun appFolder(): String = checkNotNull(
    NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )?.path,
) { "No folder for the app's files" }
