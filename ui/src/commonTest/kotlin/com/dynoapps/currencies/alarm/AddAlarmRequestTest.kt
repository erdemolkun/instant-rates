package com.dynoapps.currencies.alarm

import androidx.compose.runtime.saveable.SaverScope
import com.dynoapps.currencies.TestSources
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.model.rates.ValueType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AddAlarmRequestTest {

    private fun AddAlarmRequest?.saveAndRestore(): AddAlarmRequest? {
        val scope = SaverScope { true }
        val saved = with(AddAlarmRequest.Saver) { scope.save(this@saveAndRestore) } ?: return null
        return AddAlarmRequest.Saver.restore(saved)
    }

    @Test
    fun openDialog_survivesProcessDeath() {
        val request = AddAlarmRequest(TestSources.YAPIKREDI, RateType.EUR, ValueType.SELL, defaultValue = 55.25f)
        assertEquals(request, request.saveAndRestore())
        assertEquals(AddAlarmRequest(), AddAlarmRequest().saveAndRestore())
        assertNull((null as AddAlarmRequest?).saveAndRestore())
    }
}
