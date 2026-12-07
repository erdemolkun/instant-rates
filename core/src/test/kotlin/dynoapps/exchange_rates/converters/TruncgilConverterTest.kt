package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.RateType
import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TruncgilConverterTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/fixtures/$name")) { "Missing fixture $name" }.readText()

    private fun convert(json: String): List<BuySellRate> =
        TruncgilConverter.convert(json.toResponseBody()).map { it as BuySellRate }

    @Test
    fun `parses USD, EUR and gram gold from a real response`() {
        val rates = convert(fixture("truncgil-v4-today.json"))

        assertEquals(listOf(RateType.USD, RateType.EUR, RateType.ONS_TRY), rates.map { it.type })
        rates.forEach {
            val buy = it.buy
            val sell = it.sell
            assertTrue("${it.type}: buy $buy, sell $sell", buy > 0f && sell >= buy)
        }
    }

    @Test
    fun `maps Buying to buy and Selling to sell`() {
        val rate = convert("""{"USD":{"Buying":50.8855,"Selling":50.8893,"Type":"Currency"}}""").single()

        assertEquals(RateType.USD, rate.type)
        assertEquals(50.8855f, rate.buy, 0.0001f)
        assertEquals(50.8893f, rate.sell, 0.0001f)
    }

    @Test
    fun `skips entries with zero or missing prices`() {
        val rates = convert(
            """{"USD":{"Buying":0,"Selling":0},"EUR":{"Selling":55.29},"GRA":{"Buying":6118.69,"Selling":6119.72}}"""
        )

        assertEquals(listOf(RateType.ONS_TRY), rates.map { it.type })
    }

    @Test
    fun `fails when no known rate is present`() {
        assertThrows(IOException::class.java) { convert("""{"Update_Date":"2026-12-03 14:53:02"}""") }
    }
}
