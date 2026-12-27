package dynoapps.exchange_rates.util

/**
 * Formats numbers with up to [digits] decimals (at least [minDigits]), grouped as in the language of
 * [languageTag], such as "tr-TR"; null is the device's.
 */
expect class Formatter(digits: Int, minDigits: Int, languageTag: String? = null) {
    fun format(value: Float): String
}
