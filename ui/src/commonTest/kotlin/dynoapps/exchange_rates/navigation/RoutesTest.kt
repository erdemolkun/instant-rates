package dynoapps.exchange_rates.navigation

import androidx.navigation3.runtime.NavKey
import dynoapps.exchange_rates.model.rates.RateType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class RoutesTest {

    /** A screen that isn't listed would crash the app when it saves its state. */
    @Test
    fun everyScreen_canBeSavedAndRestored() {
        val backStack = listOf(Landing, Chart(RateType.EUR), Alarms, About)
        val serializer = ListSerializer(PolymorphicSerializer(NavKey::class))
        val json = Json { serializersModule = RoutesModule }
        assertEquals(backStack, json.decodeFromString(serializer, json.encodeToString(serializer, backStack)))
    }
}
