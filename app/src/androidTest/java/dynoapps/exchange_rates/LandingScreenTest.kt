package dynoapps.exchange_rates

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.model.rates.ValueType
import dynoapps.exchange_rates.ui.compose.RatesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LandingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val altinUsd = RateCardState(source = SourceType(1, "ALTININ"), valueType = ValueType.AVG, title = "Altın.in", value = "50.2553 TL")

    private val rows = listOf(
        RateRowState(RateType.USD, R.drawable.ic_dollar, insetIcon = true, cards = listOf(altinUsd)),
        RateRowState(RateType.ONS_TRY, R.drawable.ic_gold, insetIcon = false, cards = emptyList()),
    )

    private var clickedRate: RateType? = null
    private var longClicked: Pair<RateType, RateCardState>? = null
    private var sourcesClicks = 0

    private fun showScreen(rows: List<RateRowState> = this.rows) {
        composeRule.setContent {
            RatesTheme {
                LandingScreen(
                    sourcesStatus = SourcesStatus.READY,
                    rows = rows,
                    intervalSelection = "10 secs",
                    onCardClick = { clickedRate = it },
                    onCardLongClick = { rateType, card -> longClicked = rateType to card },
                    onMenuClick = {},
                    onIntervalClick = {},
                    onSourcesClick = { sourcesClicks++ },
                    onAddAlarmClick = {},
                )
            }
        }
    }

    @Test
    fun showsCardValuesAndTheNoProviderMessage() {
        showScreen()

        composeRule.onNodeWithText("50.2553 TL").assertIsDisplayed()
        composeRule.onNodeWithTag(LandingScreenTags.noProvider(RateType.ONS_TRY)).assertIsDisplayed()
        composeRule.onNodeWithTag(LandingScreenTags.noProvider(RateType.USD)).assertDoesNotExist()
    }

    @Test
    fun tappingACardOpensItsRateAndLongPressOffersAnAlarm() {
        showScreen()
        val card = composeRule.onNodeWithTag(LandingScreenTags.card(RateType.USD, altinUsd.source, altinUsd.valueType))

        card.performClick()
        card.performTouchInput { longClick() }

        assertEquals(RateType.USD, clickedRate)
        assertEquals(RateType.USD to altinUsd, longClicked)
    }

    @Test
    fun theToolbarCollapsesToTheAddButtonOnScrollingDown_andOpensOnScrollingUp() {
        showScreen(List(20) { rows.first() })
        composeRule.onNodeWithContentDescription("Menu").assertIsDisplayed()

        composeRule.onRoot().performTouchInput { swipeUp() }
        composeRule.onNodeWithContentDescription("Menu").assertIsNotDisplayed()
        composeRule.onNodeWithContentDescription("Add Alarm").assertIsDisplayed()

        composeRule.onRoot().performTouchInput { swipeDown(startY = centerY, endY = bottom - 1) }
        composeRule.onNodeWithContentDescription("Menu").assertIsDisplayed()
    }

    @Test
    fun theSettingsIconInTheMessageOpensTheSources() {
        showScreen()

        composeRule.onNodeWithTag(LandingScreenTags.NO_PROVIDER_SOURCES, useUnmergedTree = true).performClick()

        assertEquals(1, sourcesClicks)
    }
}
