package com.dynoapps.currencies.time

import android.content.res.Resources
import com.dynoapps.currencies.R
import kotlin.time.Duration

/** A short label for a polling interval, such as "10 secs" or "1 min": whole minutes, or else seconds. */
fun Duration.intervalLabel(resources: Resources): String {
    val seconds = inWholeSeconds.toInt()
    return if (seconds % 60 == 0) {
        resources.getQuantityString(R.plurals.min_short, seconds / 60, seconds / 60)
    } else {
        resources.getQuantityString(R.plurals.sec_short, seconds, seconds)
    }
}
