package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import java.io.IOException
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Converter

/**
 * Parses Truncgil Finans' `v4/today.json`:
 * `{"Update_Date":"…","USD":{"Buying":50.88,"Selling":50.89,"Type":"Currency",…},"GRA":{…},…}`.
 * Only the keys the app uses are read. Entries with a missing or zero price are skipped: the feed
 * reports some instruments, such as the ounce, as 0.
 */
object TruncgilConverter : Converter<ResponseBody, List<Rate>> {

    /** The keys the app uses, with their rate types; "GRA" is gram gold. */
    private val KEYS = listOf("USD" to RateType.USD, "EUR" to RateType.EUR, "GRA" to RateType.ONS_TRY)

    override fun convert(value: ResponseBody): List<Rate> {
        val json = JSONObject(value.string())
        val rates = KEYS.mapNotNull { (key, type) ->
            val item = json.optJSONObject(key) ?: return@mapNotNull null
            val buy = item.optDouble("Buying")
            val sell = item.optDouble("Selling")
            if (buy.isNaN() || sell.isNaN() || buy <= 0.0 || sell <= 0.0) return@mapNotNull null
            BuySellRate(type, buy = buy.toFloat(), sell = sell.toFloat())
        }
        // An empty result is a failure, so the provider backs off instead of polling at full speed.
        if (rates.isEmpty()) throw IOException("Truncgil response has no recognised rates")
        return rates
    }
}
