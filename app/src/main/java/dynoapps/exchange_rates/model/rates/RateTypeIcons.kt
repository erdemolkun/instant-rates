package dynoapps.exchange_rates.model.rates

import androidx.annotation.DrawableRes
import dynoapps.exchange_rates.R

/** The icon of this rate type, or null if it has none. */
@get:DrawableRes
val RateType.icon: Int?
    get() = when (this) {
        RateType.EUR -> R.drawable.ic_euro
        RateType.ONS -> R.drawable.ic_gold
        RateType.USD -> R.drawable.ic_dollar
        RateType.EUR_USD -> R.drawable.ic_exchange_eur_usd
        RateType.ONS_TRY -> null
    }
