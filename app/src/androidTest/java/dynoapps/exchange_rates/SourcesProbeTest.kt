package dynoapps.exchange_rates

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dynoapps.exchange_rates.api.RatesServerClient
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.AvgRate
import dynoapps.exchange_rates.model.rates.BuySellRate
import dynoapps.exchange_rates.model.rates.Rate
import dynoapps.exchange_rates.provider.RateSourceFactory
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.mp.KoinPlatform

/**
 * Fetches every source the rates server lists once, as the app does, through the rates server, and writes a report
 * to `files/sources-report.txt`, which the CI emulator job prints. It never fails: the server or a
 * source's site being down must not break CI. The report shows which sources still work.
 */
@RunWith(AndroidJUnit4::class)
class SourcesProbeTest {

    @Test
    fun probeAllSources() {
        val koin = KoinPlatform.getKoin()
        val listed = runCatching { runBlocking { koin.get<RatesServerClient>().sources(BuildConfig.RATES_SERVER_URL) } }

        val report = buildString {
            listed.onFailure { appendLine("ERROR  no source list: $it") }
            for (info in listed.getOrNull()?.sources.orEmpty()) {
                val source = koin.get<RateSourceFactory>().create(SourceType(info.id, info.source))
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
                appendLine("${info.name.padEnd(14)} $line")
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
