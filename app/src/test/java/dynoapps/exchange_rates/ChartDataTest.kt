package dynoapps.exchange_rates

import dynoapps.exchange_rates.data.SourceColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartDataTest {

    private val start = 1_000_000L
    private val window = 200L
    private fun data() = ChartData(listOf(ChartData.Line("Altın.in", SourceColor(1, 1)), ChartData.Line("TCMB Sell", SourceColor(2, 2))), start)
    private fun ChartData.addAt(line: Int, seconds: Long, value: Float = 41f) =
        add(line, value, start + seconds * 1000, window)

    private fun ChartUiState.points(line: Int) = series[line].points.map { it.seconds to it.value }

    @Test
    fun pointsAreSecondsSinceTheStart_perLine() {
        val data = data()
        data.addAt(0, 10, 41.5f)
        data.addAt(1, 12, 41.7f)

        val state = data.state(window)
        assertEquals(listOf(10L to 41.5f), state.points(0))
        assertEquals(listOf(12L to 41.7f), state.points(1))
        assertEquals(12L, state.endSeconds)
        assertEquals("TCMB Sell", state.series[1].line.name)
    }

    @Test
    fun parseErrorsAndRatesFromBeforeTheStartAreSkipped() {
        val data = data()
        assertFalse(data.add(0, 0.1f, start + 1000, window))
        assertFalse(data.add(0, 41f, start - 1000, window))
        assertFalse(data.add(5, 41f, start + 1000, window))
        assertFalse(data.state(window).hasData)
    }

    @Test
    fun twoFetchesInOneSecond_keepTheNewerValue() {
        val data = data()
        data.add(0, 41f, start + 5_100, window)
        data.add(0, 42f, start + 5_900, window)
        assertEquals(listOf(5L to 42f), data.state(window).points(0))
    }

    @Test
    fun lateFetches_stayInTimeOrder() {
        val data = data()
        data.addAt(0, 20)
        data.addAt(0, 10)
        data.addAt(0, 30)
        assertEquals(listOf(10L, 20L, 30L), data.state(window).points(0).map { it.first })
    }

    @Test
    fun stateHoldsOnlyTheCurrentWindow_butLongerWindowsStillHaveHistory() {
        val data = data()
        (0L..600L step 100).forEach { data.addAt(0, it) }

        assertEquals(listOf(400L, 500L, 600L), data.state(window).points(0).map { it.first })
        // Three windows are kept, so a longer interval chosen later has history to show.
        assertEquals(listOf(0L, 100L, 200L, 300L, 400L, 500L, 600L), data.state(window * 3).points(0).map { it.first })
    }

    @Test
    fun pointsOlderThanThreeWindowsAreDropped() {
        val data = data()
        data.addAt(0, 0)
        assertTrue(data.addAt(0, window * 3 + 1))
        assertEquals(listOf(window * 3 + 1), data.state(window * 10).points(0).map { it.first })
    }
}
