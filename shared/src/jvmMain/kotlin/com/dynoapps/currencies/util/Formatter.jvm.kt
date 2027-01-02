package com.dynoapps.currencies.util

import java.text.NumberFormat
import java.util.Locale

actual class Formatter actual constructor(digits: Int, minDigits: Int, languageTag: String?) {

    private val numberFormat = NumberFormat.getInstance(languageTag?.let(Locale::forLanguageTag) ?: Locale.getDefault()).apply {
        maximumFractionDigits = digits
        minimumFractionDigits = minDigits
    }

    actual fun format(value: Float): String = numberFormat.format(value.toDouble())
}
