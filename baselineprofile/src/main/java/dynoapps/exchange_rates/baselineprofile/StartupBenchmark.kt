package dynoapps.exchange_rates.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Measures cold startup without ahead-of-time compilation and with the baseline profile, which
 * shows what the profile gains:
 *   ./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest \
 *     -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=Macrobenchmark
 * Use a physical device for real numbers; emulators need
 * -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR.
 */
@RunWith(Parameterized::class)
class StartupBenchmark(private val compilationMode: CompilationMode) {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun coldStartup() = rule.measureRepeated(
        packageName = PACKAGE_NAME,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = compilationMode,
        iterations = 10,
        startupMode = StartupMode.COLD,
        setupBlock = {
            // Otherwise the notification permission dialog appears over the first frame.
            device.executeShellCommand("pm grant $PACKAGE_NAME android.permission.POST_NOTIFICATIONS")
            pressHome()
        },
    ) {
        startActivityAndWait()
    }

    companion object {
        // The release build type has no application ID suffix.
        private const val PACKAGE_NAME = "dynoapps.exchange_rates"

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun compilationModes(): List<CompilationMode> = listOf(
            CompilationMode.None(),
            CompilationMode.Partial(BaselineProfileMode.Require),
        )
    }
}
