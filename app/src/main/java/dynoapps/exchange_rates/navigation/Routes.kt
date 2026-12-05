package dynoapps.exchange_rates.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// The app's screens. They're serializable so the back stack survives configuration changes and
// process death.

/** The live rates, the app's start screen. */
@Serializable
data object Landing : NavKey

/** The live chart of one rate type, one of `IRate`'s constants. */
@Serializable
data class Chart(val rateType: Int) : NavKey

/** The list of alarms. */
@Serializable
data object Alarms : NavKey
