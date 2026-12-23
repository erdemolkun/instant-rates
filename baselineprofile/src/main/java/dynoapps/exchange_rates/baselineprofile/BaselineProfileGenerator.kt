package dynoapps.exchange_rates.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code the app runs on its main paths, so it is compiled ahead of time on install.
 * [startup] also feeds the startup profile, which orders the dex files for a faster launch.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    /** Launch, with the landing screen filling with live rates. */
    @Test
    fun startup() = rule.collect(packageName = PACKAGE_NAME, includeInStartupProfile = true) {
        launchToRates()
    }

    /** Opening a rate's chart from the landing screen. */
    @Test
    fun chart() = rule.collect(packageName = PACKAGE_NAME) {
        if (!launchToRates()) return@collect
        // Tapping a rate opens its chart, titled e.g. "Dollar / TL Graph" (the emulator runs in English).
        device.findObject(RATE)?.click()
        if (device.wait(Until.hasObject(By.textEndsWith("Graph")), SCREEN_TIMEOUT_MILLIS)) {
            // Let the chart draw the rates it already has before leaving.
            Thread.sleep(CHART_DRAW_MILLIS)
        }
        device.pressBack()
        device.waitForIdle()
    }

    /**
     * Starts the app on the landing screen and waits for rates. They need the network, so this
     * returns false when none arrive (sources down, no connection).
     */
    private fun MacrobenchmarkScope.launchToRates(): Boolean {
        // Otherwise the notification permission dialog covers the screen on Android 13+.
        device.executeShellCommand("pm grant $PACKAGE_NAME android.permission.POST_NOTIFICATIONS")
        pressHome()
        startActivityAndWait()
        return device.wait(Until.hasObject(RATE), RATES_TIMEOUT_MILLIS)
    }

    private companion object {
        // The release build type has no application ID suffix.
        const val PACKAGE_NAME = "dynoapps.exchange_rates"
        const val RATES_TIMEOUT_MILLIS = 20_000L
        const val SCREEN_TIMEOUT_MILLIS = 10_000L
        const val CHART_DRAW_MILLIS = 3_000L

        /** A rate value, such as "41,85 TL". */
        val RATE = By.textEndsWith(" TL")
    }
}
