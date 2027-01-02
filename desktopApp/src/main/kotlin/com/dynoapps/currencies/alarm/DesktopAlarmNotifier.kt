package com.dynoapps.currencies.alarm

import co.touchlab.kermit.Logger
import com.dynoapps.currencies.AppInfo
import com.dynoapps.currencies.data.SourcesRepository
import com.dynoapps.currencies.util.launchLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

/**
 * [AlarmNotifier] that shows a notification with the system's own command, because Java can't without an icon in
 * the menu bar. On a Mac the notification comes from the Script Editor, until the app is a package of its own.
 */
internal class DesktopAlarmNotifier(
    private val sourcesRepository: SourcesRepository,
    private val appInfo: AppInfo,
    private val scope: CoroutineScope,
    private val osName: String = System.getProperty("os.name"),
    private val run: (List<String>) -> Unit = ::runCommand,
) : AlarmNotifier {

    override fun notify(triggered: TriggeredAlarm) {
        scope.launchLogging(TAG, "Showing an alarm failed") {
            val message = triggered.message(sourcesRepository.source(triggered.alarm.source)?.name.orEmpty())
            val command = notificationCommand(osName, appInfo.name, message)
            withContext(Dispatchers.IO) { run(command) }
        }
    }

    companion object {
        private const val TAG = "AlarmNotifier"

        /** The command that shows a notification. The texts are arguments of their own, never part of a script. */
        fun notificationCommand(osName: String, title: String, message: String): List<String> =
            if (osName.startsWith("Mac")) {
                listOf(
                    "osascript",
                    "-e", "on run {message, title}",
                    "-e", "display notification message with title title sound name \"default\"",
                    "-e", "end run",
                    message, title,
                )
            } else {
                listOf("notify-send", title, message)
            }

        private fun runCommand(command: List<String>) {
            val exitCode = ProcessBuilder(command).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start().waitFor()
            if (exitCode != 0) Logger.withTag(TAG).e { "${command.first()} ended with $exitCode" }
        }
    }
}

/** A program can't see whether the user turned its notifications off, so this never claims that they are. */
internal object DesktopAlarmNotificationAccess : AlarmNotificationAccess {
    override val canNotify = MutableStateFlow(true)
    override fun refresh() = Unit
}
