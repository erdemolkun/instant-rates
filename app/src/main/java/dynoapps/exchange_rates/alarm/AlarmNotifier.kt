package dynoapps.exchange_rates.alarm

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dynoapps.exchange_rates.data.SourcesRepository
import dynoapps.exchange_rates.notification.NotificationHelper
import javax.inject.Inject

/** Tells the user an alarm fired. */
fun interface AlarmNotifier {
    fun notify(triggered: TriggeredAlarm)
}

/** [AlarmNotifier] that shows a system notification. */
class NotificationAlarmNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sourcesRepository: SourcesRepository,
) : AlarmNotifier {
    override fun notify(triggered: TriggeredAlarm) {
        val sourceName = sourcesRepository.source(triggered.alarm.sourceType)?.name.orEmpty()
        NotificationHelper.showTriggeredAlarm(context, triggered, sourceName)
    }
}
