package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.ui.resources.*
import dynoapps.exchange_rates.util.alarmValueText
import org.jetbrains.compose.resources.getString

/** What the notification of an alarm says. [sourceName] is empty for a source that is gone. */
suspend fun TriggeredAlarm.message(sourceName: String): String = getString(
    if (crossedAbove) Res.string.is_above_val else Res.string.is_below_value,
    sourceName,
    alarm.rateType.code ?: alarm.rateType.name,
    alarmValueText(alarm.value, alarm.rateType),
)
