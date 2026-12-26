package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import kotlinx.coroutines.flow.MutableStateFlow

/** Test doubles and data for alarms; the others are in the testing module. */
object AlarmTestData {

    fun alarm(
        id: Long,
        source: SourceType,
        rateType: RateType,
        value: Float,
        isAbove: Boolean,
        isEnabled: Boolean = true,
        valueType: ValueType? = null,
    ) = Alarm(id, value, isAbove, source, rateType, valueType, isEnabled)

    /** In-memory [AlarmsRepository]: writes change [alarms] as the database would. */
    class FakeAlarmsRepository(initial: List<Alarm>) : AlarmsRepository {
        override val alarms = MutableStateFlow(initial)
        override val alarmsEnabled = MutableStateFlow(true)
        private var nextId = 100L

        override suspend fun add(alarm: Alarm): Alarm =
            alarm.copy(id = nextId++).also { alarms.value = alarms.value + it }

        override suspend fun delete(id: Long) {
            alarms.value = alarms.value.filterNot { it.id == id }
        }

        override suspend fun setEnabled(id: Long, enabled: Boolean) {
            alarms.value = alarms.value.map { if (it.id == id) it.copy(isEnabled = enabled) else it }
        }

        override fun setAlarmsEnabled(enabled: Boolean) {
            alarmsEnabled.value = enabled
        }
    }
}
