package dynoapps.exchange_rates

import androidx.annotation.ColorRes

/** A chart value: [seconds] since the chart's start, and the rate. */
data class ChartPoint(val seconds: Long, val value: Float)

/** One chart line, such as "Bloomberg HT Sell", with its points from oldest to newest. */
data class ChartSeries(val line: ChartData.Line, val points: List<ChartPoint>)

/**
 * What the chart shows: the lines with their points in the [windowSeconds] up to [endSeconds],
 * which is the newest point's time. Times are seconds since [startMillis].
 */
data class ChartUiState(
    val startMillis: Long,
    val windowSeconds: Long,
    val endSeconds: Long,
    val series: List<ChartSeries>,
) {
    val hasData: Boolean
        get() = series.any { it.points.isNotEmpty() }
}

/**
 * Collects live rates into chart lines. Each line keeps the points of three [windowSeconds] (so
 * a longer interval chosen later still has history to show); [state] holds only the current window.
 * Not thread-safe: use from one thread.
 */
class ChartData(
    private val lines: List<Line>,
    /** Chart times are seconds since this; rates fetched earlier are left out. */
    val startMillis: Long,
) {
    /** A line's name and look: [dashed] tells two lines of one colour apart. */
    data class Line(val name: String, @ColorRes val colorRes: Int, val dashed: Boolean = false)

    private val points: List<ArrayDeque<ChartPoint>> = lines.map { ArrayDeque() }
    private var endSeconds = 0L

    /**
     * Adds [value], fetched at [millis], to the line at [lineIndex]. Returns whether it was added:
     * values this small are parse errors, not rates.
     */
    fun add(lineIndex: Int, value: Float, millis: Long, windowSeconds: Long): Boolean {
        val line = points.getOrNull(lineIndex) ?: return false
        if (value < MIN_VALUE || millis < startMillis) return false
        val seconds = (millis - startMillis) / 1000
        // Two fetches within one second take the same place on the chart: keep the newer value.
        if (line.lastOrNull()?.seconds == seconds) line.removeLast()
        // Fetches can finish out of order; keep each line sorted by time.
        val index = line.indexOfLast { it.seconds < seconds } + 1
        line.add(index, ChartPoint(seconds, value))
        endSeconds = maxOf(endSeconds, seconds)
        while (line.first().seconds < endSeconds - windowSeconds * KEPT_WINDOWS) line.removeFirst()
        return true
    }

    /** The lines with their points in the [windowSeconds] up to the newest point. */
    fun state(windowSeconds: Long): ChartUiState = ChartUiState(
        startMillis = startMillis,
        windowSeconds = windowSeconds,
        endSeconds = endSeconds,
        series = lines.mapIndexed { index, line ->
            ChartSeries(line, points[index].filter { it.seconds >= endSeconds - windowSeconds })
        },
    )

    private companion object {
        const val MIN_VALUE = 0.2f
        const val KEPT_WINDOWS = 3
    }
}
