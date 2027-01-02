package com.dynoapps.currencies.alarm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dynoapps.currencies.Screenshots
import com.dynoapps.currencies.data.SourceColor
import com.dynoapps.currencies.model.rates.RateType
import com.dynoapps.currencies.ui.compose.RatesTheme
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
        rateType = RateType.USD,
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

    private fun alarm(id: Long) = composeRule.onNodeWithTag(AlarmsScreenTags.item(id))

    private fun deleteButton(id: Long) = composeRule.onNodeWithTag(AlarmsScreenTags.itemDelete(id))

    @Test
    fun swipingAnAlarmOnlyUncoversItsDeleteButton_whichDeletesIt() {
        showScreen(listOf(item(1), item(2)))
        val start = alarm(1).getUnclippedBoundsInRoot().left
        deleteButton(1).assertDoesNotExist()

        // All the way across, and once more: it still stops at the button.
        alarm(1).performTouchInput { swipeLeft() }
        alarm(1).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        Screenshots.take("alarm_swipe")
        assertEquals(76f, (start - alarm(1).getUnclippedBoundsInRoot().left).value, 1f)

        deleteButton(1).assertIsDisplayed().performClick()
        alarm(1).assertDoesNotExist()
        alarm(2).assertIsDisplayed()
        deleteButton(2).assertDoesNotExist()
    }

    @Test
    fun longPressingAnAlarmUncoversItsDeleteButtonToo() {
        showScreen(listOf(item(1), item(2)))

        alarm(1).performTouchInput { longClick(center) }
        deleteButton(1).assertIsDisplayed()

        alarm(2).performTouchInput { longClick(center) }
        deleteButton(1).assertDoesNotExist()
        deleteButton(2).assertIsDisplayed().performClick()
        alarm(2).assertDoesNotExist()
        alarm(1).assertIsDisplayed()
    }

    @Test
    fun aShortSwipe_goesBack() {
        showScreen(listOf(item(1)))

        alarm(1).performTouchInput {
            down(centerRight)
            // Quick enough not to be a long press, and less than half of the way.
            repeat(5) { moveBy(Offset(-8.dp.toPx(), 0f), delayMillis = 40) }
            advanceEventTime(500)
            up()
        }

        deleteButton(1).assertDoesNotExist()
        alarm(1).assertIsDisplayed()
    }

    @Test
    fun theDeleteButtonIsCoveredAgain_byASwipeBackOrATap() {
        showScreen(listOf(item(1), item(2)))

        alarm(1).performTouchInput { swipeLeft() }
        deleteButton(1).assertIsDisplayed()
        // Its left edge is off the screen now.
        alarm(1).performTouchInput { swipeRight(startX = centerX) }
        deleteButton(1).assertDoesNotExist()

        alarm(1).performTouchInput { swipeLeft() }
        alarm(1).performTouchInput { click(center) }
        deleteButton(1).assertDoesNotExist()

        // A tap elsewhere also does what it does otherwise.
        alarm(1).performTouchInput { swipeLeft() }
        composeRule.onNodeWithTag(AlarmsScreenTags.itemSwitch(2)).performClick().assertIsOff()
        deleteButton(1).assertDoesNotExist()
        alarm(1).assertIsDisplayed()
    }

    @Test
    fun onlyOneDeleteButtonShowsAtATime() {
        showScreen(listOf(item(1), item(2)))

        alarm(1).performTouchInput { swipeLeft() }
        alarm(2).performTouchInput { swipeLeft() }

        deleteButton(1).assertDoesNotExist()
        deleteButton(2).assertIsDisplayed()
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
