package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.BaseRate
import dynoapps.exchange_rates.model.rates.IRate
import dynoapps.exchange_rates.model.rates.TruncgilRate
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Converter
import java.io.IOException

/**
 * Parses Truncgil Finans' `v4/today.json`:
 * `{"Update_Date":"…","USD":{"Buying":50.88,"Selling":50.89,"Type":"Currency",…},"GRA":{…},…}`.
 * Only the keys the app uses are read. Entries with a missing or zero price are skipped: the feed
 * reports some instruments, such as the ounce, as 0.
 */
object TruncgilConverter : Converter<ResponseBody, List<BaseRate>> {

    private val KEYS = listOf("USD", "EUR", "GRA")

    override fun convert(value: ResponseBody): List<BaseRate> {
        val json = JSONObject(value.string())
        val rates = KEYS.mapNotNull { key ->
            val item = json.optJSONObject(key) ?: return@mapNotNull null
            val buy = item.optDouble("Buying")
            val sell = item.optDouble("Selling")
            if (buy.isNaN() || sell.isNaN() || buy <= 0.0 || sell <= 0.0) return@mapNotNull null
            TruncgilRate().apply {
                type = key
                toRateType()
                valueBuyReal = buy.toFloat()
                valueSellReal = sell.toFloat()
            }.takeIf { it.rateType != IRate.UNKNOWN }
        }
        // An empty result is a failure, so the provider backs off instead of polling at full speed.
        if (rates.isEmpty()) throw IOException("Truncgil response has no recognised rates")
        return rates
    }
}
