package com.dynoapps.currencies.time

import com.dynoapps.currencies.ui.resources.*
import kotlin.time.Duration
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getPluralString

/**
 * A short label for a polling interval, such as "10 secs" or "1 min": whole minutes, or else seconds. Android has one
 * of its own, in a file called IntervalLabel.kt, so this file can't have that name.
 */
fun Duration.intervalLabel(): String = runBlocking {
    val seconds = inWholeSeconds.toInt()
    if (seconds % 60 == 0) {
        getPluralString(Res.plurals.min_short, seconds / 60, seconds / 60)
    } else {
        getPluralString(Res.plurals.sec_short, seconds, seconds)
    }
}
