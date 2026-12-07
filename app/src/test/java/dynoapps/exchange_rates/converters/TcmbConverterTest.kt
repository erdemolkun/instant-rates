package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.RateType
import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TcmbConverterTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/fixtures/$name")) { "Missing fixture $name" }.readText()

    private fun convert(xml: String): List<BuySellRate> =
        TcmbConverter.convert(xml.toResponseBody()).map { it as BuySellRate }

    @Test
    fun `parses USD, EUR and the EUR-USD cross rate from a real bulletin`() {
        val rates = convert(fixture("tcmb-today.xml")).associateBy { it.type }

        assertEquals(setOf(RateType.USD, RateType.EUR, RateType.EUR_USD), rates.keys)
        // Values from the 02.12.2026 bulletin in the fixture.
        assertEquals(50.7677f, rates.getValue(RateType.USD).buy, 0.0001f)
        assertEquals(50.8592f, rates.getValue(RateType.USD).sell, 0.0001f)
        assertEquals(55.1439f, rates.getValue(RateType.EUR).buy, 0.0001f)
        assertEquals(55.2432f, rates.getValue(RateType.EUR).sell, 0.0001f)
        assertEquals(1.0862f, rates.getValue(RateType.EUR_USD).buy, 0.0001f)
        assertEquals(1.0862f, rates.getValue(RateType.EUR_USD).sell, 0.0001f)
    }

    @Test
    fun `skips a currency with empty rates`() {
        val xml = """
            <Tarih_Date>
              <Currency CurrencyCode="USD"><ForexBuying></ForexBuying><ForexSelling></ForexSelling></Currency>
              <Currency CurrencyCode="EUR"><ForexBuying>55.1</ForexBuying><ForexSelling>55.2</ForexSelling><CrossRateOther></CrossRateOther></Currency>
            </Tarih_Date>
        """.trimIndent()

        assertEquals(listOf(RateType.EUR), convert(xml).map { it.type })
    }

    @Test
    fun `fails when no known rate is present`() {
        assertThrows(IOException::class.java) { convert("<Tarih_Date></Tarih_Date>") }
    }
}
