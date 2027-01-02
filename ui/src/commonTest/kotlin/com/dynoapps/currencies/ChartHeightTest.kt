package com.dynoapps.currencies

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class ChartHeightTest {

    private fun height(width: Int, height: Int, room: Int = 200) =
        chartHeight(DpSize(width.dp, height.dp), room.dp).value.toInt()

    @Test
    fun largePhones_haveTheSameHeightBothWays() {
        assertEquals(480, height(400, 800, room = 600))
        assertEquals(480, height(800, 400))
    }

    @Test
    fun tablets_fillTheRoomThereIs_butAreNeverLowerThanPhones() {
        assertEquals(560, height(1280, 800, room = 560))
        assertEquals(1000, height(800, 1280, room = 1000))
        assertEquals(480, height(960, 600, room = 400))
    }

    @Test
    fun smallerPhones_haveLessInLandscape() {
        assertEquals(listOf(420, 240), listOf(height(360, 640), height(640, 360)))
        assertEquals(listOf(288, 216), listOf(height(320, 568), height(568, 320)))
        assertEquals(288, height(280, 600))
    }
}
