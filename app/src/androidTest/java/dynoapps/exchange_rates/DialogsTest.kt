package dynoapps.exchange_rates

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dynoapps.exchange_rates.alarm.AddAlarmDialog
import dynoapps.exchange_rates.data.CurrencySource
import dynoapps.exchange_rates.data.SourceColor
import dynoapps.exchange_rates.data.SourceType
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.compose.SourcesDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Dialogs report what was chosen, and stay open and say what's wrong until it is valid. */
@RunWith(AndroidJUnit4::class)
class DialogsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sources = listOf("Source A", "Source B").mapIndexed { index, name ->
        CurrencySource(name, SourceType(index + 1), SourceColor(0, 0), index == 0, listOf(RateType.USD), isAverage = true)
    }

    @Test
    fun sources_needAtLeastOne() {
        val applied = mutableListOf<Set<SourceType>>()
        composeRule.setContent { RatesTheme { SourcesDialog(sources, onApply = { applied += it }, onDismiss = {}) } }
        val error = composeRule.onNodeWithText("Select at least one source.")

        composeRule.onNodeWithText("Source A").assertIsOn().performClick()
        composeRule.onNodeWithText("Apply").performClick()
        error.assertIsDisplayed()
        assertEquals(emptyList<Set<SourceType>>(), applied)

        composeRule.onNodeWithText("Source B").performClick()
        error.assertDoesNotExist()
        composeRule.onNodeWithText("Apply").performClick()
        assertEquals(listOf(setOf(SourceType(2))), applied)
    }

    @Test
    fun anAlarm_needsAValue() {
        val added = mutableListOf<Pair<Float, Boolean>>()
        composeRule.setContent {
            RatesTheme {
                AddAlarmDialog(
                    sources = sources,
                    initialSource = SourceType(1),
                    initialRateType = RateType.USD,
                    initialValue = "50",
                    onAdd = { value, isAbove, _, _ -> added += value to isAbove },
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithText("50").performTextClearance()
        composeRule.onNodeWithText("Add").performClick()
        composeRule.onNodeWithText("Check Value").assertIsDisplayed()
        assertEquals(emptyList<Pair<Float, Boolean>>(), added)

        composeRule.onNodeWithText("Enter Value").performTextInput("42")
        composeRule.onNodeWithText("Above").assertIsOn()
        composeRule.onNodeWithText("Below").performClick()
        composeRule.onNodeWithText("Above").assertIsOff()
        composeRule.onNodeWithText("Add").performClick()
        assertEquals(listOf(42f to false), added)
    }

    @Test
    fun anAlarm_isForTheSourcePickedInTheMenu() {
        val added = mutableListOf<SourceType>()
        composeRule.setContent {
            RatesTheme {
                AddAlarmDialog(
                    sources = sources,
                    initialSource = SourceType(1),
                    initialRateType = RateType.USD,
                    initialValue = "50",
                    onAdd = { _, _, source, _ -> added += source },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Source A").performClick()
        composeRule.onNodeWithText("Source B").assertIsDisplayed()
        Screenshots.take("source_menu")
        composeRule.onNodeWithText("Source B").performClick()
        composeRule.onNodeWithText("Add").performClick()

        assertEquals(listOf(SourceType(2)), added)
    }
}
