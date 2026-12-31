package dynoapps.exchange_rates

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dynoapps.exchange_rates.alarm.AlarmChecker
import dynoapps.exchange_rates.data.RatesRepository
import dynoapps.exchange_rates.desktop.resources.Res
import dynoapps.exchange_rates.desktop.resources.app_icon
import dynoapps.exchange_rates.di.desktopModules
import java.awt.Desktop
import java.awt.desktop.QuitStrategy
import kotlin.system.exitProcess
import org.jetbrains.compose.resources.painterResource
import org.koin.core.context.startKoin

fun main() {
    // Without this ⌘Q ends a Mac app on the spot, before the window's content can save the last rates.
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_QUIT_STRATEGY)) {
        Desktop.getDesktop().setQuitStrategy(QuitStrategy.CLOSE_ALL_WINDOWS)
    }
    val koin = startKoin { modules(desktopModules(appFolder())) }.koin
    // The checker must see every fetch, so it starts before the window can start polling.
    koin.get<AlarmChecker>().start(koin.get<RatesRepository>().rateEvents)

    application(exitProcessOnExit = false) {
        Window(
            onCloseRequest = ::exitApplication,
            // Large enough for the chart next to the rates.
            state = rememberWindowState(size = DpSize(1100.dp, 760.dp)),
            title = koin.get<AppInfo>().name,
            icon = painterResource(Res.drawable.app_icon),
        ) {
            DesktopApp(koin)
        }
    }
    koin.awaitSaved()
    exitProcess(0)
}
