package dynoapps.exchange_rates.util

import java.text.NumberFormat
import java.util.Locale

/** Formats numbers with up to [digits] decimals (at least [minDigits]), grouped as in [locale]. */
class Formatter(digits: Int, minDigits: Int = maxOf(digits - 2, 0), locale: Locale = Locale.getDefault()) {

    private val numberFormat: NumberFormat = NumberFormat.getInstance(locale).apply {
        maximumFractionDigits = digits
        minimumFractionDigits = minDigits
    }

    fun format(value: Float): String = numberFormat.format(value.toDouble())
}
