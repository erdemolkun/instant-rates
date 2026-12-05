package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.util.parseTurkish
import java.io.IOException
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Converter

/**
 * Parses Bloomberg HT's `finance-slider-data` response:
 * `{"body":{"financeSlider":{"items":[{"slug":"dolar","lastPrice":"50,2582",…},…]}}}`.
 * Prices are Turkish-formatted strings. Unknown slugs and unparseable prices are skipped.
 */
object BloombergConverter : Converter<ResponseBody, List<Rate>> {

    override fun convert(value: ResponseBody): List<Rate> {
        val items = JSONObject(value.string())
            .optJSONObject("body")
            ?.optJSONObject("financeSlider")
            ?.optJSONArray("items")
            ?: throw IOException("Bloomberg HT response has no finance slider items")

        val rates = (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            val price = parseTurkish(item.optString("lastPrice")) ?: return@mapNotNull null
            val type = rateType(item.optString("slug")) ?: return@mapNotNull null
            AvgRate(type, price)
        }
        // An empty result is a failure, so the provider backs off instead of polling at full speed.
        if (rates.isEmpty()) throw IOException("Bloomberg HT response has no recognised rates")
        return rates
    }

    /** The rate type of a Bloomberg HT slug, such as "dolar". */
    private fun rateType(slug: String): RateType? = when (slug) {
        "dolar" -> RateType.USD
        "euro" -> RateType.EUR
        "eur-usd" -> RateType.EUR_USD
        "altin-ons" -> RateType.ONS
        else -> null
    }
}
