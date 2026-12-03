package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.model.rates.TcmbRate
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class TcmbConverterTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/fixtures/$name")) { "Missing fixture $name" }.readText()

    private fun convert(xml: String): List<TcmbRate> =
        TcmbConverter.convert(xml.toResponseBody()).map { it as TcmbRate }

    @Test
    fun `parses USD, EUR and the EUR-USD cross rate from a real bulletin`() {
        val rates = convert(fixture("tcmb-today.xml")).associateBy { it.rateType }

        assertEquals(setOf(IRate.USD, IRate.EUR, IRate.EUR_USD), rates.keys)
        // Values from the 02.12.2026 bulletin in the fixture.
        assertEquals(50.7677f, checkNotNull(rates.getValue(IRate.USD).valueBuyReal), 0.0001f)
        assertEquals(50.8592f, checkNotNull(rates.getValue(IRate.USD).valueSellReal), 0.0001f)
        assertEquals(55.1439f, checkNotNull(rates.getValue(IRate.EUR).valueBuyReal), 0.0001f)
        assertEquals(55.2432f, checkNotNull(rates.getValue(IRate.EUR).valueSellReal), 0.0001f)
        assertEquals(1.0862f, checkNotNull(rates.getValue(IRate.EUR_USD).valueBuyReal), 0.0001f)
        assertEquals(1.0862f, checkNotNull(rates.getValue(IRate.EUR_USD).valueSellReal), 0.0001f)
    }

    @Test
    fun `skips a currency with empty rates`() {
        val xml = """
            <Tarih_Date>
              <Currency CurrencyCode="USD"><ForexBuying></ForexBuying><ForexSelling></ForexSelling></Currency>
              <Currency CurrencyCode="EUR"><ForexBuying>55.1</ForexBuying><ForexSelling>55.2</ForexSelling><CrossRateOther></CrossRateOther></Currency>
            </Tarih_Date>
        """.trimIndent()

        assertEquals(listOf(IRate.EUR), convert(xml).map { it.rateType })
    }

    @Test
    fun `fails when no known rate is present`() {
        assertThrows(IOException::class.java) { convert("<Tarih_Date></Tarih_Date>") }
    }
}
