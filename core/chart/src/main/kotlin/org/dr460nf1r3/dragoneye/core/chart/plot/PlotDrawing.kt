package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.chart.panel.ChartView
import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.CandlestickContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.HeatmapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.HistogramContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.StatusHistoryContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TrendContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent

/** How one type of [PanelContent.Plot] looks and how it reads aloud. Each type has files of its own. */
@Stable
internal interface PlotDrawing {
    /** Whether the panel has the view [Large], which has gestures. */
    val isZoomable: Boolean get() = false

    /** The options that this type has if neither the dashboard nor the data source sets them. */
    fun completed(options: FieldOptions): FieldOptions = options

    /** What a screen reader says instead of the marks. Null for a drawing that is text by itself. */
    @Composable
    fun sentences(input: PlotInput): List<String>? = null

    @Composable
    fun Small(
        input: PlotInput,
        modifier: Modifier,
    )

    @Composable
    fun ColumnScope.Large(
        input: PlotInput,
        view: ChartView,
    ) {
        Small(input, Modifier.weight(1f))
    }
}

/** The text alternative of a panel with the [title], or null if the drawing has none. */
@Composable
internal fun PlotDrawing.description(
    title: String,
    input: PlotInput,
): String? = sentences(input)?.let { (listOf(title) + it).filter(String::isNotEmpty).joinToString(". ") }

internal fun PanelContent.Plot.drawing(): PlotDrawing =
    when (this) {
        is HeatmapContent -> {
            TileDrawing(typeName)
        }

        is HistogramContent -> {
            TileDrawing(typeName)
        }

        is StatusHistoryContent -> {
            TileDrawing(typeName)
        }

        is PieChartContent -> {
            TileDrawing(typeName)
        }

        is BarChartContent -> {
            TileDrawing(typeName)
        }

        is TrendContent -> {
            TileDrawing(typeName)
        }

        is XyChartContent -> {
            TileDrawing(typeName)
        }

        is CandlestickContent -> {
            TileDrawing(typeName)
        }
    }
