package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.util.parseTurkish
import java.io.IOException
import okhttp3.ResponseBody
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import retrofit2.Converter

/**
 * Parses the rates table on Yapı Kredi's exchange rates page. Each row of
 * `tbody#currencyResultContent` holds the currency code, a description, the bank's buying price
 * (Alış) and its selling price (Satış), in Turkish number format. Unknown currencies and rows that
 * can't be parsed are skipped.
 */
object YapiKrediConverter : Converter<ResponseBody, List<Rate>> {
    private const val HOST = "https://www.yapikredi.com.tr"

    override fun convert(value: ResponseBody): List<Rate> {
        val rates = Jsoup.parse(value.string(), HOST)
            .select("tbody#currencyResultContent > tr")
            .mapNotNull(::parseRow)
        // An empty result is a failure, so the provider backs off instead of polling at full speed.
        if (rates.isEmpty()) throw IOException("Yapı Kredi page has no recognised rates")
        return rates
    }

    private fun parseRow(row: Element): Rate? {
        val cells = row.select("> td")
        if (cells.size < 4) return null
        val type = when (cells[0].text().trim()) {
            "USD" -> RateType.USD
            "EUR" -> RateType.EUR
            // Gold in TL per gram.
            "XAU" -> RateType.ONS_TRY
            else -> return null
        }
        val buy = parseTurkish(cells[2].text()) ?: return null
        val sell = parseTurkish(cells[3].text()) ?: return null
        return BuySellRate(type, buy = buy, sell = sell)
    }
}
