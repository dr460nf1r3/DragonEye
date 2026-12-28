package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.data.columnOf
import org.dr460nf1r3.dragoneye.core.chart.data.cursorStops
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.timeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.draw.CategoryPlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.NumberPlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.draw.PlaceLabels
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.math.CategoryPlaces
import org.dr460nf1r3.dragoneye.core.chart.math.NumberPlaces
import org.dr460nf1r3.dragoneye.core.chart.math.ViewReach
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.chart.panel.TimeSeriesPlot
import org.dr460nf1r3.dragoneye.core.chart.panel.cursorRows
import org.dr460nf1r3.dragoneye.core.chart.panel.rememberViewAxis
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column as DataColumn

/** A line over an axis that is not time, as the panel types of later stages draw it. */
internal data class HorizontalAxisChart(
    val places: List<Long>,
    val window: LongRange,
    val reach: ViewReach,
    val labels: PlaceLabels,
    val textOf: (Long) -> String,
)

private val VALUES = listOf(10.0, 40.0, 20.0, 60.0, 30.0)

internal fun numberChart(base: Int? = null): HorizontalAxisChart {
    val numbers = NumberPlaces(if (base == null) Bounds(min = 0.0, max = 40.0) else Bounds(min = 1.0, max = 1e4), base)
    val display = fieldsOf(frameAt(listOf(0L)), panel = PANEL).last().display
    val values = if (base == null) listOf(0.0, 10.0, 20.0, 30.0, 40.0) else listOf(1.0, 10.0, 100.0, 1e3, 1e4)
    val labels = NumberPlaceLabels(numbers, display)
    return HorizontalAxisChart(
        places = values.mapNotNull(numbers::placeOf),
        window = numbers.window,
        reach = numbers.reach,
        labels = labels,
        textOf = labels::textOf,
    )
}

internal fun categoryChart(names: List<String>): HorizontalAxisChart {
    val categories = CategoryPlaces(names.size)
    return HorizontalAxisChart(
        places = names.indices.map(categories::placeOf),
        window = categories.window,
        reach = categories.reach,
        labels = CategoryPlaceLabels(categories, names),
        textOf = { names[categories.indexAt(it)] },
    )
}

@Composable
internal fun HorizontalAxisPanel(
    chart: HorizontalAxisChart,
    modifier: Modifier = Modifier,
) {
    val axis = rememberViewAxis(full = chart.window, reach = chart.reach, text = chart.textOf)
    val model = remember(axis.window) { timeSeriesModel(fieldsOf(frameAt(chart.places)), axis.window) }
    val view =
        ChartView(
            viewport = SAMPLE_RANGE,
            onViewportChange = { throw AssertionError("the time of the dashboard changed") },
            description = "Chart",
            region = ENGLISH_UTC,
            axis = axis,
        )
    Column(modifier, Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        ChartWithCursor(model.cursorRows(hasLast = false) to model.cursorStops(), view) { cursor, input ->
            TimeSeriesPlot(
                model = model,
                labels = chart.labels,
                modifier = Modifier.fillMaxWidth().weight(1f),
                cursor = cursor,
                input = input,
            )
        }
    }
}

private val PANEL = panelOf(options = FieldOptions(unit = "ms"))

private fun frameAt(places: List<Long>) =
    Frame(
        refId = "A",
        name = null,
        fields =
            listOf(
                columnOf("Place", DataColumn.Times(places)),
                columnOf("requests", DataColumn.Numbers(places.indices.map { VALUES[it % VALUES.size] })),
            ),
    )
