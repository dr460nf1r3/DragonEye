package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.ChartDescription
import org.dr460nf1r3.dragoneye.core.chart.ChartWithCursor
import org.dr460nf1r3.dragoneye.core.chart.MAX_ROW_HEIGHT
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.StatusHistory
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.cursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.samplesInRow
import org.dr460nf1r3.dragoneye.core.chart.data.statusHistoryModel
import org.dr460nf1r3.dragoneye.core.chart.data.style
import org.dr460nf1r3.dragoneye.core.chart.data.withBlocks
import org.dr460nf1r3.dragoneye.core.chart.describeStates
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingChart
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.TimelineOfDashboard
import org.dr460nf1r3.dragoneye.core.chart.panel.TimelinePlot
import org.dr460nf1r3.dragoneye.core.chart.panel.cursorRows
import org.dr460nf1r3.dragoneye.core.chart.panel.descriptionText
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent

// No screen has space for more, so there is no reason to calculate their blocks.
private const val MAX_SAMPLES = 1_000
private val LEAST_WIDTH = 2.dp

/** One block for each sample of each series. */
internal class StatusHistoryDrawing(
    private val content: StatusHistoryContent,
) : PlotDrawing {
    override val isZoomable: Boolean get() = true

    override fun completed(options: FieldOptions): FieldOptions = options.withBlocks(lineWidth = 1)

    @Composable
    override fun sentences(input: PlotInput): List<String> {
        val (samples, model) = rememberHistory(input) ?: return emptyList()
        val text =
            if (model == null) {
                tooMany(samples)
            } else {
                descriptionText(ChartDescription(title = "", series = describeStates(model, input.region)))
            }
        return listOf(text)
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        BoxWithConstraints(modifier) {
            val history = rememberHistory(input)
            val model = history?.model
            if (history == null) {
                CalculatingChart()
            } else if (model == null || history.samples > maxWidth / LEAST_WIDTH) {
                PanelMessage(tooMany(history.samples))
            } else {
                TimelineOfDashboard(
                    model = model,
                    style = content.style,
                    legend = content.legend,
                    rowsPerPage = content.rowsPerPage,
                    region = input.region,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    @Composable
    override fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        val (samples, model) = rememberHistory(input) ?: return CalculatingChart(Modifier.weight(1f))
        if (model == null) {
            PanelMessage(tooMany(samples), Modifier.weight(1f))
        } else {
            Zoomable(model, samples, view)
        }
    }

    // The message keeps the gestures, because a shorter time can have space for its samples.
    @Composable
    private fun ColumnScope.Zoomable(
        model: TimelineModel,
        samples: Int,
        view: ChartView,
    ) {
        ChartWithCursor(remember(model) { model.cursorRows() to model.cursorStops() }, view) { cursor, input ->
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                if (samples > maxWidth / LEAST_WIDTH) {
                    val area = Rect(offset = Offset.Zero, size = constraints.toSize())
                    PanelMessage(tooMany(samples), input(PlotFrame(area, model.window)))
                } else {
                    TimelinePlot(
                        model = model,
                        style = content.style,
                        region = view.region,
                        maxRowHeight = MAX_ROW_HEIGHT,
                        cursor = cursor,
                        input = input,
                    )
                }
            }
        }
    }

    @Composable
    private fun rememberHistory(input: PlotInput): StatusHistory? {
        val (fields, window, region) = input
        return rememberCalculated(fields.sumOf { it.field.column.size }, fields, window, region) {
            val samples = samplesInRow(fields, window)
            StatusHistory(samples, if (samples > MAX_SAMPLES) null else statusHistoryModel(fields, window, region))
        }
    }
}

@Composable
@ReadOnlyComposable
internal fun tooMany(samples: Int): String =
    pluralStringResource(R.plurals.chart_too_many_samples, count = samples, samples)

private fun Constraints.toSize() = Size(width = maxWidth.toFloat(), height = maxHeight.toFloat())
