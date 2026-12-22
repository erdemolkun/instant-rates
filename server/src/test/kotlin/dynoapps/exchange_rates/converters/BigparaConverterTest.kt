package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.RateType
import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BigparaConverterTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/fixtures/$name")) { "Missing fixture $name" }.readText()

    private fun convert(json: String): List<BuySellRate> =
        BigparaConverter.convert(json.toResponseBody()).map { it as BuySellRate }

    @Test
    fun `parses every known symbol from a real response and skips unknown ones`() {
        val rates = convert(fixture("bigpara-current.json"))

        // The fixture also contains GBPTRY, which the app doesn't use.
        assertEquals(
            listOf(RateType.USD, RateType.EUR, RateType.EUR_USD, RateType.ONS, RateType.ONS_TRY),
            rates.map { it.type },
        )
        rates.forEach {
            val buy = it.buy
            val sell = it.sell
            assertTrue("${it.type}: buy $buy, sell $sell", buy > 0f && sell >= buy)
        }
    }

    @Test
    fun `maps bid to buy and ask to sell`() {
        val rate = convert("""{"data":[{"s":"USDTRY","b":50.2508,"a":50.2654}],"errors":[],"success":true}""").single()

        assertEquals(RateType.USD, rate.type)
        assertEquals(50.2508f, rate.buy, 0.00001f)
        assertEquals(50.2654f, rate.sell, 0.00001f)
    }

    @Test
    fun `skips entries without prices`() {
        val rates = convert(
            """{"data":[{"s":"USDTRY"},{"s":"EURTRY","b":55.88,"a":55.89}],"errors":[],"success":true}""",
        )

        assertEquals(listOf(RateType.EUR), rates.map { it.type })
    }

    @Test
    fun `fails when the API reports an error`() {
        assertThrows(IOException::class.java) {
            convert("""{"data":[],"errors":["Invalid symbol"],"success":false}""")
        }
    }

    @Test
    fun `fails when no rate is recognised`() {
        assertThrows(IOException::class.java) {
            convert("""{"data":[{"s":"GBPTRY","b":66.1,"a":66.2}],"errors":[],"success":true}""")
        }
    }

    @Test
    fun `fails on a non-JSON response such as an HTML error page`() {
        assertThrows(Exception::class.java) { convert("<html><body>Bad gateway</body></html>") }
    }
}
