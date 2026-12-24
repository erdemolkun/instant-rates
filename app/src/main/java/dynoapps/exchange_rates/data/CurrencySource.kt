package dynoapps.exchange_rates.data

import androidx.annotation.ColorInt
import androidx.compose.runtime.Immutable
import dynoapps.exchange_rates.model.rates.RateType

/** A source's colour in the light and dark themes: look it up with `RatesTheme.color`. */
@Immutable
data class SourceColor(@ColorInt val light: Int, @ColorInt val dark: Int)

/** A rate source and whether the user enabled it. Immutable: changes go through [SourcesRepository]. */
data class CurrencySource(
    val name: String,
    val type: SourceType,
    val color: SourceColor,
    val isEnabled: Boolean,
    /** The rate types this source provides. */
    val supportedRates: List<RateType>,
    /** True for sources with a single average value per rate, false for buy/sell sources. */
    val isAverage: Boolean = false,
    /** The first chart line of this source: average sources take one line, buy/sell sources two. */
    val chartIndex: Int = 0,
    /** Its own web site, if the server said. */
    val website: String? = null,
) {
    fun isRateSupported(rateType: RateType): Boolean = rateType in supportedRates

    override fun toString(): String = name
}
