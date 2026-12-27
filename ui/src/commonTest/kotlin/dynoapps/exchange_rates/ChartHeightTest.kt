package dynoapps.exchange_rates

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class ChartHeightTest {

    private fun height(width: Int, height: Int) = chartHeight(DpSize(width.dp, height.dp)).value.toInt()

    @Test
    fun largePhonesAndTablets_haveTheSameHeightBothWays() {
        assertEquals(480, height(400, 800))
        assertEquals(480, height(800, 400))
    }

    @Test
    fun smallerPhones_haveLessInLandscape() {
        assertEquals(listOf(420, 240), listOf(height(360, 640), height(640, 360)))
        assertEquals(listOf(288, 216), listOf(height(320, 568), height(568, 320)))
        assertEquals(288, height(280, 600))
    }
}
