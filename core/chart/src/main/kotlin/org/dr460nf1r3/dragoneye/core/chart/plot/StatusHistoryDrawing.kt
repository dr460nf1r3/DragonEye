package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.ChartDescription
import org.dr460nf1r3.dragoneye.core.chart.ChartWithCursor
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.CursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.StatusHistory
import org.dr460nf1r3.dragoneye.core.chart.data.TimelineModel
import org.dr460nf1r3.dragoneye.core.chart.data.cursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.margin
import org.dr460nf1r3.dragoneye.core.chart.data.samplesInRow
import org.dr460nf1r3.dragoneye.core.chart.data.statusHistoryModel
import org.dr460nf1r3.dragoneye.core.chart.data.style
import org.dr460nf1r3.dragoneye.core.chart.data.withBlocks
import org.dr460nf1r3.dragoneye.core.chart.describeStates
import org.dr460nf1r3.dragoneye.core.chart.draw.PlotFrame
import org.dr460nf1r3.dragoneye.core.chart.panel.CalculatingPanel
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.CursorRow
import org.dr460nf1r3.dragoneye.core.chart.panel.LargeTimelinePlot
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.chart.panel.StateTimelinePanel
import org.dr460nf1r3.dragoneye.core.chart.panel.TimelinePage
import org.dr460nf1r3.dragoneye.core.chart.panel.allRows
import org.dr460nf1r3.dragoneye.core.chart.panel.cursorRows
import org.dr460nf1r3.dragoneye.core.chart.panel.descriptionText
import org.dr460nf1r3.dragoneye.core.chart.panel.pageFor
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberCalculated
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.ui.share.PictureNeeds
import org.dr460nf1r3.dragoneye.core.ui.share.isInPicture
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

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
        val (samples, series) = rememberHistory(input) { describeStates(it, input.region) } ?: return emptyList()
        val text =
            if (series ==
                null
            ) {
                tooMany(samples)
            } else {
                descriptionText(ChartDescription(title = "", series = series))
            }
        return listOf(text)
    }

    @Composable
    override fun Small(
        input: PlotInput,
        modifier: Modifier,
    ) {
        val isPicture = isInPicture
        BoxWithConstraints(modifier) {
            val history =
                rememberHistory(input) { model ->
                    model.pageFor(
                        isPicture = isPicture,
                        rowsPerPage = content.rowsPerPage,
                        legend = content.legend,
                        region = input.region,
                    )
                }
            PictureNeeds { DpSize(width = LEAST_WIDTH * (history?.samples ?: 0) - maxWidth, height = 0.dp) }
            val page = history?.shown
            if (history == null) {
                CalculatingPanel()
            } else if (page == null || history.samples > maxWidth / LEAST_WIDTH) {
                PanelMessage(tooMany(history.samples))
            } else {
                StateTimelinePanel(
                    page = page,
                    style = content.style,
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
        val history = rememberHistory(input) { it.allRows(input.region) to (it.cursorRows() to it.cursorStops()) }
        if (history == null) {
            CalculatingPanel(Modifier.weight(1f))
        } else if (history.shown == null) {
            PanelMessage(tooMany(history.samples), Modifier.weight(1f))
        } else {
            val (page, values) = history.shown
            Zoomable(page = page, values = values, samples = history.samples, view = view)
        }
    }

    // The message keeps the gestures, because a shorter time can have space for its samples.
    @Composable
    private fun ColumnScope.Zoomable(
        page: TimelinePage,
        values: Pair<StableList<CursorRow>, CursorStops>,
        samples: Int,
        view: ChartView,
    ) {
        ChartWithCursor(values, view) { cursor, input ->
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                if (samples > maxWidth / LEAST_WIDTH) {
                    val area = Rect(offset = Offset.Zero, size = constraints.toSize())
                    PanelMessage(tooMany(samples), input(PlotFrame(area, page.model.window, page.model.margin)))
                } else {
                    LargeTimelinePlot(
                        page = page,
                        style = content.style,
                        region = view.region,
                        cursor = cursor,
                        window = view.axis.window,
                        input = input,
                    )
                }
            }
        }
    }

    @Composable
    private fun <T : Any> rememberHistory(
        input: PlotInput,
        shown: (TimelineModel) -> T,
    ): StatusHistory<T>? =
        rememberCalculated(input, content) {
            val samples = samplesInRow(input.fields, input.window)
            val model =
                if (samples > MAX_SAMPLES) null else statusHistoryModel(input.fields, input.window, input.region)
            StatusHistory(samples, model?.let(shown))
        }
}

@Composable
@ReadOnlyComposable
internal fun tooMany(samples: Int): String =
    pluralStringResource(R.plurals.chart_too_many_samples, count = samples, samples)

private fun Constraints.toSize() = Size(width = maxWidth.toFloat(), height = maxHeight.toFloat())
