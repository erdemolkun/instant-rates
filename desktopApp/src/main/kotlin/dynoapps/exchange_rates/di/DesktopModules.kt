package dynoapps.exchange_rates.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import dynoapps.exchange_rates.AppDatabase
import dynoapps.exchange_rates.AppInfo
import dynoapps.exchange_rates.alarm.AlarmNotificationAccess
import dynoapps.exchange_rates.alarm.AlarmNotifier
import dynoapps.exchange_rates.alarm.DesktopAlarmNotificationAccess
import dynoapps.exchange_rates.alarm.DesktopAlarmNotifier
import dynoapps.exchange_rates.desktop.resources.Res
import dynoapps.exchange_rates.desktop.resources.app_name
import dynoapps.exchange_rates.openAppDatabase
import dynoapps.exchange_rates.time.intervalLabel
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath
import org.jetbrains.compose.resources.getString
import org.koin.core.module.Module
import org.koin.dsl.module

/** The whole dependency graph of the desktop app, which keeps its files in [folder]. */
internal fun desktopModules(folder: File): List<Module> = commonModules + desktopModule(folder)

/** What [commonModules] need from a computer. */
private fun desktopModule(folder: File) = module {

    // build.gradle.kts passes the version and the server's address.
    single<AppInfo> {
        AppInfo(
            name = runBlocking { getString(Res.string.app_name) },
            version = System.getProperty("app.version").orEmpty(),
            ratesServerUrl = System.getProperty("rates.server.url").orEmpty(),
        )
    }

    single<AppDatabase> { openAppDatabase(File(folder.apply { mkdirs() }, "alarms.db").path) }

    single<DataStore<Preferences>> {
        PreferenceDataStoreFactory.createWithPath { File(folder, "settings.preferences_pb").toOkioPath() }
    }

    single<HttpClient> {
        HttpClient(OkHttp) {
            engine {
                config {
                    // Short: the server is polled again soon.
                    connectTimeout(8.seconds)
                    readTimeout(8.seconds)
                }
            }
        }
    }

    // The time of day, because System.nanoTime stands still while a Mac sleeps.
    single<ElapsedTime> { ElapsedTime(System::currentTimeMillis) }

    single<IntervalLabels> { IntervalLabels { it.intervalLabel() } }

    factory<AlarmNotifier> { DesktopAlarmNotifier(get(), get(), get(ApplicationScope)) }

    single<AlarmNotificationAccess> { DesktopAlarmNotificationAccess }
}
