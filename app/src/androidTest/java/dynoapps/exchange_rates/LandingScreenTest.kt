package dynoapps.exchange_rates

import androidx.compose.material3.Text
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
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
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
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
        RateRowState(RateType.USD, cards = listOf(altinUsd)),
        RateRowState(RateType.ONS_TRY, cards = emptyList()),
    )

    private var clickedRate: RateType? = null
    private var longClicked: Pair<RateType, RateCardState>? = null
    private var sourcesClicks = 0

    private fun showScreen(rows: List<RateRowState> = this.rows, window: DpSize? = null) {
        composeRule.setContent {
            val size = window?.let { DeviceConfigurationOverride.ForcedSize(it) } ?: DeviceConfigurationOverride { it() }
            DeviceConfigurationOverride(size) { RatesTheme {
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
                    chart = { rateType, modifier -> Text("Chart of $rateType", modifier) },
                )
            } }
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
    fun tappingTheIconOpensItsRateToo_butNotWithoutASource() {
        showScreen()

        composeRule.onNodeWithTag(LandingScreenTags.icon(RateType.USD)).performClick()

        assertEquals(RateType.USD, clickedRate)
        composeRule.onNodeWithTag(LandingScreenTags.icon(RateType.ONS_TRY)).assertDoesNotExist()
    }

    @Test
    fun onATablet_tappingAnIconShowsItsChartAndMarksItsRow() {
        showScreen(rows + RateRowState(RateType.EUR, cards = listOf(altinUsd)), window = DpSize(1280.dp, 800.dp))

        composeRule.onNodeWithTag(LandingScreenTags.icon(RateType.EUR)).performClick()

        composeRule.onNodeWithText("Chart of EUR").assertExists()
        composeRule.onNodeWithTag(LandingScreenTags.row(RateType.EUR)).assertIsSelected()
    }

    @Test
    fun onATablet_tappingACardShowsItsChartNextToTheRates() {
        val altinEur = altinUsd.copy(value = "55.7324 TL")
        showScreen(rows + RateRowState(RateType.EUR, cards = listOf(altinEur)), window = DpSize(1280.dp, 800.dp))
        composeRule.onNodeWithText("Chart of USD").assertExists()

        composeRule.onNodeWithTag(LandingScreenTags.card(RateType.EUR, altinEur.source, altinEur.valueType)).performClick()

        composeRule.onNodeWithText("Chart of EUR").assertExists()
        composeRule.onNodeWithText("Chart of USD").assertDoesNotExist()
        assertEquals(null, clickedRate)
    }

    @Test
    fun onAPhoneOnItsSide_thereIsNoChartNextToTheRates() {
        showScreen(window = DpSize(900.dp, 400.dp))

        composeRule.onNodeWithTag(LandingScreenTags.CHART_PANE).assertDoesNotExist()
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
