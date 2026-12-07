package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.RateType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test

class TextConvertersTest {

    @Test
    fun yorumlar_parsesStatements_andSkipsTrailingEmptyParts() {
        // The trailing ";" and ")" leave empty parts that Java's split dropped; they must be skipped.
        val body = "dolar_guncelle(41.85,'12:00');euro_guncelle(48.12,'12:01');\n".toResponseBody()

        val rates = YorumlarConverter.convert(body).map { it as AvgRate }

        assertEquals(listOf(RateType.USD, RateType.EUR), rates.map { it.type })
        assertEquals(41.85f, rates[0].value, 0.0001f)
        assertEquals(48.12f, rates[1].value, 0.0001f)
    }
}
