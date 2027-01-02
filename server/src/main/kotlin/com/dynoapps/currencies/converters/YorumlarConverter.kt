package com.dynoapps.currencies.converters

import com.dynoapps.currencies.model.rates.AvgRate
import com.dynoapps.currencies.model.rates.Rate
import com.dynoapps.currencies.model.rates.RateType
import okhttp3.ResponseBody
import retrofit2.Converter

/**
 * Parses Altın.in's `type(value,'time');` statements, such as `dolar_guncelle('50.95','14:05');`.
 * Unknown types and unparseable values are skipped.
 */
object YorumlarConverter : Converter<ResponseBody, List<Rate>> {
    override fun convert(value: ResponseBody): List<Rate> =
        value.string().splitDroppingTrailingEmpty(Regex(";"))
            .map { it.splitDroppingTrailingEmpty(Regex("[(),]")) }
            .filter { it.size > 2 }
            .mapNotNull { parts ->
                val type = rateType(parts[0].trim()) ?: return@mapNotNull null
                val price = parts[1].replace("'", "").replace("$", "").trim().toFloatOrNull() ?: return@mapNotNull null
                AvgRate(type, price)
            }

    private fun rateType(name: String): RateType? = when (name) {
        "dolar_guncelle" -> RateType.USD
        "euro_guncelle" -> RateType.EUR
        "parite_guncelle" -> RateType.EUR_USD
        "ons_guncelle" -> RateType.ONS
        else -> null
    }
}
