package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.RateType
import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class YapiKrediConverterTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/fixtures/$name")) { "Missing fixture $name" }.readText()

    private fun convert(json: String): List<BuySellRate> =
        YapiKrediConverter.convert(json.toResponseBody()).map { it as BuySellRate }

    private fun response(vararg entries: String) = """{"lastUpdate":"20.12.2026 13:42:22","rates":[${entries.joinToString(",")}]}"""

    private fun entry(code: String, buy: String, sell: String) =
        """{"currency":"$code","description":"Description","buy":"$buy","sell":"$sell","change":"0,10","status":"up"}"""

    @Test
    fun `parses gold, USD and EUR from the real response and skips other currencies`() {
        // The fixture lists gold first, then USD, EUR, silver and 13 more currencies.
        val rates = convert(fixture("yapikredi-exchange-rates-all.json")).associateBy { it.type }

        assertEquals(setOf(RateType.ONS_TRY, RateType.USD, RateType.EUR), rates.keys)
        // "5.806,12"-style prices: "." groups thousands.
        assertEquals(5806.12f, rates.getValue(RateType.ONS_TRY).buy, 0.01f)
        assertEquals(6301.23f, rates.getValue(RateType.ONS_TRY).sell, 0.01f)
        assertEquals(49.99f, rates.getValue(RateType.USD).buy, 0.001f)
        assertEquals(52.59f, rates.getValue(RateType.USD).sell, 0.001f)
        assertEquals(53.36f, rates.getValue(RateType.EUR).buy, 0.001f)
        assertEquals(56.03f, rates.getValue(RateType.EUR).sell, 0.001f)
    }

    @Test
    fun `a malformed entry is skipped without losing the others`() {
        val rates = convert(response(entry("XAU", "-", "6.469,90"), entry("USD", "49,71", "50,71"), entry("EUR", "55,17", "56,29")))

        assertEquals(listOf(RateType.USD, RateType.EUR), rates.map { it.type })
    }

    @Test
    fun `fails when the response has no rates, as when the API reports an error`() {
        assertThrows(IOException::class.java) { convert("""{"error":"Kur bilgisi şu anda alınamıyor."}""") }
        assertThrows(IOException::class.java) { convert(response()) }
    }

    @Test
    fun `fails when no currency is recognised`() {
        assertThrows(IOException::class.java) { convert(response(entry("GBP", "66,01", "67,31"))) }
    }

    @Test
    fun `fails on a page that isn't JSON`() {
        assertThrows(JSONException::class.java) { convert("<html><body>Yapı Kredi</body></html>") }
    }
}
