package dynoapps.exchange_rates.converters

import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import java.io.IOException
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Converter

/**
 * Parses Bigpara's `api/trade/current` response:
 * `{"data":[{"s":"USDTRY","b":50.25,"a":50.26,…},…],"success":true}`, where `b` is the bid
 * (Alış) and `a` the ask (Satış). Unknown symbols and entries without prices are skipped.
 */
object BigparaConverter : Converter<ResponseBody, List<Rate>> {

    override fun convert(value: ResponseBody): List<Rate> {
        val json = JSONObject(value.string())
        if (!json.optBoolean("success")) {
            throw IOException("Bigpara request failed: ${json.optJSONArray("errors")}")
        }
        val data = json.optJSONArray("data") ?: throw IOException("Bigpara response has no data")

        val rates = (0 until data.length()).mapNotNull { index ->
            val item = data.optJSONObject(index) ?: return@mapNotNull null
            val buy = item.optDouble("b")
            val sell = item.optDouble("a")
            if (buy.isNaN() || sell.isNaN()) return@mapNotNull null
            val type = rateType(item.optString("s")) ?: return@mapNotNull null
            BuySellRate(type, buy = buy.toFloat(), sell = sell.toFloat())
        }
        // An empty result is a failure, so the provider backs off instead of polling at full speed.
        if (rates.isEmpty()) throw IOException("Bigpara response has no recognised rates")
        return rates
    }

    /** The rate type of a Bigpara symbol code, such as "USDTRY". */
    private fun rateType(symbol: String): RateType? = when (symbol) {
        "USDTRY" -> RateType.USD
        "EURTRY" -> RateType.EUR
        "EURUSD" -> RateType.EUR_USD
        "XAUUSD" -> RateType.ONS
        "GLDGR" -> RateType.ONS_TRY
        else -> null
    }
}
