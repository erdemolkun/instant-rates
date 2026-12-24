package dynoapps.exchange_rates

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import dynoapps.exchange_rates.di.appModules
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.navigation.Chart
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Creates everything the app's Koin modules define. Koin looks dependencies up while the app runs,
 * so without this a missing definition would only show as a crash on the screen that needs it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class AppModulesTest {

    @OptIn(KoinInternalApi::class)
    @Test
    fun everyDefinition_canBeCreated() {
        val app = koinApplication {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(appModules)
        }
        val definitions = app.koin.instanceRegistry.instances.values.map { it.beanDefinition }.distinct()
        assertTrue(definitions.isNotEmpty())

        val failures = definitions.mapNotNull { definition ->
            // Only the chart's ViewModel takes a parameter; the others ignore it.
            runCatching {
                app.koin.get<Any>(definition.primaryType, definition.qualifier) { parametersOf(Chart(RateType.USD)) }
            }.exceptionOrNull()?.let { "$definition: ${generateSequence(it) { e -> e.cause }.last()}" }
        }

        app.close()
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
