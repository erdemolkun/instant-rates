package dynoapps.exchange_rates.time

import dynoapps.exchange_rates.ui.resources.*
import kotlin.time.Duration
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getPluralString

/** A short label for a polling interval, such as "10 secs" or "1 min": whole minutes, or else seconds. */
internal fun Duration.intervalLabel(): String = runBlocking {
    val seconds = inWholeSeconds.toInt()
    if (seconds % 60 == 0) {
        getPluralString(Res.plurals.min_short, seconds / 60, seconds / 60)
    } else {
        getPluralString(Res.plurals.sec_short, seconds, seconds)
    }
}
