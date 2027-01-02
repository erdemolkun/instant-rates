package com.dynoapps.currencies.alarm

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AlarmInputTest {

    @Test
    fun acceptsEmptyTextAndValuesInRangeWithUpToFourDecimals() {
        listOf("", "1", "38", "38.", "38.1234", "38,1234", "10000").forEach {
            assertTrue(isAcceptableAlarmInput(it), "\"$it\" should be accepted")
        }
    }

    @Test
    fun rejectsTooManyDecimalsExtraSeparatorsLettersAndOutofrangeValues() {
        listOf("38.12345", "3.8.1", "38,1.2", "abc", "-5", "0", "0.5", "10000.5", "20000").forEach {
            assertFalse(isAcceptableAlarmInput(it), "\"$it\" should be rejected")
        }
    }

    @Test
    fun parsesEitherSeparatorAsTheDecimalOne() {
        assertEquals(38.5f, parseAlarmInput("38,5"))
        assertEquals(38.5f, parseAlarmInput("38.5"))
        assertEquals(38f, parseAlarmInput("38."))
    }

    @Test
    fun formatsPrefilledValuesAsPlainTextTheFieldAccepts() {
        assertEquals("38.1235", alarmInputText(38.12349f))
        assertEquals("2650.12", alarmInputText(2650.12f))
        assertEquals("40", alarmInputText(40f))
        // An exact half is rounded up, also over a run of nines.
        assertEquals("1.0313", alarmInputText(1.03125f))
        assertEquals("2", alarmInputText(1.99999f))
        assertEquals("0.05", alarmInputText(0.05f))
        assertTrue(isAcceptableAlarmInput(alarmInputText(2650.12f)))
    }
}
