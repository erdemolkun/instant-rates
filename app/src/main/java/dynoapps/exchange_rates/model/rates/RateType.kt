package dynoapps.exchange_rates.model.rates

import androidx.annotation.DrawableRes
import dynoapps.exchange_rates.R

/**
 * What a rate measures. [id] is stored in alarms, so it never changes; the ids are the numbers of the
 * old `IRate` constants (0, "unknown", is no type: converters skip what they don't recognise).
 */
enum class RateType(val id: Int) {
    /** US dollar in Turkish lira. */
    USD(1),

    /** Euro in Turkish lira. */
    EUR(2),

    /** Gold per troy ounce, in US dollars. */
    ONS(3),

    /** Gold per gram, in Turkish lira. */
    ONS_TRY(4),

    /** Euro in US dollars. */
    EUR_USD(5),
    ;

    /** The code alarm texts and the alarm picker use, such as "USD"; null for types they don't offer. */
    val code: String?
        get() = when (this) {
            USD -> "USD"
            EUR -> "EUR"
            EUR_USD -> "EUR_USD"
            ONS -> "ONS"
            ONS_TRY -> null
        }

    /** The icon of this rate type, or null if it has none. */
    @get:DrawableRes
    val icon: Int?
        get() = when (this) {
            EUR -> R.drawable.ic_euro
            ONS -> R.drawable.ic_gold
            USD -> R.drawable.ic_dollar
            EUR_USD -> R.drawable.ic_exchange_eur_usd
            ONS_TRY -> null
        }

    companion object {
        /** The type stored as [id], or null for an id no type has (any more). */
        fun fromId(id: Int): RateType? = entries.firstOrNull { it.id == id }
    }
}
