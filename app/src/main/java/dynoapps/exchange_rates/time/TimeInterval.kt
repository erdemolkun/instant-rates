package dynoapps.exchange_rates.time

import android.content.res.Resources
import dynoapps.exchange_rates.R
import java.util.concurrent.TimeUnit

class TimeInterval internal constructor(private val value: Int, private val timeUnit: TimeUnit) {

    fun to(unit: TimeUnit): Long = unit.convert(value.toLong(), timeUnit)

    /** A short label such as "10 secs". */
    fun label(resources: Resources): String = when (timeUnit) {
        TimeUnit.SECONDS -> resources.getQuantityString(R.plurals.sec_short, value, value)
        TimeUnit.MINUTES -> resources.getQuantityString(R.plurals.min_short, value, value)
        else -> value.toString()
    }

    override fun toString(): String = "$value $timeUnit"
}
