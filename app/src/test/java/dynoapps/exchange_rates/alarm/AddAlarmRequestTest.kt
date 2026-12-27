package dynoapps.exchange_rates.alarm

import androidx.compose.runtime.saveable.SaverScope
import dynoapps.exchange_rates.TestSources
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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
