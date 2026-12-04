package dynoapps.exchange_rates.model.rates

import androidx.annotation.DrawableRes
import dynoapps.exchange_rates.R

/** The rate of [rateType] in this list, if any. */
fun <T : BaseRate> List<T>?.rateOf(@IRate.RateDef rateType: Int): T? = this?.firstOrNull { it.rateType == rateType }

/** The code of [rateType] used in alarm texts and pickers, such as "USD"; empty if it has none. */
fun rateName(rateType: Int): String = when (rateType) {
    IRate.EUR -> "EUR"
    IRate.USD -> "USD"
    IRate.EUR_USD -> "EUR_USD"
    IRate.ONS -> "ONS"
    else -> ""
}

/** The icon of [rateType], or null if it has none. */
@DrawableRes
fun rateIcon(rateType: Int): Int? = when (rateType) {
    IRate.EUR -> R.drawable.ic_euro
    IRate.ONS -> R.drawable.ic_gold
    IRate.USD -> R.drawable.ic_dollar
    IRate.EUR_USD -> R.drawable.ic_exchange_eur_usd
    else -> null
}
