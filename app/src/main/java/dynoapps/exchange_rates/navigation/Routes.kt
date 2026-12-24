package dynoapps.exchange_rates.navigation

import androidx.navigation3.runtime.NavKey
import dynoapps.exchange_rates.model.rates.RateType
import kotlinx.serialization.Serializable

// The app's screens. They're serializable so the back stack survives configuration changes and
// process death.

/** The live rates, the app's start screen. */
@Serializable
data object Landing : NavKey

/** The live chart of one rate type. */
@Serializable
data class Chart(val rateType: RateType) : NavKey

/** The list of alarms. */
@Serializable
data object Alarms : NavKey

/** The app's version and where its rates come from. */
@Serializable
data object About : NavKey
