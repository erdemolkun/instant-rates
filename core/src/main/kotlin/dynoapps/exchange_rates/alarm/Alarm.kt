package dynoapps.exchange_rates.alarm

import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType

/**
 * A price alarm: it fires when the [rateType] from [source] crosses [value], upwards if [isAbove],
 * downwards otherwise. [valueType] picks buy or sell for buy/sell sources (sell when null).
 */
data class Alarm(
    val id: Long = 0,
    val value: Float,
    val isAbove: Boolean,
    val source: SourceType,
    val rateType: RateType,
    val valueType: ValueType? = null,
    val isEnabled: Boolean = true,
) {
    /** Identifies the alarm's notification: one per rate type and source. */
    val notificationId: Int
        get() = rateType.id * 100 + source.id

    companion object {
        /** By source, then rate type, then value. */
        val COMPARATOR: Comparator<Alarm> = compareBy<Alarm>({ it.source.id }, { it.rateType.id }).thenBy { it.value }
    }
}

/**
 * Whether the rate went across this alarm's value in its direction between two fetches from the
 * alarm's source: from at or below the value to above it for [Alarm.isAbove], from at or above it
 * to below it otherwise. Buy/sell alarms without a chosen value type compare the selling price.
 */
fun Alarm.isCrossedBy(before: Rate, now: Rate): Boolean {
    val valueType = valueType ?: ValueType.SELL
    val valueBefore = before.value(valueType)
    val valueNow = now.value(valueType)
    return if (isAbove) valueNow > value && valueBefore <= value else valueNow < value && valueBefore >= value
}
