package com.dynoapps.currencies.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.savedstate.serialization.SavedStateConfiguration
import com.dynoapps.currencies.model.rates.RateType
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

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

/**
 * Every screen, for saving the back stack. Android could find them by name, but iOS can't, so a new
 * screen has to be added here.
 */
internal val RoutesModule = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(Landing::class)
        subclass(Chart::class)
        subclass(Alarms::class)
        subclass(About::class)
    }
}

private val BackStackConfiguration = SavedStateConfiguration { serializersModule = RoutesModule }

/** The app's back stack, which starts at the live rates and is saved with the app's state. */
@Composable
fun rememberAppBackStack(): NavBackStack<NavKey> = rememberNavBackStack(BackStackConfiguration, Landing)
