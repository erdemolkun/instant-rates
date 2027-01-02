package com.dynoapps.currencies

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import com.dynoapps.currencies.data.RatesRepository
import com.dynoapps.currencies.di.desktopModules
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.util.RateFormatter
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import java.io.File
import java.util.Locale
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** The whole app with its real settings and database, and a made-up rates server. */
@OptIn(ExperimentalTestApi::class)
class DesktopAppTest {

    private val folder = createTempDirectory("desktop-app-test").toFile()

    private val locale = Locale.getDefault()

    @BeforeTest
    fun setUp() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun tearDown() {
        Locale.setDefault(locale)
        stopKoin()
        folder.deleteRecursively()
    }

    private fun start(): Koin {
        val server = MockEngine { request -> respond(if (request.url.encodedPath == "/v1/sources") SOURCES else RATES) }
        val fakeServer = module {
            single<HttpClient> { HttpClient(server) }
            single<AppInfo> { AppInfo("Rates", "1.0", "http://localhost/") }
        }
        return startKoin { modules(desktopModules(folder) + fakeServer) }.koin
    }

    private fun ComposeUiTest.waitForText(text: String) =
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun showsTheRates_andSavesThemForTheNextStart() = runSkikoComposeUiTest(size = Size(1100f, 760f)) {
        val koin = start()
        setContent { DesktopApp(koin) }
        waitForText("Bank")
        waitForText(koin.get<RateFormatter>().format(41.5f, RateType.USD))
        // On a window this large the chart is next to the rates.
        waitForText("Dollar / TL Graph")

        // As when the window closes.
        koin.get<RatesRepository>().setPolling(false)
        koin.awaitSaved()
        assertContains(File(folder, "settings.preferences_pb").readText(), "41.5")
    }

    private companion object {
        const val SOURCES = """{"sources":[{"id":1,"source":"BANK","name":"Bank","average":true,"enabledByDefault":true,
            "rates":["USD"],"color":{"light":"#D4AF37","dark":"#D4AF37"}}]}"""
        const val RATES = """{"sources":[{"source":"BANK","fetchedAt":1,"rates":[{"type":"USD","value":41.5}]}]}"""
    }
}
