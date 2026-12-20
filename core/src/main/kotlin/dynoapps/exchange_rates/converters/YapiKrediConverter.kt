package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.util.parseTurkish
import java.io.IOException
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Converter

/**
 * Parses Yapı Kredi's `api/exchange-rates/all`, which its exchange rates page loads:
 * `{"lastUpdate":"…","rates":[{"currency":"USD","buy":"49,99","sell":"52,59",…},…]}`. Prices are
 * strings in Turkish number format: the bank's buying price (Alış) and its selling price (Satış).
 * Unknown currencies and entries that can't be parsed are skipped.
 */
object YapiKrediConverter : Converter<ResponseBody, List<Rate>> {

    override fun convert(value: ResponseBody): List<Rate> {
        val entries = JSONObject(value.string()).optJSONArray("rates")
        val rates = (0 until (entries?.length() ?: 0)).mapNotNull { i -> parse(entries!!.optJSONObject(i)) }
        // An empty result is a failure, so the provider backs off instead of polling at full speed.
        if (rates.isEmpty()) throw IOException("Yapı Kredi response has no recognised rates")
        return rates
    }

    private fun parse(entry: JSONObject?): Rate? {
        entry ?: return null
        val type = when (entry.optString("currency")) {
            "USD" -> RateType.USD
            "EUR" -> RateType.EUR
            // Gold in TL per gram.
            "XAU" -> RateType.ONS_TRY
            else -> return null
        }
        val buy = parseTurkish(entry.optString("buy")) ?: return null
        val sell = parseTurkish(entry.optString("sell")) ?: return null
        return BuySellRate(type, buy = buy, sell = sell)
    }
}
