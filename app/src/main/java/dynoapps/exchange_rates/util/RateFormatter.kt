package dynoapps.exchange_rates.util

import dynoapps.exchange_rates.model.rates.IRate
import java.util.Locale
import javax.inject.Inject

/** Formats a rate value for display, such as "41,8500 TL" or "3.733,41 $". */
fun interface RateFormatter {
    fun format(value: Float, rateType: Int): String
}

/**
 * The app's rate formats in [locale]: gold to two decimals, currencies to two to five, followed by
 * the unit ("TL", or "$" for ounce gold; none for the EUR/USD parity).
 */
class RateValueFormat(locale: Locale = Locale.getDefault()) : RateFormatter {
    private val gold = Formatter(2, 0, locale)
    private val currency = Formatter(5, 2, locale)

    /** The number alone, such as "41,8500". */
    fun number(value: Float, rateType: Int): String =
        if (rateType == IRate.ONS || rateType == IRate.ONS_TRY) gold.format(value) else currency.format(value)

    override fun format(value: Float, rateType: Int): String {
        val number = number(value, rateType)
        return when (rateType) {
            IRate.EUR_USD -> number
            IRate.ONS -> "$number $"
            else -> "$number TL"
        }
    }
}

/** [RateFormatter] in the device's locale. */
class DefaultRateFormatter @Inject constructor() : RateFormatter by RateValueFormat()
