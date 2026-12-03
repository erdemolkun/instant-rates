package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.model.rates.TruncgilRate
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class TruncgilConverterTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/fixtures/$name")) { "Missing fixture $name" }.readText()

    private fun convert(json: String): List<TruncgilRate> =
        TruncgilConverter.convert(json.toResponseBody()).map { it as TruncgilRate }

    @Test
    fun `parses USD, EUR and gram gold from a real response`() {
        val rates = convert(fixture("truncgil-v4-today.json"))

        assertEquals(listOf(IRate.USD, IRate.EUR, IRate.ONS_TRY), rates.map { it.rateType })
        rates.forEach {
            val buy = checkNotNull(it.valueBuyReal)
            val sell = checkNotNull(it.valueSellReal)
            assertTrue("${it.type}: buy $buy, sell $sell", buy > 0f && sell >= buy)
        }
    }

    @Test
    fun `maps Buying to buy and Selling to sell`() {
        val rate = convert("""{"USD":{"Buying":50.8855,"Selling":50.8893,"Type":"Currency"}}""").single()

        assertEquals(IRate.USD, rate.rateType)
        assertEquals(50.8855f, checkNotNull(rate.valueBuyReal), 0.0001f)
        assertEquals(50.8893f, checkNotNull(rate.valueSellReal), 0.0001f)
    }

    @Test
    fun `skips entries with zero or missing prices`() {
        val rates = convert(
            """{"USD":{"Buying":0,"Selling":0},"EUR":{"Selling":55.29},"GRA":{"Buying":6118.69,"Selling":6119.72}}"""
        )

        assertEquals(listOf(IRate.ONS_TRY), rates.map { it.rateType })
    }

    @Test
    fun `fails when no known rate is present`() {
        assertThrows(IOException::class.java) { convert("""{"Update_Date":"2026-12-03 14:53:02"}""") }
    }
}
