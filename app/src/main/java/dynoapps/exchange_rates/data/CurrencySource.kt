package dynoapps.exchange_rates.data

import androidx.annotation.ColorRes
import dynoapps.exchange_rates.model.rates.RateType

/** A rate source and whether the user enabled it. Immutable: changes go through [SourcesRepository]. */
data class CurrencySource(
    val name: String,
    val type: SourceType,
    /** Has a day and a night value: look it up with `RatesTheme.color`. */
    @ColorRes val colorRes: Int,
    val isEnabled: Boolean,
    /** The rate types this source provides; empty means all of them. */
    val supportedRates: List<RateType>,
    /** True for sources with a single average value per rate, false for buy/sell sources. */
    val isAverage: Boolean = false,
    /** The first chart line of this source: average sources take one line, buy/sell sources two. */
    val chartIndex: Int = 0,
) {
    fun isRateSupported(rateType: RateType): Boolean = supportedRates.isEmpty() || rateType in supportedRates

    override fun toString(): String = name
}
