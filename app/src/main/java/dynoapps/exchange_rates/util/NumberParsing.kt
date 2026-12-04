package dynoapps.exchange_rates.util

/**
 * Parses a Turkish-formatted number such as "3.946,41", where "." groups thousands and "," is the
 * decimal separator. Returns null when [text] isn't a number.
 */
fun parseTurkish(text: String?): Float? =
    text?.trim()?.replace(".", "")?.replace(',', '.')?.toFloatOrNull()
