package dynoapps.exchange_rates.model.rates

import androidx.annotation.DrawableRes
import dynoapps.exchange_rates.R

/** The icon of this rate type. */
@get:DrawableRes
val RateType.icon: Int
    get() = when (this) {
        RateType.USD -> R.drawable.ic_dollar
        RateType.EUR -> R.drawable.ic_euro
        RateType.EUR_USD -> R.drawable.ic_euro_dollar
        RateType.ONS, RateType.ONS_TRY -> R.drawable.ic_gold
    }
