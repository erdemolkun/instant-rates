package dynoapps.exchange_rates.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code the app runs on its main path, so it is compiled ahead of time on install:
 * startup, the landing screen filling with live rates, and opening a rate's chart.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = PACKAGE_NAME, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()

        // Rate values look like "41,85 TL". They need the network, so their absence (sources
        // down, no connection) still leaves a usable startup profile.
        val rate = By.textEndsWith(" TL")
        if (device.wait(Until.hasObject(rate), RATES_TIMEOUT_MILLIS)) {
            device.findObject(rate)?.click()
            device.waitForIdle()
            device.pressBack()
            device.waitForIdle()
        }
    }

    private companion object {
        // The release build type has no application ID suffix.
        const val PACKAGE_NAME = "dynoapps.exchange_rates"
        const val RATES_TIMEOUT_MILLIS = 20_000L
    }
}
