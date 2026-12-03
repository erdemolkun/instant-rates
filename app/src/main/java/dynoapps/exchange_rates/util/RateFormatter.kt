package dynoapps.exchange_rates.util

import javax.inject.Inject

/** Formats a rate value for display, such as "41,8500 TL" or "3.733,41 $". */
fun interface RateFormatter {
    fun format(value: Float, rateType: Int): String
}

/** [RateFormatter] using the app's formats and currency suffixes. */
class DefaultRateFormatter @Inject constructor() : RateFormatter {
    override fun format(value: Float, rateType: Int): String = RateUtils.valueToUI(value, rateType)
}
