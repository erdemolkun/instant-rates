package com.dynoapps.currencies

import android.content.Intent
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opens each screen on a real device, the way a user does, and checks the app stays resumed
 * without crashing. Back returns to the landing screen.
 */
@RunWith(AndroidJUnit4::class)
class ScreensSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun assertResumed() = assertEquals(Lifecycle.State.RESUMED, composeRule.activityRule.scenario.state)

    /** Opens the navigation sheet and taps [item]. */
    private fun openFromMenu(item: String) {
        composeRule.onNodeWithContentDescription("Menu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(item).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun landingScreen_opens() {
        assertResumed()
        // Give the providers time to fetch and render the first rates.
        Thread.sleep(8_000)
        assertResumed()
        Screenshots.take("landing")
    }

    @Test
    fun chartScreen_opens_andBackReturns() {
        openFromMenu("USD")
        composeRule.onNodeWithText("Dollar / TL Graph").assertExists()
        Thread.sleep(3_000)
        assertResumed()
        Screenshots.take("chart_usd")

        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Menu").assertExists()
    }

    /** As a rotation does; the open screens are saved and restored. */
    @Test
    fun theOpenScreen_isStillThereWhenTheActivityIsRecreated() {
        openFromMenu("USD")

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Dollar / TL Graph").assertExists()

        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Menu").assertExists()
    }

    @Test
    fun alarmsScreen_opens() {
        openFromMenu("Alarms")
        Thread.sleep(2_000)
        assertResumed()
        Screenshots.take("alarms")
    }

    @Test
    fun aboutScreen_opens() {
        openFromMenu("About")
        composeRule.onNodeWithText("Rate sources").assertExists()
        assertResumed()
        Screenshots.take("about")
    }

    @Test
    fun alarmNotificationIntent_opensAlarms_andBackReturns() {
        // What tapping an alarm notification sends; the activity is singleTask, so it arrives in
        // onNewIntent of the running activity.
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.startActivity(Intent(activity, MainActivity::class.java).setAction(MainActivity.ACTION_OPEN_ALARMS))
        }
        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithText("Alarms").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithContentDescription("Menu").assertDoesNotExist()
        assertResumed()

        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Menu").assertExists()
    }
}
