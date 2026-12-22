package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Alarms are stored by id in unchanged Room columns; reading them back must give the same alarm. */
class AlarmMappingTest {

    private val alarm = Alarm(
        id = 7, value = 41.5f, isAbove = false, source = TestSources.YAPIKREDI,
        rateType = RateType.EUR, valueType = ValueType.BUY, isEnabled = false,
    )

    @Test
    fun roundTrip_keepsEveryField() {
        assertEquals(alarm, alarm.toEntity().toAlarm())
    }

    @Test
    fun storesTheIds() {
        val entity = alarm.toEntity()
        assertEquals(TestSources.YAPIKREDI.id, entity.sourceType)
        assertEquals(RateType.EUR.id, entity.rateType)
        assertEquals(ValueType.BUY.id, entity.value_type)
    }

    @Test
    fun noValueType_isStoredAsMinusOne() {
        val entity = alarm.copy(valueType = null).toEntity()
        assertEquals(-1, entity.value_type)
        assertNull(entity.toAlarm()?.valueType)
    }

    @Test
    fun alarmsWithoutValue_orRateType_areLeftOut() {
        assertNull(alarm.toEntity().apply { rateType = 0 }.toAlarm())
        assertNull(alarm.toEntity().apply { value = null }.toAlarm())
    }
}
