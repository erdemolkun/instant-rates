package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.di.ApplicationScope
import dynoapps.exchange_rates.event.RatesEvent
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.model.rates.rateOf
import dynoapps.exchange_rates.util.launchLogging
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow

/** An alarm whose value the rate just crossed. */
data class TriggeredAlarm(val alarm: Alarm, val crossedAbove: Boolean)

/**
 * Fires price alarms. It compares every fetch with the previous fetch from the same source, and an
 * enabled alarm fires when the rate crosses its value in the alarm's direction. A fired alarm is
 * deleted and passed to [notifier]. Nothing fires while the master switch is off.
 */
@Singleton
class AlarmChecker @Inject constructor(
    private val alarmsRepository: AlarmsRepository,
    @ApplicationScope private val scope: CoroutineScope,
    private val notifier: AlarmNotifier,
) {

    /** The previous fetch per source type. */
    private val previous = HashMap<SourceType, RatesEvent>()

    /** Checks every event from [events], in [scope], until the scope is cancelled. */
    fun start(events: Flow<RatesEvent>): Job =
        scope.launchLogging(TAG, "Checking alarms failed") { events.collect(::check) }

    /** Checks one fetch against the previous one from the same source. */
    fun check(event: RatesEvent) {
        val old = previous.put(event.source, event) ?: return
        if (!alarmsRepository.alarmsEnabled.value) return

        for (alarm in alarmsRepository.alarms.value) {
            if (alarm.source != event.source || !alarm.isEnabled) continue
            val alarmValue = alarm.value
            val current = event.rates.rateOf(alarm.rateType) ?: continue
            val before = old.rates.rateOf(alarm.rateType) ?: continue

            // Buy/sell alarms without a chosen value compare the selling price.
            val valueType = alarm.valueType ?: ValueType.SELL
            val valueNow = current.value(valueType)
            val valueBefore = before.value(valueType)
            val crossedAbove = alarm.isAbove && valueNow > alarmValue && valueBefore <= alarmValue
            val crossedBelow = !alarm.isAbove && valueNow < alarmValue && valueBefore >= alarmValue
            if (!crossedAbove && !crossedBelow) continue

            scope.launchLogging(TAG, "Deleting alarm failed") { alarmsRepository.delete(alarm.id) }
            notifier.notify(TriggeredAlarm(alarm, crossedAbove))
        }
    }

    private companion object {
        const val TAG = "AlarmChecker"
    }
}
