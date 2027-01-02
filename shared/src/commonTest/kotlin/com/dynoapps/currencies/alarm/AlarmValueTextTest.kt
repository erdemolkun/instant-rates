package com.dynoapps.currencies.alarm

import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.util.alarmValueText
import kotlin.test.Test
import kotlin.test.assertEquals

class AlarmValueTextTest {

    private val turkish = "tr-TR"

    @Test
    fun currencies_showUpToFiveDecimals() {
        assertEquals("41,8", alarmValueText(41.8f, RateType.USD, turkish))
        assertEquals("41,85237", alarmValueText(41.852371f, RateType.USD, turkish))
    }

    @Test
    fun ounceGold_showsUpToThreeDecimals() {
        assertEquals("3.733", alarmValueText(3733f, RateType.ONS, turkish))
        assertEquals("3.733,414", alarmValueText(3733.4142f, RateType.ONS, turkish))
    }
}
