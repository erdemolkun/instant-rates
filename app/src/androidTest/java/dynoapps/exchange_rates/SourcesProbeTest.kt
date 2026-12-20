package dynoapps.exchange_rates

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dynoapps.exchange_rates.di.AppEntryPoint
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Fetches every rate source once, as the app does, through the rates server, and writes a report
 * to `files/sources-report.txt`, which the CI emulator job prints. It never fails: the server or a
 * source's site being down must not break CI. The report shows which sources still work.
 */
@RunWith(AndroidJUnit4::class)
class SourcesProbeTest {

    @Test
    fun probeAllSources() {
        val app = AppEntryPoint.from(ApplicationProvider.getApplicationContext())
        val sources = app.rateSources().sortedBy { it.source.id }

        val report = buildString {
            for (source in sources) {
                val name = app.sourcesRepository().source(source.source)?.name.orEmpty()
                val line = try {
                    val rates = runBlocking { source.fetch() }
                    if (rates.isEmpty()) {
                        "EMPTY  no recognised rates"
                    } else {
                        "OK     " + rates.joinToString { "${it.type.name}=${value(it)}" }
                    }
                } catch (e: Throwable) {
                    val cause = generateSequence(e) { it.cause }.last()
                    "ERROR  ${cause.javaClass.simpleName}: ${cause.message?.take(160)}"
                }
                appendLine("${name.padEnd(14)} $line")
            }
        }

        val dir = ApplicationProvider.getApplicationContext<App>().getExternalFilesDir(null)
        File(dir, "sources-report.txt").writeText(report)
    }

    private fun value(rate: Rate): String = when (rate) {
        is AvgRate -> rate.value.toString()
        is BuySellRate -> "${rate.buy}/${rate.sell}"
    }
}
