package dynoapps.exchange_rates

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import dynoapps.exchange_rates.ui.compose.RatesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChartScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsTheRateAndInterval_andPullingDownRefreshes() {
        var refreshes = 0
        composeRule.setContent {
            RatesTheme {
                ChartScreen(
                    title = "Dollar / TL Graph",
                    interval = "10 secs",
                    isRefreshing = false,
                    onRefresh = { refreshes++ },
                    onBack = {},
                    onIntervalClick = {},
                    onSourcesClick = {},
                    chart = { modifier -> Box(modifier) },
                )
            }
        }
        composeRule.onNodeWithText("Dollar / TL Graph").assertIsDisplayed()
        composeRule.onNodeWithText("Data update interval 10 secs").assertIsDisplayed()

        composeRule.onNodeWithTag(ChartScreenTags.CHART).performTouchInput { swipeDown() }

        composeRule.runOnIdle { assertEquals(1, refreshes) }
    }
}
