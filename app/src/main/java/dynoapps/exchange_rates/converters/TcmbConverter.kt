package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import java.io.IOException
import javax.xml.parsers.DocumentBuilderFactory
import okhttp3.ResponseBody
import org.w3c.dom.Element
import retrofit2.Converter

/**
 * Parses the Central Bank's daily `kurlar/today.xml`:
 * `<Currency CurrencyCode="USD"><ForexBuying>50.7677</ForexBuying><ForexSelling>…</ForexSelling>…`.
 * USD and EUR use the forex buying and selling rates. The EUR entry's `CrossRateOther` is the
 * EUR/USD cross rate, which has a single value, so it is used for both buy and sell.
 */
object TcmbConverter : Converter<ResponseBody, List<Rate>> {

    override fun convert(value: ResponseBody): List<Rate> {
        // The XML declares its own encoding, so parse the raw bytes.
        val document = value.byteStream().use { stream ->
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(stream)
        }
        val currencies = document.getElementsByTagName("Currency")
        val byCode = (0 until currencies.length)
            .map { currencies.item(it) as Element }
            .associateBy { it.getAttribute("CurrencyCode") }

        val rates = buildList {
            for ((code, type) in listOf("USD" to RateType.USD, "EUR" to RateType.EUR)) {
                val element = byCode[code] ?: continue
                val buy = element.decimal("ForexBuying") ?: continue
                val sell = element.decimal("ForexSelling") ?: continue
                add(BuySellRate(type, buy = buy, sell = sell))
            }
            byCode["EUR"]?.decimal("CrossRateOther")?.let { add(BuySellRate(RateType.EUR_USD, buy = it, sell = it)) }
        }
        if (rates.isEmpty()) throw IOException("TCMB response has no recognised rates")
        return rates
    }

    /** The positive decimal in child element [tag] ("50.7677"), or null if it's missing or empty. */
    private fun Element.decimal(tag: String): Float? =
        getElementsByTagName(tag).item(0)?.textContent?.trim()?.toFloatOrNull()?.takeIf { it > 0f }
}
