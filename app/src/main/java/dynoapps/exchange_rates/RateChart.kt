package dynoapps.exchange_rates

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.Axis
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.LineCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.LegendItem
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.ShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import com.patrykandpatrick.vico.compose.common.rememberHorizontalLegend
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import dynoapps.exchange_rates.data.SourceColor
import dynoapps.exchange_rates.model.rates.RateType
import dynoapps.exchange_rates.ui.compose.RatesTheme
import dynoapps.exchange_rates.ui.compose.tabularNumbers
import dynoapps.exchange_rates.util.RateValueFormat
import kotlin.time.Instant
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime

/**
 * Shows [state] in this chart model. Runs the conversion off the main thread; call it for each
 * new state, one at a time.
 */
suspend fun CartesianChartModelProducer.show(state: ChartUiState) {
    // Vico can't draw an empty line, so lines without points are left out; the extras keep the
    // colours, names and window that go with this exact set of lines.
    val shown = state.series.filter { it.points.isNotEmpty() }
    if (shown.isEmpty()) return
    runTransaction {
        lineModel { shown.forEach { line -> series(x = line.points.map { it.seconds }, y = line.points.map { it.value }) } }
        extras {
            it[LinesKey] = shown.map { it.line }
            it[WindowKey] = (state.endSeconds - state.windowSeconds)..state.endSeconds
        }
    }
}

/**
 * The live line chart of [modelProducer] (filled with [show]), with values formatted for
 * [rateType] and times counted from [startMillis]. It always fits the current time window, so new
 * rates appear on the right; pressing the chart shows the values at that time.
 */
@Composable
fun RateChart(
    modelProducer: CartesianChartModelProducer,
    startMillis: Long,
    rateType: RateType,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {

    ProvideVicoTheme(rememberM3VicoTheme(lineColor = MaterialTheme.colorScheme.outlineVariant, textColor = MaterialTheme.colorScheme.onSurface)) {
        val rateFormat = remember { RateValueFormat() }
        val legendLabel = rememberTextComponent(
            style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            padding = Insets(end = 8.dp),
        )
        val axisLabel = rememberAxisLabelComponent(
            style = MaterialTheme.typography.labelMedium.tabularNumbers.copy(color = MaterialTheme.colorScheme.onSurface),
        )
        val markerLabel = rememberTextComponent(
            style = MaterialTheme.typography.labelMedium.tabularNumbers.copy(color = MaterialTheme.colorScheme.inverseOnSurface),
            padding = Insets(horizontal = 6.dp, vertical = 4.dp),
            background = rememberShapeComponent(Fill(MaterialTheme.colorScheme.inverseSurface), MaterialTheme.shapes.extraSmall),
        )
        // Looked up here, so the lines change with the theme.
        val color = RatesTheme.sourceColors
        val lines = remember(color) { LineCache(color) }
        val legendItems = remember(legendLabel, color) { HashMap<ChartData.Line, LegendItem>() }
        val timeFormat = remember(startMillis) { TimeLabels(startMillis) }
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(
                    lineProvider = lines,
                    pointSpacing = 1.dp,
                    rangeProvider = WindowRange,
                ),
                endAxis = VerticalAxis.rememberEnd(
                    label = axisLabel,
                    valueFormatter = remember(rateType) {
                        CartesianValueFormatter { _, value, _ -> rateFormat.format(value.toFloat(), rateType) }
                    },
                    itemPlacer = remember { VerticalAxis.ItemPlacer.count(count = { 5 }) },
                ),
                bottomAxis = HorizontalAxis.rememberBottom(
                    label = axisLabel,
                    valueFormatter = timeFormat,
                    itemPlacer = remember {
                        HorizontalAxis.ItemPlacer.aligned(
                            spacing = { extras -> extras.window().let { ((it.last - it.first) / TIME_LABELS).toInt().coerceAtLeast(1) } },
                        )
                    },
                    guideline = null,
                ),
                marker = rememberDefaultCartesianMarker(
                    label = markerLabel,
                    valueFormatter = remember(rateType) {
                        DefaultCartesianMarker.ValueFormatter { _, targets ->
                            targets.flatMap { (it as? LineCartesianLayerMarkerTarget)?.points.orEmpty() }
                                .map { rateFormat.format(it.entry.y.toFloat(), rateType) }
                                .distinct()
                                .joinToString(", ")
                        }
                    },
                ),
                legend = rememberHorizontalLegend(
                    items = { extras ->
                        extras.getOrNull(LinesKey).orEmpty().forEach { line ->
                            add(
                                legendItems.getOrPut(line) {
                                    LegendItem(dot(color(line.color), hollow = line.dashed), legendLabel, line.name)
                                },
                            )
                        }
                    },
                    padding = Insets(top = 12.dp),
                ),
                // Chart x values are whole seconds.
                getXStep = { _, _, _ -> 1.0 },
            ),
            modelProducer = modelProducer,
            modifier = modifier.semantics { this.contentDescription = contentDescription },
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            zoomState = rememberVicoZoomState(
                zoomEnabled = false,
                initialZoom = Zoom.Content,
                minZoom = Zoom.Content,
                maxZoom = Zoom.Content,
            ),
            animationSpec = null,
        )
    }
}

/** The lines and time window of the chart's current model, set with it in the same transaction. */
private val LinesKey = ExtraStore.Key<List<ChartData.Line>>()
private val WindowKey = ExtraStore.Key<LongRange>()

private fun ExtraStore.window(): LongRange = getOrNull(WindowKey) ?: 0L..1L

private const val TIME_LABELS = 4

/** A dot in [color]; a ring for dashed lines, so the legend tells them from solid ones. */
private fun dot(color: Color, hollow: Boolean) =
    if (hollow) ShapeComponent(Fill.Transparent, CircleShape, strokeFill = Fill(color), strokeThickness = 1.5.dp)
    else ShapeComponent(Fill(color), CircleShape)

/** One line style per look, matched to the model's lines through [LinesKey]. */
private class LineCache(private val lookup: (SourceColor) -> Color) : LineCartesianLayer.LineProvider {
    private val byLook = HashMap<Pair<Color, Boolean>, LineCartesianLayer.Line>()

    override fun getLine(seriesKey: Any, seriesIndex: Int, extraStore: ExtraStore): LineCartesianLayer.Line {
        val line = extraStore.getOrNull(LinesKey)?.getOrNull(seriesIndex)
        val color = line?.let { lookup(it.color) } ?: Color.Gray
        val dashed = line?.dashed == true
        return byLook.getOrPut(color to dashed) {
            LineCartesianLayer.Line(
                fill = LineCartesianLayer.LineFill.single(Fill(color)),
                stroke = if (dashed) LineCartesianLayer.LineStroke.Dashed(dashLength = 5.dp, gapLength = 3.dp) else LineCartesianLayer.LineStroke.Continuous(),
                pointProvider = LineCartesianLayer.PointProvider.single(
                    LineCartesianLayer.Point(dot(color, hollow = dashed), size = 5.dp),
                ),
            )
        }
    }
}

/**
 * The x range is the current time window, so the chart always spans it, even with a single point.
 * The y range is the values' range with some room around it, instead of starting at zero.
 */
private object WindowRange : CartesianLayerRangeProvider {
    override fun getMinX(minX: Double, maxX: Double, extraStore: ExtraStore) = extraStore.window().first.toDouble()

    override fun getMaxX(minX: Double, maxX: Double, extraStore: ExtraStore) = extraStore.window().last.toDouble()

    override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore) = minY - padding(minY, maxY)

    override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore) = maxY + padding(minY, maxY)

    private fun padding(minY: Double, maxY: Double) = maxOf((maxY - minY) * 0.1, maxY * 0.0005, 0.0001)
}

/** Chart times, which are seconds since [startMillis], as clock times such as "14:05:30". */
private class TimeLabels(private val startMillis: Long) : CartesianValueFormatter {
    private val timeZone = TimeZoneContext.System.currentTimeZone()

    override fun format(
        context: CartesianMeasuringContext,
        value: Double,
        verticalAxisPosition: Axis.Position.Vertical?,
    ): CharSequence = clockTime(startMillis + value.toLong() * 1000, timeZone)
}

private val ClockTimeFormat = LocalTime.Format {
    hour()
    char(':')
    minute()
    char(':')
    second()
}

/** The time of day at [epochMillis] in [timeZone], on a 24-hour clock with seconds, such as "14:05:30". */
internal fun clockTime(epochMillis: Long, timeZone: TimeZone): String =
    Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone).time.format(ClockTimeFormat)
