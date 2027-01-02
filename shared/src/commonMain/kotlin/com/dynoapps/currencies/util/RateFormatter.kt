package com.dynoapps.currencies.util

import com.dynoapps.currencies.model.rates.RateType

/** Formats a rate value for display, such as "41,8500 TL" or "3.733,41 $". */
fun interface RateFormatter {
    fun format(value: Float, rateType: RateType): String
}

/**
 * The app's rate formats in the language of [languageTag] (null is the device's): gold to two decimals, currencies to two to five, followed by
 * the unit ("TL", or "$" for ounce gold; none for the EUR/USD parity).
 */
class RateValueFormat(languageTag: String? = null) : RateFormatter {
    private val gold = Formatter(2, 0, languageTag)
    private val currency = Formatter(5, 2, languageTag)

    /** The number alone, such as "41,8500". */
    fun number(value: Float, rateType: RateType): String = when (rateType) {
        RateType.ONS, RateType.ONS_TRY -> gold.format(value)
        RateType.USD, RateType.EUR, RateType.EUR_USD -> currency.format(value)
    }

    override fun format(value: Float, rateType: RateType): String {
        val number = number(value, rateType)
        return when (rateType) {
            RateType.EUR_USD -> number
            RateType.ONS -> "$number $"
            RateType.USD, RateType.EUR, RateType.ONS_TRY -> "$number TL"
        }
    }
}

/** [RateFormatter] in the device's locale. */
class DefaultRateFormatter : RateFormatter by RateValueFormat()

/** An alarm's value as its notification shows it: ounce gold to 3 decimals, others to 5. */
fun alarmValueText(value: Float, rateType: RateType, languageTag: String? = null): String =
    if (rateType == RateType.ONS) {
        Formatter(3, 0, languageTag).format(value)
    } else {
        Formatter(5, 1, languageTag).format(value)
    }
