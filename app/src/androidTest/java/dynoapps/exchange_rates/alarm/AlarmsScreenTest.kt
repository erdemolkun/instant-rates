package dynoapps.exchange_rates.alarm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import dynoapps.exchange_rates.R
import dynoapps.exchange_rates.Screenshots
import dynoapps.exchange_rates.data.SourceColor
import dynoapps.exchange_rates.ui.compose.RatesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun item(id: Long, enabled: Boolean = true) = AlarmItemState(
        id = id,
        isAbove = true,
        value = "50.30 TL",
        rateIcon = R.drawable.ic_dollar,
        sourceName = "Altın.in",
        sourceColor = SourceColor(0xFFD4AF37.toInt(), 0xFFD4AF37.toInt()),
        isEnabled = enabled,
    )

    /** Shows [initial] with state handled like the ViewModel does, minus the repository. */
    private fun showScreen(initial: List<AlarmItemState>, alarmsEnabled: Boolean = true) {
        composeRule.setContent {
            var items by mutableStateOf(initial)
            var enabled by mutableStateOf(alarmsEnabled)
            RatesTheme {
                AlarmsScreen(
                    items = items,
                    alarmsEnabled = enabled,
                    onAlarmsEnabledChange = { enabled = it },
                    onAlarmEnabledChange = { id, on -> items = items.map { if (it.id == id) it.copy(isEnabled = on) else it } },
                    onDelete = { id -> items = items.filterNot { it.id == id } },
                    onAdd = {},
                    onBack = {},
                )
            }
        }
    }

    @Test
    fun showsTheEmptyStateWithoutAlarms() {
        showScreen(emptyList())

        composeRule.onNodeWithTag(AlarmsScreenTags.EMPTY).assertIsDisplayed()
        composeRule.onNodeWithTag(AlarmsScreenTags.LIST).assertDoesNotExist()
    }

    @Test
    fun togglingAnAlarmSwitchesItOff() {
        showScreen(listOf(item(1)))

        composeRule.onNodeWithTag(AlarmsScreenTags.itemSwitch(1)).assertIsOn().performClick()

        composeRule.onNodeWithTag(AlarmsScreenTags.itemSwitch(1)).assertIsOff()
    }

    @Test
    fun theMasterSwitchSaysWhatOffMeans_andAlarmsCanStillBeChanged() {
        showScreen(listOf(item(1)))
        val hint = composeRule.onNodeWithText("No alarm can alert you while this is off.")
        hint.assertDoesNotExist()

        composeRule.onNodeWithTag(AlarmsScreenTags.MASTER_SWITCH).assertIsOn().performClick().assertIsOff()

        composeRule.onNodeWithText("No alarm can alert you while this is off.").assertIsDisplayed()
        composeRule.onNodeWithTag(AlarmsScreenTags.itemSwitch(1)).assertIsOn().performClick().assertIsOff()
    }

    @Test
    fun theAddButtonShrinksToItsIconWhenTheListScrolls() {
        showScreen((1L..30L).map { item(it) })
        val button = composeRule.onNodeWithContentDescription("Add Alarm").assertIsDisplayed()
        val fullWidth = button.getBoundsInRoot().width

        composeRule.onNodeWithTag(AlarmsScreenTags.LIST).performScrollToIndex(20)

        button.assertIsDisplayed()
        assertTrue(button.getBoundsInRoot().width < fullWidth)
    }

    @Test
    fun swipingAnAlarmAcrossDeletesIt_butNotAShortSwipe() {
        showScreen(listOf(item(1), item(2)))
        val alarm = composeRule.onNodeWithTag(AlarmsScreenTags.item(1))

        // Too short: it goes back.
        alarm.performTouchInput { down(centerRight); moveBy(Offset(-width * 0.25f, 0f), delayMillis = 500) }
        composeRule.waitForIdle()
        Screenshots.take("alarm_swipe")
        alarm.performTouchInput { advanceEventTime(500); up() }
        alarm.assertIsDisplayed()

        alarm.performTouchInput { swipeLeft() }
        alarm.assertDoesNotExist()
        composeRule.onNodeWithTag(AlarmsScreenTags.item(2)).assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun screenReadersCanRemoveAnAlarm_andTheLastOneLeavesTheEmptyState() {
        showScreen(listOf(item(1)))

        composeRule.onNodeWithTag(AlarmsScreenTags.itemSwitch(1)).performCustomAccessibilityActionWithLabel("Remove")

        composeRule.onNodeWithTag(AlarmsScreenTags.EMPTY).assertIsDisplayed()
    }

    @Test
    fun theMasterSwitchReportsChanges() {
        var reported: Boolean? = null
        composeRule.setContent {
            RatesTheme {
                AlarmsScreen(
                    items = listOf(item(1)),
                    alarmsEnabled = true,
                    onAlarmsEnabledChange = { reported = it },
                    onAlarmEnabledChange = { _, _ -> },
                    onDelete = {},
                    onAdd = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag(AlarmsScreenTags.MASTER_SWITCH).performClick()

        assertEquals(false, reported)
    }

    @Test
    fun withNotificationsOff_explainsAndOffersToTurnThemOn() {
        var turnOnClicks = 0
        composeRule.setContent {
            RatesTheme {
                AlarmsScreen(
                    items = listOf(item(1)),
                    alarmsEnabled = true,
                    onAlarmsEnabledChange = {},
                    onAlarmEnabledChange = { _, _ -> },
                    onDelete = {},
                    onAdd = {},
                    onBack = {},
                    notificationsOff = true,
                    onTurnOnNotifications = { turnOnClicks++ },
                )
            }
        }

        composeRule.onNodeWithTag(AlarmsScreenTags.NOTIFICATIONS_OFF).assertIsDisplayed()
        composeRule.onNodeWithText("Turn on").performClick()

        assertEquals(1, turnOnClicks)
    }
}
