package com.dynoapps.currencies.util

import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.currentLocale

actual class Formatter actual constructor(digits: Int, minDigits: Int, languageTag: String?) {

    private val numberFormat = NSNumberFormatter().apply {
        locale = languageTag?.let { NSLocale(localeIdentifier = it) } ?: NSLocale.currentLocale
        numberStyle = NSNumberFormatterDecimalStyle
        maximumFractionDigits = digits.toULong()
        minimumFractionDigits = minDigits.toULong()
    }

    actual fun format(value: Float): String = numberFormat.stringFromNumber(NSNumber(double = value.toDouble())).orEmpty()
}
